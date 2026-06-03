package com.stu.idleitems.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.EventTrackConstants;
import com.stu.idleitems.common.ListingConstants;
import com.stu.idleitems.common.ParticipationConstants;
import com.stu.idleitems.dto.ListingContactVO;
import com.stu.idleitems.dto.MyParticipationOnListingVO;
import com.stu.idleitems.dto.PageResult;
import com.stu.idleitems.dto.ParticipationCreateRequest;
import com.stu.idleitems.dto.ParticipationVO;
import com.stu.idleitems.entity.ShareAccount;
import com.stu.idleitems.entity.ShareListing;
import com.stu.idleitems.entity.ShareListingAttachment;
import com.stu.idleitems.entity.ShareParticipation;
import com.stu.idleitems.mapper.ShareAccountMapper;
import com.stu.idleitems.mapper.ShareListingAttachmentMapper;
import com.stu.idleitems.mapper.ShareListingMapper;
import com.stu.idleitems.mapper.ShareParticipationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ParticipationService {

    private final ShareParticipationMapper shareParticipationMapper;
    private final ShareListingMapper shareListingMapper;
    private final ShareListingAttachmentMapper shareListingAttachmentMapper;
    private final ShareAccountMapper shareAccountMapper;
    private final ListingService listingService;
    private final TaxonomyService taxonomyService;
    private final EventTrackService eventTrackService;
    private final ChatService chatService;

    @Transactional
    public ParticipationVO apply(Long applicantId, ParticipationCreateRequest request) {
        ShareListing listing = requireApplicableListing(request.getListingId());
        if (listing.getOwnerAccountId().equals(applicantId)) {
            throw new BusinessException(400, "不能申请自己的发布");
        }
        if (hasPendingApplication(request.getListingId(), applicantId)) {
            throw new BusinessException(400, "您已提交过申请，请等待处理");
        }

        ShareParticipation participation = new ShareParticipation();
        participation.setListingId(listing.getId());
        participation.setApplicantAccountId(applicantId);
        if (StringUtils.hasText(request.getApplyMessage())) {
            participation.setApplyMessage(request.getApplyMessage().trim());
        }
        participation.setParticipationStatus(ParticipationConstants.STATUS_PENDING);
        shareParticipationMapper.insert(participation);

        if (ListingConstants.TRADE_OPEN.equals(listing.getTradeStatus())) {
            shareListingMapper.update(null, new LambdaUpdateWrapper<ShareListing>()
                    .eq(ShareListing::getId, listing.getId())
                    .eq(ShareListing::getTradeStatus, ListingConstants.TRADE_OPEN)
                    .set(ShareListing::getTradeStatus, ListingConstants.TRADE_IN_PROGRESS));
        }

        eventTrackService.track(applicantId, EventTrackConstants.SUBMIT_APPLY,
                EventTrackConstants.REF_LISTING, listing.getId());
        chatService.sendApplyNotifyMessage(listing.getId(), applicantId, request.getApplyMessage());
        return toVO(participation, listing, loadApplicantName(applicantId));
    }

    @Transactional
    public void cancel(Long applicantId, Long participationId) {
        ShareParticipation participation = requireParticipation(participationId);
        if (!participation.getApplicantAccountId().equals(applicantId)) {
            throw new BusinessException(403, "无权操作该申请");
        }
        if (!ParticipationConstants.STATUS_PENDING.equals(participation.getParticipationStatus())) {
            throw new BusinessException(400, "仅待处理申请可取消");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = shareParticipationMapper.update(null, new LambdaUpdateWrapper<ShareParticipation>()
                .eq(ShareParticipation::getId, participationId)
                .eq(ShareParticipation::getParticipationStatus, ParticipationConstants.STATUS_PENDING)
                .set(ShareParticipation::getParticipationStatus, ParticipationConstants.STATUS_CANCELLED)
                .set(ShareParticipation::getCancelledAt, now));
        if (updated == 0) {
            throw new BusinessException(400, "申请状态已变更");
        }
        revertListingToOpenIfNoPending(participation.getListingId());
    }

    @Transactional
    public void accept(Long ownerId, Long participationId) {
        ShareParticipation participation = requireParticipation(participationId);
        ShareListing listing = listingService.requireListing(participation.getListingId());
        assertOwner(ownerId, listing);
        if (!ParticipationConstants.STATUS_PENDING.equals(participation.getParticipationStatus())) {
            throw new BusinessException(400, "仅待处理申请可接受");
        }
        if (!ListingConstants.TRADE_IN_PROGRESS.equals(listing.getTradeStatus())
                && !ListingConstants.TRADE_OPEN.equals(listing.getTradeStatus())) {
            throw new BusinessException(400, "物品当前不可接受申请");
        }

        LocalDateTime now = LocalDateTime.now();
        int accepted = shareParticipationMapper.update(null, new LambdaUpdateWrapper<ShareParticipation>()
                .eq(ShareParticipation::getId, participationId)
                .eq(ShareParticipation::getParticipationStatus, ParticipationConstants.STATUS_PENDING)
                .set(ShareParticipation::getParticipationStatus, ParticipationConstants.STATUS_ACCEPTED)
                .set(ShareParticipation::getDecidedAt, now));
        if (accepted == 0) {
            throw new BusinessException(400, "申请状态已变更");
        }

        shareParticipationMapper.update(null, new LambdaUpdateWrapper<ShareParticipation>()
                .eq(ShareParticipation::getListingId, listing.getId())
                .eq(ShareParticipation::getParticipationStatus, ParticipationConstants.STATUS_PENDING)
                .ne(ShareParticipation::getId, participationId)
                .set(ShareParticipation::getParticipationStatus, ParticipationConstants.STATUS_REJECTED)
                .set(ShareParticipation::getDecidedAt, now));

        shareListingMapper.update(null, new LambdaUpdateWrapper<ShareListing>()
                .eq(ShareListing::getId, listing.getId())
                .set(ShareListing::getTradeStatus, ListingConstants.TRADE_COMPLETED)
                .set(ShareListing::getCompletedAt, now));
        chatService.sendAcceptNotifyMessage(listing.getId(), participation.getApplicantAccountId());
    }

    @Transactional
    public void reject(Long ownerId, Long participationId) {
        ShareParticipation participation = requireParticipation(participationId);
        ShareListing listing = listingService.requireListing(participation.getListingId());
        assertOwner(ownerId, listing);
        if (!ParticipationConstants.STATUS_PENDING.equals(participation.getParticipationStatus())) {
            throw new BusinessException(400, "仅待处理申请可拒绝");
        }

        LocalDateTime now = LocalDateTime.now();
        int updated = shareParticipationMapper.update(null, new LambdaUpdateWrapper<ShareParticipation>()
                .eq(ShareParticipation::getId, participationId)
                .eq(ShareParticipation::getParticipationStatus, ParticipationConstants.STATUS_PENDING)
                .set(ShareParticipation::getParticipationStatus, ParticipationConstants.STATUS_REJECTED)
                .set(ShareParticipation::getDecidedAt, now));
        if (updated == 0) {
            throw new BusinessException(400, "申请状态已变更");
        }
        revertListingToOpenIfNoPending(listing.getId());
        chatService.sendRejectNotifyMessage(listing.getId(), participation.getApplicantAccountId());
    }

    public PageResult<ParticipationVO> listMine(Long applicantId, String status, int page, int size) {
        LambdaQueryWrapper<ShareParticipation> wrapper = new LambdaQueryWrapper<ShareParticipation>()
                .eq(ShareParticipation::getApplicantAccountId, applicantId)
                .orderByDesc(ShareParticipation::getAppliedAt);
        if (StringUtils.hasText(status)) {
            wrapper.eq(ShareParticipation::getParticipationStatus, status.trim());
        }
        Page<ShareParticipation> pageResult = shareParticipationMapper.selectPage(new Page<>(page, size), wrapper);
        List<ShareParticipation> records = pageResult.getRecords();
        if (records.isEmpty()) {
            return new PageResult<>(List.of(), pageResult.getTotal(), page, size);
        }

        Map<Long, ShareListing> listings = loadListings(records);
        Map<Long, String> coverUris = loadCoverUrisForListings(listings.values().stream().toList());
        return new PageResult<>(records.stream().map(p -> {
            ShareListing listing = listings.get(p.getListingId());
            ParticipationVO vo = toVO(p, listing, null);
            if (listing != null) {
                vo.setListingCoverUri(coverUris.get(listing.getId()));
                vo.setListingTradeStatus(listing.getTradeStatus());
            }
            return vo;
        }).toList(), pageResult.getTotal(), page, size);
    }

    public List<ParticipationVO> listByListing(Long ownerId, Long listingId) {
        ShareListing listing = listingService.requireListing(listingId);
        assertOwner(ownerId, listing);

        List<ShareParticipation> list = shareParticipationMapper.selectList(new LambdaQueryWrapper<ShareParticipation>()
                .eq(ShareParticipation::getListingId, listingId)
                .orderByDesc(ShareParticipation::getAppliedAt));
        Map<Long, String> applicantNames = loadApplicantNames(list);
        return list.stream()
                .map(p -> toVO(p, listing, applicantNames.get(p.getApplicantAccountId())))
                .toList();
    }

    public MyParticipationOnListingVO getMineOnListing(Long accountId, Long listingId) {
        ShareListing listing = listingService.requireListing(listingId);
        MyParticipationOnListingVO vo = new MyParticipationOnListingVO();
        vo.setIsOwner(listing.getOwnerAccountId().equals(accountId));

        ShareParticipation latest = shareParticipationMapper.selectOne(new LambdaQueryWrapper<ShareParticipation>()
                .eq(ShareParticipation::getListingId, listingId)
                .eq(ShareParticipation::getApplicantAccountId, accountId)
                .orderByDesc(ShareParticipation::getAppliedAt)
                .last("LIMIT 1"));
        if (latest != null) {
            vo.setParticipationId(latest.getId());
            vo.setParticipationStatus(latest.getParticipationStatus());
            vo.setAppliedAt(latest.getAppliedAt());
        }

        boolean canApply = false;
        if (!vo.getIsOwner() && isListingApplicable(listing) && !hasPendingApplication(listingId, accountId)) {
            canApply = latest == null
                    || ParticipationConstants.STATUS_REJECTED.equals(latest.getParticipationStatus())
                    || ParticipationConstants.STATUS_CANCELLED.equals(latest.getParticipationStatus());
        }
        vo.setCanApply(canApply);
        return vo;
    }

    public ListingContactVO getContact(Long accountId, Long listingId) {
        ShareListing listing = listingService.requireListing(listingId);
        if (listing.getOwnerAccountId().equals(accountId)) {
            return contactOf(listing);
        }
        ShareParticipation accepted = shareParticipationMapper.selectOne(new LambdaQueryWrapper<ShareParticipation>()
                .eq(ShareParticipation::getListingId, listingId)
                .eq(ShareParticipation::getApplicantAccountId, accountId)
                .eq(ShareParticipation::getParticipationStatus, ParticipationConstants.STATUS_ACCEPTED)
                .last("LIMIT 1"));
        if (accepted != null) {
            return contactOf(listing);
        }
        throw new BusinessException(403, "暂无权限查看联系方式");
    }

    public boolean canViewListingDetail(ShareListing listing, Long accountId) {
        if (listing == null || accountId == null) {
            return false;
        }
        if (!isApprovedNotDeleted(listing)) {
            return false;
        }
        if (ListingConstants.TRADE_WITHDRAWN.equals(listing.getTradeStatus())) {
            return false;
        }
        if (listing.getOwnerAccountId().equals(accountId)) {
            return true;
        }
        Long count = shareParticipationMapper.selectCount(new LambdaQueryWrapper<ShareParticipation>()
                .eq(ShareParticipation::getListingId, listing.getId())
                .eq(ShareParticipation::getApplicantAccountId, accountId));
        return count != null && count > 0;
    }

    public long countPendingByListing(Long ownerId, Long listingId) {
        ShareListing listing = listingService.requireListing(listingId);
        assertOwner(ownerId, listing);
        Long count = shareParticipationMapper.selectCount(new LambdaQueryWrapper<ShareParticipation>()
                .eq(ShareParticipation::getListingId, listingId)
                .eq(ShareParticipation::getParticipationStatus, ParticipationConstants.STATUS_PENDING));
        return count == null ? 0 : count;
    }

    private ShareListing requireApplicableListing(Long listingId) {
        ShareListing listing = listingService.requireListing(listingId);
        if (!isListingApplicable(listing)) {
            throw new BusinessException(400, "物品当前不可申请");
        }
        taxonomyService.requireEnabledById(listing.getTaxonomyId());
        return listing;
    }

    private boolean isListingApplicable(ShareListing listing) {
        return isApprovedNotDeleted(listing)
                && ListingConstants.TRADE_OPEN.equals(listing.getTradeStatus());
    }

    private boolean isApprovedNotDeleted(ShareListing listing) {
        if (listing.getIsDeleted() != null && listing.getIsDeleted() == 1) {
            return false;
        }
        return ListingConstants.MOD_APPROVED.equals(listing.getModerationStatus());
    }

    private boolean hasPendingApplication(Long listingId, Long applicantId) {
        Long count = shareParticipationMapper.selectCount(new LambdaQueryWrapper<ShareParticipation>()
                .eq(ShareParticipation::getListingId, listingId)
                .eq(ShareParticipation::getApplicantAccountId, applicantId)
                .eq(ShareParticipation::getParticipationStatus, ParticipationConstants.STATUS_PENDING));
        return count != null && count > 0;
    }

    private void revertListingToOpenIfNoPending(Long listingId) {
        Long pending = shareParticipationMapper.selectCount(new LambdaQueryWrapper<ShareParticipation>()
                .eq(ShareParticipation::getListingId, listingId)
                .eq(ShareParticipation::getParticipationStatus, ParticipationConstants.STATUS_PENDING));
        if (pending != null && pending > 0) {
            return;
        }
        shareListingMapper.update(null, new LambdaUpdateWrapper<ShareListing>()
                .eq(ShareListing::getId, listingId)
                .eq(ShareListing::getTradeStatus, ListingConstants.TRADE_IN_PROGRESS)
                .set(ShareListing::getTradeStatus, ListingConstants.TRADE_OPEN));
    }

    private ShareParticipation requireParticipation(Long id) {
        ShareParticipation participation = shareParticipationMapper.selectById(id);
        if (participation == null) {
            throw new BusinessException(404, "申请记录不存在");
        }
        return participation;
    }

    private void assertOwner(Long ownerId, ShareListing listing) {
        if (!listing.getOwnerAccountId().equals(ownerId)) {
            throw new BusinessException(403, "仅发布者可操作");
        }
    }

    private ListingContactVO contactOf(ShareListing listing) {
        ListingContactVO vo = new ListingContactVO();
        vo.setContactSnapshot(listing.getContactSnapshot());
        return vo;
    }

    private String loadApplicantName(Long applicantId) {
        ShareAccount account = shareAccountMapper.selectById(applicantId);
        return account != null ? account.getDisplayName() : null;
    }

    private Map<Long, ShareListing> loadListings(List<ShareParticipation> participations) {
        Set<Long> ids = participations.stream().map(ShareParticipation::getListingId).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return shareListingMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(ShareListing::getId, l -> l));
    }

    private Map<Long, String> loadApplicantNames(List<ShareParticipation> participations) {
        Set<Long> ids = participations.stream()
                .map(ShareParticipation::getApplicantAccountId)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return shareAccountMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(ShareAccount::getId, ShareAccount::getDisplayName));
    }

    private Map<Long, String> loadCoverUrisForListings(List<ShareListing> listings) {
        List<Long> coverIds = listings.stream()
                .map(ShareListing::getCoverAttachmentId)
                .filter(id -> id != null)
                .distinct()
                .toList();
        if (coverIds.isEmpty()) {
            return Map.of();
        }
        return shareListingAttachmentMapper.selectBatchIds(coverIds).stream()
                .collect(Collectors.toMap(ShareListingAttachment::getListingId, ShareListingAttachment::getStorageUri, (a, b) -> a));
    }

    private ParticipationVO toVO(ShareParticipation p, ShareListing listing, String applicantDisplayName) {
        ParticipationVO vo = new ParticipationVO();
        vo.setId(p.getId());
        vo.setListingId(p.getListingId());
        vo.setApplicantId(p.getApplicantAccountId());
        vo.setApplicantDisplayName(applicantDisplayName);
        vo.setApplyMessage(p.getApplyMessage());
        vo.setParticipationStatus(p.getParticipationStatus());
        vo.setAppliedAt(p.getAppliedAt());
        vo.setDecidedAt(p.getDecidedAt());
        vo.setCancelledAt(p.getCancelledAt());
        if (listing != null) {
            vo.setListingTitle(listing.getTitle());
            vo.setListingTradeStatus(listing.getTradeStatus());
        }
        return vo;
    }
}
