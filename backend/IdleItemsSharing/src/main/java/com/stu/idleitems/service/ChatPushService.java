package com.stu.idleitems.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stu.idleitems.common.ChatConstants;
import com.stu.idleitems.common.ChatWsConstants;
import com.stu.idleitems.dto.ChatMessageVO;
import com.stu.idleitems.dto.ChatUnreadSummaryVO;
import com.stu.idleitems.dto.ChatWsConvStatusPayload;
import com.stu.idleitems.dto.ChatWsEnvelope;
import com.stu.idleitems.dto.ChatWsMessagePayload;
import com.stu.idleitems.dto.ChatWsReadPayload;
import com.stu.idleitems.entity.ShareChatMessage;
import com.stu.idleitems.entity.ShareConversation;
import com.stu.idleitems.mapper.ShareConversationMapper;
import com.stu.idleitems.websocket.ChatWebSocketSessionRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatPushService {

    private final ChatWebSocketSessionRegistry sessionRegistry;
    private final ShareConversationMapper shareConversationMapper;
    private final ObjectMapper objectMapper;

    public void pushNewMessage(ShareConversation conversation, ShareChatMessage message) {
        ChatWsMessagePayload ownerPayload = buildMessagePayload(conversation.getId(), message,
                conversation.getOwnerAccountId());
        ChatWsMessagePayload peerPayload = buildMessagePayload(conversation.getId(), message,
                conversation.getPeerAccountId());
        sendToUser(conversation.getOwnerAccountId(), ChatWsConstants.TYPE_MESSAGE, ownerPayload);
        sendToUser(conversation.getPeerAccountId(), ChatWsConstants.TYPE_MESSAGE, peerPayload);
        pushUnreadSummary(conversation.getOwnerAccountId());
        pushUnreadSummary(conversation.getPeerAccountId());
    }

    public void pushReadNotify(Long conversationId, Long readerId, int clearedCount) {
        ShareConversation conversation = shareConversationMapper.selectById(conversationId);
        if (conversation == null) {
            return;
        }
        ChatWsReadPayload payload = new ChatWsReadPayload();
        payload.setConversationId(conversationId);
        payload.setReaderId(readerId);
        payload.setClearedCount(clearedCount);
        Long otherId = conversation.getOwnerAccountId().equals(readerId)
                ? conversation.getPeerAccountId()
                : conversation.getOwnerAccountId();
        sendToUser(otherId, ChatWsConstants.TYPE_READ_NOTIFY, payload);
        pushUnreadSummary(readerId);
        pushUnreadSummary(otherId);
    }

    public void pushListingConversationsReadOnly(Long listingId) {
        List<ShareConversation> conversations = shareConversationMapper.selectList(
                new LambdaQueryWrapper<ShareConversation>()
                        .eq(ShareConversation::getListingId, listingId));
        for (ShareConversation conv : conversations) {
            ChatWsConvStatusPayload payload = new ChatWsConvStatusPayload();
            payload.setConversationId(conv.getId());
            payload.setConvStatus(ChatConstants.CONV_READ_ONLY);
            sendToUser(conv.getOwnerAccountId(), ChatWsConstants.TYPE_CONV_STATUS, payload);
            sendToUser(conv.getPeerAccountId(), ChatWsConstants.TYPE_CONV_STATUS, payload);
        }
    }

    public void pushUnreadSummary(Long userId) {
        ChatUnreadSummaryVO summary = new ChatUnreadSummaryVO();
        summary.setTotalUnread(calculateUnreadTotal(userId));
        sendToUser(userId, ChatWsConstants.TYPE_UNREAD, summary);
    }

    private long calculateUnreadTotal(Long userId) {
        List<ShareConversation> conversations = shareConversationMapper.selectList(
                new LambdaQueryWrapper<ShareConversation>()
                        .and(w -> w.eq(ShareConversation::getOwnerAccountId, userId)
                                .or()
                                .eq(ShareConversation::getPeerAccountId, userId)));
        long total = 0;
        for (ShareConversation conv : conversations) {
            if (conv.getOwnerAccountId().equals(userId)) {
                total += conv.getOwnerUnreadCount() != null ? conv.getOwnerUnreadCount() : 0;
            } else {
                total += conv.getPeerUnreadCount() != null ? conv.getPeerUnreadCount() : 0;
            }
        }
        return total;
    }

    public void sendToUser(Long userId, String type, Object data) {
        Set<WebSocketSession> sessions = sessionRegistry.getSessions(userId);
        if (sessions.isEmpty()) {
            return;
        }
        String json = toJson(type, data);
        if (json == null) {
            return;
        }
        TextMessage textMessage = new TextMessage(json);
        for (WebSocketSession session : sessions) {
            if (session.isOpen()) {
                try {
                    session.sendMessage(textMessage);
                } catch (Exception e) {
                    log.warn("WebSocket push failed userId={} sessionId={}", userId, session.getId(), e);
                }
            }
        }
    }

    private ChatWsMessagePayload buildMessagePayload(Long conversationId, ShareChatMessage message, Long viewerId) {
        ChatWsMessagePayload payload = new ChatWsMessagePayload();
        payload.setConversationId(conversationId);
        payload.setMessage(toMessageVo(message, viewerId));
        return payload;
    }

    private ChatMessageVO toMessageVo(ShareChatMessage message, Long viewerId) {
        ChatMessageVO vo = new ChatMessageVO();
        vo.setId(message.getId());
        vo.setSenderAccountId(message.getSenderAccountId());
        vo.setContentType(message.getContentType());
        vo.setContentBody(message.getContentBody());
        vo.setIsRead(message.getIsRead() != null && message.getIsRead() == 1);
        vo.setSentAt(message.getSentAt());
        vo.setMine(message.getSenderAccountId().equals(viewerId));
        return vo;
    }

    private String toJson(String type, Object data) {
        try {
            ChatWsEnvelope envelope = new ChatWsEnvelope();
            envelope.setType(type);
            envelope.setTimestamp(LocalDateTime.now());
            envelope.setData(objectMapper.valueToTree(data));
            return objectMapper.writeValueAsString(envelope);
        } catch (Exception e) {
            log.error("Serialize WebSocket envelope failed", e);
            return null;
        }
    }
}
