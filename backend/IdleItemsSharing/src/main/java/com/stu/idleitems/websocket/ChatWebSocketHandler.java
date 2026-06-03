package com.stu.idleitems.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.ChatWsConstants;
import com.stu.idleitems.dto.ChatMessageCreateRequest;
import com.stu.idleitems.dto.ChatWsEnvelope;
import com.stu.idleitems.service.ChatPushService;
import com.stu.idleitems.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final ChatWebSocketSessionRegistry sessionRegistry;
    private final ChatService chatService;
    private final ChatPushService chatPushService;
    private final ObjectMapper objectMapper;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Long userId = getUserId(session);
        if (userId == null) {
            session.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }
        sessionRegistry.register(userId, session);
        chatPushService.sendToUser(userId, ChatWsConstants.TYPE_CONNECTED, Map.of("userId", userId));
        chatPushService.pushUnreadSummary(userId);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        Long userId = getUserId(session);
        if (userId == null) {
            session.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }
        ChatWsEnvelope envelope;
        try {
            envelope = objectMapper.readValue(message.getPayload(), ChatWsEnvelope.class);
        } catch (Exception e) {
            sendError(session, 400, "消息格式错误");
            return;
        }
        if (envelope.getType() == null) {
            sendError(session, 400, "缺少 type");
            return;
        }
        switch (envelope.getType()) {
            case ChatWsConstants.TYPE_PING -> chatPushService.sendToUser(userId, ChatWsConstants.TYPE_PONG, Map.of());
            case ChatWsConstants.TYPE_SEND -> handleSend(session, userId, envelope.getData());
            case ChatWsConstants.TYPE_READ -> handleRead(session, userId, envelope.getData());
            default -> sendError(session, 400, "不支持的 type: " + envelope.getType());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = getUserId(session);
        if (userId != null) {
            sessionRegistry.unregister(userId, session);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.warn("WebSocket transport error sessionId={}", session.getId(), exception);
        Long userId = getUserId(session);
        if (userId != null) {
            sessionRegistry.unregister(userId, session);
        }
    }

    private void handleSend(WebSocketSession session, Long userId, JsonNode data) {
        if (data == null || !data.isObject()) {
            sendError(session, 400, "SEND 缺少 data");
            return;
        }
        Long conversationId = readLong(data, "conversationId");
        String contentBody = data.hasNonNull("contentBody") ? data.get("contentBody").asText() : null;
        if (conversationId == null) {
            sendError(session, 400, "conversationId 不能为空");
            return;
        }
        try {
            ChatMessageCreateRequest request = new ChatMessageCreateRequest();
            request.setContentBody(contentBody);
            chatService.sendMessage(userId, conversationId, request);
        } catch (BusinessException e) {
            sendError(session, e.getCode(), e.getMessage());
        }
    }

    private void handleRead(WebSocketSession session, Long userId, JsonNode data) {
        if (data == null || !data.isObject()) {
            sendError(session, 400, "READ 缺少 data");
            return;
        }
        Long conversationId = readLong(data, "conversationId");
        if (conversationId == null) {
            sendError(session, 400, "conversationId 不能为空");
            return;
        }
        try {
            chatService.markRead(userId, conversationId);
        } catch (BusinessException e) {
            sendError(session, e.getCode(), e.getMessage());
        }
    }

    private Long getUserId(WebSocketSession session) {
        Object userId = session.getAttributes().get(ChatWsConstants.ATTR_USER_ID);
        if (userId instanceof Long id) {
            return id;
        }
        if (userId instanceof Number number) {
            return number.longValue();
        }
        return null;
    }

    private Long readLong(JsonNode data, String field) {
        if (!data.hasNonNull(field)) {
            return null;
        }
        return data.get(field).asLong();
    }

    private void sendError(WebSocketSession session, int code, String message) {
        sendToSession(session, ChatWsConstants.TYPE_ERROR, Map.of("code", code, "message", message));
    }

    private void sendToSession(WebSocketSession session, String type, Object data) {
        try {
            ChatWsEnvelope envelope = new ChatWsEnvelope();
            envelope.setType(type);
            envelope.setTimestamp(LocalDateTime.now());
            envelope.setData(objectMapper.valueToTree(data));
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(envelope)));
        } catch (Exception e) {
            log.warn("Send WebSocket to session failed", e);
        }
    }
}
