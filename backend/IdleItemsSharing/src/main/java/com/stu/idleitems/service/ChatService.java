package com.stu.idleitems.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.ChatConstants;
import com.stu.idleitems.common.ListingConstants;
import com.stu.idleitems.dto.ChatMessageCreateRequest;
import com.stu.idleitems.dto.ChatMessageVO;
import com.stu.idleitems.dto.ChatMessagesPageVO;
import com.stu.idleitems.dto.ChatReadResultVO;
import com.stu.idleitems.dto.ChatUnreadSummaryVO;
import com.stu.idleitems.dto.ConversationVO;
import com.stu.idleitems.dto.PageResult;
import com.stu.idleitems.entity.ShareAccount;
import com.stu.idleitems.entity.ShareChatMessage;
import com.stu.idleitems.entity.ShareConversation;
import com.stu.idleitems.entity.ShareListing;
import com.stu.idleitems.entity.ShareListingAttachment;
import com.stu.idleitems.mapper.ShareAccountMapper;
import com.stu.idleitems.mapper.ShareChatMessageMapper;
import com.stu.idleitems.mapper.ShareConversationMapper;
import com.stu.idleitems.mapper.ShareListingAttachmentMapper;
import com.stu.idleitems.mapper.ShareListingMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ShareConversationMapper shareConversationMapper;
    private final ShareChatMessageMapper shareChatMessageMapper;
    private final ShareListingMapper shareListingMapper;
    private final ShareListingAttachmentMapper shareListingAttachmentMapper;
    private final ShareAccountMapper shareAccountMapper;
    private final AvatarDisplayService avatarDisplayService;
    private final ChatPushService chatPushService;

    @Transactional
    public ConversationVO createOrGetConversation(Long userId, Long listingId) {
        ShareListing listing = requireApprovedListing(listingId);
        if (listing.getOwnerAccountId().equals(userId)) {
            throw new BusinessException(400, "不能与自己发起私信");
        }

        ShareConversation existing = shareConversationMapper.selectOne(new LambdaQueryWrapper<ShareConversation>()
                .eq(ShareConversation::getListingId, listingId)
                .eq(ShareConversation::getPeerAccountId, userId));
        if (existing != null) {
            syncConvStatusFromListing(existing, listing);
            return toConversationVO(existing, userId, listing);
        }

        if (!canStartNewConversation(listing)) {
            throw new BusinessException(400, "物品已下架，无法发起新会话");
        }

        ShareConversation conversation = new ShareConversation();
        conversation.setListingId(listing.getId());
        conversation.setOwnerAccountId(listing.getOwnerAccountId());
        conversation.setPeerAccountId(userId);
        conversation.setConvStatus(ChatConstants.CONV_ACTIVE);
        conversation.setOwnerUnreadCount(0);
        conversation.setPeerUnreadCount(0);
        shareConversationMapper.insert(conversation);
        return toConversationVO(conversation, userId, listing);
    }

    public PageResult<ConversationVO> listConversations(Long userId, Long listingId, Long peerAccountId,
                                                        int page, int size) {
        LambdaQueryWrapper<ShareConversation> wrapper = new LambdaQueryWrapper<ShareConversation>()
                .and(w -> w.eq(ShareConversation::getOwnerAccountId, userId)
                        .or()
                        .eq(ShareConversation::getPeerAccountId, userId));
        if (listingId != null) {
            wrapper.eq(ShareConversation::getListingId, listingId);
        }
        if (peerAccountId != null) {
            wrapper.and(w -> w
                    .nested(n -> n.eq(ShareConversation::getOwnerAccountId, userId)
                            .eq(ShareConversation::getPeerAccountId, peerAccountId))
                    .or()
                    .nested(n -> n.eq(ShareConversation::getPeerAccountId, userId)
                            .eq(ShareConversation::getOwnerAccountId, peerAccountId)));
        }
        wrapper.orderByDesc(ShareConversation::getLastMessageAt)
                .orderByDesc(ShareConversation::getCreatedAt);

        Page<ShareConversation> pageResult = shareConversationMapper.selectPage(new Page<>(page, size), wrapper);
        List<ShareConversation> records = pageResult.getRecords();
        if (records.isEmpty()) {
            return new PageResult<>(List.of(), pageResult.getTotal(), page, size);
        }

        Map<Long, ShareListing> listings = loadListings(records);
        Map<Long, String> coverUris = loadCoverUris(listings.values().stream().toList());
        Map<Long, ShareAccount> accounts = loadCounterpartAccounts(records, userId);

        List<ConversationVO> vos = records.stream()
                .map(conv -> {
                    ShareListing listing = listings.get(conv.getListingId());
                    return toConversationVO(conv, userId, listing, coverUris, accounts);
                })
                .toList();
        return new PageResult<>(vos, pageResult.getTotal(), page, size);
    }

    public ChatMessagesPageVO listMessages(Long userId, Long conversationId, LocalDateTime before, int limit) {
        ShareConversation conversation = requireParticipantConversation(conversationId, userId);
        ShareListing listing = shareListingMapper.selectById(conversation.getListingId());
        syncConvStatusFromListing(conversation, listing);

        int pageSize = normalizeLimit(limit);
        LambdaQueryWrapper<ShareChatMessage> wrapper = new LambdaQueryWrapper<ShareChatMessage>()
                .eq(ShareChatMessage::getConversationId, conversationId)
                .orderByDesc(ShareChatMessage::getSentAt)
                .orderByDesc(ShareChatMessage::getId);
        if (before != null) {
            wrapper.lt(ShareChatMessage::getSentAt, before);
        }

        List<ShareChatMessage> fetched = shareChatMessageMapper.selectList(wrapper.last("LIMIT " + (pageSize + 1)));
        boolean hasMore = fetched.size() > pageSize;
        if (hasMore) {
            fetched = new ArrayList<>(fetched.subList(0, pageSize));
        }
        Collections.reverse(fetched);

        ChatMessagesPageVO pageVO = new ChatMessagesPageVO();
        pageVO.setHasMore(hasMore);
        pageVO.setConversation(toConversationVO(conversation, userId, listing));
        pageVO.setMessages(fetched.stream()
                .map(msg -> toMessageVO(msg, userId))
                .toList());
        return pageVO;
    }

    @Transactional
    public ChatMessageVO sendMessage(Long userId, Long conversationId, ChatMessageCreateRequest request) {
        ShareConversation conversation = requireParticipantConversation(conversationId, userId);
        ShareListing listing = requireApprovedListing(conversation.getListingId());
        syncConvStatusFromListing(conversation, listing);

        if (!ChatConstants.CONV_ACTIVE.equals(conversation.getConvStatus())) {
            throw new BusinessException(400, "会话已结束，仅可查看历史消息");
        }
        if (!canSendOnListing(listing)) {
            if (ListingConstants.TRADE_WITHDRAWN.equals(listing.getTradeStatus())) {
                markListingConversationsReadOnly(listing.getId());
            }
            throw new BusinessException(400, "物品已下架，无法发送消息");
        }

        String body = request.getContentBody().trim();
        if (!StringUtils.hasText(body)) {
            throw new BusinessException(400, "消息内容不能为空");
        }
        if (body.length() > ChatConstants.MAX_CONTENT_LENGTH) {
            throw new BusinessException(400, "消息内容不能超过 " + ChatConstants.MAX_CONTENT_LENGTH + " 字");
        }

        LocalDateTime now = LocalDateTime.now();
        ShareChatMessage message = new ShareChatMessage();
        message.setConversationId(conversationId);
        message.setSenderAccountId(userId);
        message.setContentType(ChatConstants.CONTENT_TEXT);
        message.setContentBody(body);
        message.setIsRead(0);
        message.setSentAt(now);
        shareChatMessageMapper.insert(message);

        boolean senderIsOwner = conversation.getOwnerAccountId().equals(userId);
        LambdaUpdateWrapper<ShareConversation> update = new LambdaUpdateWrapper<ShareConversation>()
                .eq(ShareConversation::getId, conversationId)
                .set(ShareConversation::getLastMessagePreview, buildPreview(body))
                .set(ShareConversation::getLastMessageAt, now);
        if (senderIsOwner) {
            update.setSql("peer_unread_count = peer_unread_count + 1");
        } else {
            update.setSql("owner_unread_count = owner_unread_count + 1");
        }
        shareConversationMapper.update(null, update);

        ShareConversation updated = shareConversationMapper.selectById(conversationId);
        chatPushService.pushNewMessage(updated, message);

        return toMessageVO(message, userId);
    }

    @Transactional
    public ChatReadResultVO markRead(Long userId, Long conversationId) {
        ShareConversation conversation = requireParticipantConversation(conversationId, userId);

        int cleared = shareChatMessageMapper.update(null, new LambdaUpdateWrapper<ShareChatMessage>()
                .eq(ShareChatMessage::getConversationId, conversationId)
                .ne(ShareChatMessage::getSenderAccountId, userId)
                .eq(ShareChatMessage::getIsRead, 0)
                .set(ShareChatMessage::getIsRead, 1));

        LambdaUpdateWrapper<ShareConversation> convUpdate = new LambdaUpdateWrapper<ShareConversation>()
                .eq(ShareConversation::getId, conversationId);
        if (conversation.getOwnerAccountId().equals(userId)) {
            convUpdate.set(ShareConversation::getOwnerUnreadCount, 0);
        } else {
            convUpdate.set(ShareConversation::getPeerUnreadCount, 0);
        }
        shareConversationMapper.update(null, convUpdate);

        chatPushService.pushReadNotify(conversationId, userId, cleared);

        ChatReadResultVO vo = new ChatReadResultVO();
        vo.setClearedCount(cleared);
        return vo;
    }

    public ChatUnreadSummaryVO getUnreadSummary(Long userId) {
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
        ChatUnreadSummaryVO vo = new ChatUnreadSummaryVO();
        vo.setTotalUnread(total);
        return vo;
    }

    /**
     * 申请成功后，以申请者身份在私信中通知发布者。
     */
    @Transactional
    public void sendApplyNotifyMessage(Long listingId, Long applicantId, String applyMessage) {
        ShareListing listing = requireApprovedListing(listingId);
        if (listing.getOwnerAccountId().equals(applicantId)) {
            return;
        }

        ShareAccount applicant = shareAccountMapper.selectById(applicantId);
        String displayName = applicant != null && StringUtils.hasText(applicant.getDisplayName())
                ? applicant.getDisplayName()
                : "用户";

        StringBuilder body = new StringBuilder();
        body.append("【申请通知】").append(displayName)
                .append("已提交物品「").append(listing.getTitle())
                .append("」的分享申请，请到「我的发布 → 申请管理」处理。");
        if (StringUtils.hasText(applyMessage)) {
            body.append("\n申请备注：").append(applyMessage.trim());
        }
        sendNotifyMessage(listingId, applicantId, applicantId, body.toString());
    }

    /**
     * 发布者接受申请后，通知申请者。
     */
    @Transactional
    public void sendAcceptNotifyMessage(Long listingId, Long applicantId) {
        ShareListing listing = requireApprovedListing(listingId);
        String ownerName = loadDisplayName(listing.getOwnerAccountId(), "发布者");
        String body = "【申请结果】" + ownerName + "已接受您对物品「" + listing.getTitle()
                + "」的分享申请，恭喜！可在此继续沟通交接细节。";
        sendNotifyMessage(listingId, applicantId, listing.getOwnerAccountId(), body);
    }

    /**
     * 发布者拒绝申请后，通知申请者。
     */
    @Transactional
    public void sendRejectNotifyMessage(Long listingId, Long applicantId) {
        ShareListing listing = requireApprovedListing(listingId);
        String ownerName = loadDisplayName(listing.getOwnerAccountId(), "发布者");
        String body = "【申请结果】" + ownerName + "未接受您对物品「" + listing.getTitle()
                + "」的分享申请。如有疑问可在此留言。";
        sendNotifyMessage(listingId, applicantId, listing.getOwnerAccountId(), body);
    }

    private void sendNotifyMessage(Long listingId, Long peerAccountId, Long senderAccountId, String body) {
        ShareListing listing = requireApprovedListing(listingId);
        if (listing.getOwnerAccountId().equals(peerAccountId)) {
            return;
        }
        if (!listing.getOwnerAccountId().equals(senderAccountId) && !peerAccountId.equals(senderAccountId)) {
            return;
        }

        ShareConversation conversation = findOrCreateConversation(listingId, peerAccountId);
        if (conversation == null) {
            return;
        }
        syncConvStatusFromListing(conversation, listing);
        conversation = shareConversationMapper.selectById(conversation.getId());
        if (conversation == null || !ChatConstants.CONV_ACTIVE.equals(conversation.getConvStatus())) {
            return;
        }
        if (!canSendOnListing(listing)) {
            return;
        }

        ChatMessageCreateRequest request = new ChatMessageCreateRequest();
        request.setContentBody(body);
        sendMessage(senderAccountId, conversation.getId(), request);
    }

    private ShareConversation findOrCreateConversation(Long listingId, Long peerAccountId) {
        ShareConversation conversation = shareConversationMapper.selectOne(new LambdaQueryWrapper<ShareConversation>()
                .eq(ShareConversation::getListingId, listingId)
                .eq(ShareConversation::getPeerAccountId, peerAccountId));
        if (conversation != null) {
            return conversation;
        }
        try {
            createOrGetConversation(peerAccountId, listingId);
        } catch (BusinessException ex) {
            return null;
        }
        return shareConversationMapper.selectOne(new LambdaQueryWrapper<ShareConversation>()
                .eq(ShareConversation::getListingId, listingId)
                .eq(ShareConversation::getPeerAccountId, peerAccountId));
    }

    private String loadDisplayName(Long accountId, String fallback) {
        ShareAccount account = shareAccountMapper.selectById(accountId);
        if (account != null && StringUtils.hasText(account.getDisplayName())) {
            return account.getDisplayName();
        }
        return fallback;
    }

    @Transactional
    public void markListingConversationsReadOnly(Long listingId) {
        shareConversationMapper.update(null, new LambdaUpdateWrapper<ShareConversation>()
                .eq(ShareConversation::getListingId, listingId)
                .eq(ShareConversation::getConvStatus, ChatConstants.CONV_ACTIVE)
                .set(ShareConversation::getConvStatus, ChatConstants.CONV_READ_ONLY));
        chatPushService.pushListingConversationsReadOnly(listingId);
    }

    private ShareConversation requireParticipantConversation(Long conversationId, Long userId) {
        ShareConversation conversation = shareConversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BusinessException(404, "会话不存在");
        }
        if (!conversation.getOwnerAccountId().equals(userId)
                && !conversation.getPeerAccountId().equals(userId)) {
            throw new BusinessException(403, "无权访问该会话");
        }
        return conversation;
    }

    private ShareListing requireApprovedListing(Long listingId) {
        ShareListing listing = shareListingMapper.selectById(listingId);
        if (listing == null || listing.getIsDeleted() != null && listing.getIsDeleted() == 1) {
            throw new BusinessException(404, "发布不存在");
        }
        if (!ListingConstants.MOD_APPROVED.equals(listing.getModerationStatus())) {
            throw new BusinessException(400, "物品未通过审核，暂不可私信");
        }
        return listing;
    }

    private boolean canStartNewConversation(ShareListing listing) {
        return canListingChat(listing);
    }

    private boolean canSendOnListing(ShareListing listing) {
        return canListingChat(listing);
    }

    private boolean canListingChat(ShareListing listing) {
        if (ListingConstants.TRADE_WITHDRAWN.equals(listing.getTradeStatus())) {
            return false;
        }
        return ListingConstants.TRADE_OPEN.equals(listing.getTradeStatus())
                || ListingConstants.TRADE_IN_PROGRESS.equals(listing.getTradeStatus())
                || ListingConstants.TRADE_COMPLETED.equals(listing.getTradeStatus());
    }

    private void syncConvStatusFromListing(ShareConversation conversation, ShareListing listing) {
        if (listing == null) {
            return;
        }
        if (ListingConstants.TRADE_WITHDRAWN.equals(listing.getTradeStatus())) {
            if (ChatConstants.CONV_ACTIVE.equals(conversation.getConvStatus())) {
                conversation.setConvStatus(ChatConstants.CONV_READ_ONLY);
                shareConversationMapper.update(null, new LambdaUpdateWrapper<ShareConversation>()
                        .eq(ShareConversation::getId, conversation.getId())
                        .set(ShareConversation::getConvStatus, ChatConstants.CONV_READ_ONLY));
            }
            return;
        }
        if (ListingConstants.TRADE_COMPLETED.equals(listing.getTradeStatus())
                && ChatConstants.CONV_READ_ONLY.equals(conversation.getConvStatus())) {
            conversation.setConvStatus(ChatConstants.CONV_ACTIVE);
            shareConversationMapper.update(null, new LambdaUpdateWrapper<ShareConversation>()
                    .eq(ShareConversation::getId, conversation.getId())
                    .set(ShareConversation::getConvStatus, ChatConstants.CONV_ACTIVE));
        }
    }

    private int normalizeLimit(int limit) {
        if (limit <= 0) {
            return ChatConstants.DEFAULT_MESSAGE_LIMIT;
        }
        return Math.min(limit, ChatConstants.MAX_MESSAGE_LIMIT);
    }

    private String buildPreview(String body) {
        String normalized = body.replace('\n', ' ').replace('\r', ' ').trim();
        if (normalized.length() <= ChatConstants.PREVIEW_MAX_LENGTH) {
            return normalized;
        }
        return normalized.substring(0, ChatConstants.PREVIEW_MAX_LENGTH);
    }

    private String buildListingDescriptionExcerpt(String description) {
        if (!StringUtils.hasText(description)) {
            return "";
        }
        String normalized = description.replace('\n', ' ').replace('\r', ' ').trim();
        if (normalized.length() <= ChatConstants.LISTING_EXCERPT_MAX_LENGTH) {
            return normalized;
        }
        return normalized.substring(0, ChatConstants.LISTING_EXCERPT_MAX_LENGTH) + "...";
    }

    private Map<Long, ShareListing> loadListings(List<ShareConversation> conversations) {
        Set<Long> ids = conversations.stream().map(ShareConversation::getListingId).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return shareListingMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(ShareListing::getId, l -> l));
    }

    private Map<Long, String> loadCoverUris(List<ShareListing> listings) {
        List<Long> coverIds = listings.stream()
                .map(ShareListing::getCoverAttachmentId)
                .filter(id -> id != null)
                .distinct()
                .toList();
        if (coverIds.isEmpty()) {
            return Map.of();
        }
        return shareListingAttachmentMapper.selectBatchIds(coverIds).stream()
                .collect(Collectors.toMap(ShareListingAttachment::getId, ShareListingAttachment::getStorageUri));
    }

    private Map<Long, ShareAccount> loadCounterpartAccounts(List<ShareConversation> conversations, Long userId) {
        Set<Long> ids = conversations.stream()
                .map(conv -> counterpartId(conv, userId))
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return shareAccountMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(ShareAccount::getId, a -> a));
    }

    private Long counterpartId(ShareConversation conv, Long userId) {
        return conv.getOwnerAccountId().equals(userId) ? conv.getPeerAccountId() : conv.getOwnerAccountId();
    }

    private ConversationVO toConversationVO(ShareConversation conv, Long userId, ShareListing listing) {
        Map<Long, String> coverUris = listing != null && listing.getCoverAttachmentId() != null
                ? loadCoverUris(List.of(listing))
                : Map.of();
        ShareAccount counterpart = shareAccountMapper.selectById(counterpartId(conv, userId));
        Map<Long, ShareAccount> accounts = counterpart != null ? Map.of(counterpart.getId(), counterpart) : Map.of();
        return toConversationVO(conv, userId, listing, coverUris, accounts);
    }

    private ConversationVO toConversationVO(ShareConversation conv, Long userId, ShareListing listing,
                                            Map<Long, String> coverUris, Map<Long, ShareAccount> accounts) {
        ConversationVO vo = new ConversationVO();
        vo.setId(conv.getId());
        vo.setListingId(conv.getListingId());
        vo.setConvStatus(conv.getConvStatus());
        vo.setOwnerAccountId(conv.getOwnerAccountId());
        vo.setPeerAccountId(conv.getPeerAccountId());
        vo.setLastMessagePreview(conv.getLastMessagePreview());
        vo.setLastMessageAt(conv.getLastMessageAt());
        vo.setCreatedAt(conv.getCreatedAt());

        if (listing != null) {
            vo.setListingTitle(listing.getTitle());
            vo.setListingDescriptionExcerpt(buildListingDescriptionExcerpt(listing.getDescription()));
            vo.setListingTradeStatus(listing.getTradeStatus());
            if (listing.getCoverAttachmentId() != null) {
                vo.setListingCoverUri(coverUris.get(listing.getCoverAttachmentId()));
            }
        }

        Long counterpartId = counterpartId(conv, userId);
        ShareAccount counterpart = accounts.get(counterpartId);
        if (counterpart != null) {
            vo.setCounterpartDisplayName(counterpart.getDisplayName());
            vo.setCounterpartAvatarUri(avatarDisplayService.resolveDisplayUri(counterpart.getAvatarUri()));
        }

        if (conv.getOwnerAccountId().equals(userId)) {
            vo.setMyUnreadCount(conv.getOwnerUnreadCount());
        } else {
            vo.setMyUnreadCount(conv.getPeerUnreadCount());
        }
        return vo;
    }

    private ChatMessageVO toMessageVO(ShareChatMessage message, Long userId) {
        ChatMessageVO vo = new ChatMessageVO();
        vo.setId(message.getId());
        vo.setSenderAccountId(message.getSenderAccountId());
        vo.setContentType(message.getContentType());
        vo.setContentBody(message.getContentBody());
        vo.setIsRead(message.getIsRead() != null && message.getIsRead() == 1);
        vo.setSentAt(message.getSentAt());
        vo.setMine(message.getSenderAccountId().equals(userId));
        return vo;
    }
}
