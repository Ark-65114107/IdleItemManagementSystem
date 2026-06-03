package com.stu.idleitems.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.EventTrackConstants;
import com.stu.idleitems.common.ListingConstants;
import com.stu.idleitems.common.ParticipationConstants;
import com.stu.idleitems.dto.AttachmentVO;
import com.stu.idleitems.dto.ListingCreateRequest;
import com.stu.idleitems.dto.ListingDetailVO;
import com.stu.idleitems.dto.ListingSummaryVO;
import com.stu.idleitems.dto.ListingUpdateRequest;
import com.stu.idleitems.dto.PageResult;
import com.stu.idleitems.dto.ReviewBriefVO;
import com.stu.idleitems.entity.ShareAccount;
import com.stu.idleitems.entity.ShareListing;
import com.stu.idleitems.entity.ShareListingAttachment;
import com.stu.idleitems.entity.ShareOperateLog;
import com.stu.idleitems.entity.ShareParticipation;
import com.stu.idleitems.entity.ShareReviewCase;
import com.stu.idleitems.entity.ShareTaxonomy;
import com.stu.idleitems.mapper.ShareAccountMapper;
import com.stu.idleitems.mapper.ShareListingAttachmentMapper;
import com.stu.idleitems.mapper.ShareListingMapper;
import com.stu.idleitems.mapper.ShareOperateLogMapper;
import com.stu.idleitems.mapper.ShareParticipationMapper;
import com.stu.idleitems.mapper.ShareReviewCaseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ListingService {

    private final ShareListingMapper shareListingMapper;
    private final ShareListingAttachmentMapper shareListingAttachmentMapper;
    private final ShareReviewCaseMapper shareReviewCaseMapper;
    private final ShareParticipationMapper shareParticipationMapper;
    private final ShareOperateLogMapper shareOperateLogMapper;
    private final ShareAccountMapper shareAccountMapper;
    private final TaxonomyService taxonomyService;
    private final FileStorageService fileStorageService;
    private final EventTrackService eventTrackService;
    private final ChatService chatService;

    @Transactional
    public ListingDetailVO create(Long ownerId, ListingCreateRequest request, List<MultipartFile> files) {
        validateFiles(files);
        ShareTaxonomy taxonomy = taxonomyService.requireEnabledById(request.getTaxonomyId());

        ShareListing listing = new ShareListing();
        listing.setOwnerAccountId(ownerId);
        listing.setTaxonomyId(taxonomy.getId());
        listing.setTitle(request.getTitle().trim());
        listing.setDescription(request.getDescription().trim());
        listing.setContactSnapshot(request.getContactSnapshot().trim());
        listing.setTradeStatus(ListingConstants.TRADE_OPEN);
        listing.setModerationStatus(ListingConstants.MOD_PENDING);
        listing.setViewCount(0);
        listing.setVersionNo(1);
        listing.setIsDeleted(0);
        shareListingMapper.insert(listing);

        List<ShareListingAttachment> attachments = saveAttachments(listing.getId(), files);
        int coverIndex = resolveCoverIndex(request.getCoverSortNo(), attachments.size());
        applyCover(listing, attachments, coverIndex);

        ShareReviewCase reviewCase = new ShareReviewCase();
        reviewCase.setListingId(listing.getId());
        reviewCase.setCaseSeq(1);
        reviewCase.setCaseType(ListingConstants.CASE_TYPE_INITIAL);
        reviewCase.setTitleSnapshot(listing.getTitle());
        reviewCase.setDescriptionSnapshot(listing.getDescription());
        reviewCase.setCaseStatus(ListingConstants.CASE_PENDING);
        shareReviewCaseMapper.insert(reviewCase);

        listing.setCurrentReviewCaseId(reviewCase.getId());
        shareListingMapper.updateById(listing);

        eventTrackService.track(ownerId, EventTrackConstants.PUBLISH_SUBMIT,
                EventTrackConstants.REF_LISTING, listing.getId());
        return buildDetailVO(shareListingMapper.selectById(listing.getId()), true);
    }

    public PageResult<ListingSummaryVO> listMine(Long ownerId, String moderationStatus, String tradeStatus,
                                                 int page, int size) {
        LambdaQueryWrapper<ShareListing> wrapper = new LambdaQueryWrapper<ShareListing>()
                .eq(ShareListing::getOwnerAccountId, ownerId)
                .eq(ShareListing::getIsDeleted, 0)
                .orderByDesc(ShareListing::getCreatedAt);
        if (StringUtils.hasText(moderationStatus)) {
            wrapper.eq(ShareListing::getModerationStatus, moderationStatus.trim());
        }
        if (StringUtils.hasText(tradeStatus)) {
            String trade = tradeStatus.trim();
            if (!ListingConstants.TRADE_OPEN.equals(trade)
                    && !ListingConstants.TRADE_IN_PROGRESS.equals(trade)
                    && !ListingConstants.TRADE_COMPLETED.equals(trade)
                    && !ListingConstants.TRADE_WITHDRAWN.equals(trade)) {
                throw new BusinessException(400, "无效的业务状态");
            }
            wrapper.eq(ShareListing::getTradeStatus, trade);
        }
        Page<ShareListing> pageResult = shareListingMapper.selectPage(new Page<>(page, size), wrapper);
        List<ShareListing> records = pageResult.getRecords();
        if (records.isEmpty()) {
            return new PageResult<>(List.of(), pageResult.getTotal(), page, size);
        }
        Map<Long, String> taxonomyNames = loadTaxonomyNames(records);
        Map<Long, String> coverUris = loadCoverUris(records);
        Map<Long, String> rejectReasons = loadRejectReasons(records);
        List<ListingSummaryVO> vos = records.stream().map(l -> {
            ListingSummaryVO vo = new ListingSummaryVO();
            vo.setId(l.getId());
            vo.setTitle(l.getTitle());
            vo.setCoverUri(coverUris.get(l.getId()));
            vo.setTaxonomyName(taxonomyNames.get(l.getTaxonomyId()));
            vo.setModerationStatus(l.getModerationStatus());
            vo.setTradeStatus(l.getTradeStatus());
            vo.setRejectReason(rejectReasons.get(l.getId()));
            vo.setCreatedAt(l.getCreatedAt());
            vo.setOffShelfReason(l.getOffShelfReason());
            vo.setOffShelfAt(l.getOffShelfAt());
            return vo;
        }).toList();
        return new PageResult<>(vos, pageResult.getTotal(), page, size);
    }

    @Transactional
    public ListingDetailVO withdrawByOwner(Long id, Long ownerId, String reason) {
        ShareListing listing = requireListing(id);
        assertOwner(listing, ownerId);
        applyOffShelf(listing.getId(), ListingConstants.OFF_SHELF_OWNER, reason);
        writeOperateLog(ownerId, id, "OWNER_OFF_SHELF", reason);
        return buildDetailVO(shareListingMapper.selectById(id), true);
    }

    @Transactional
    public ListingDetailVO forceOffShelfByAdmin(Long id, Long adminId, String reason) {
        ShareListing listing = requireListing(id);
        if (!ListingConstants.MOD_APPROVED.equals(listing.getModerationStatus())) {
            throw new BusinessException(400, "仅已审核通过的发布可强制下架");
        }
        if (ListingConstants.TRADE_WITHDRAWN.equals(listing.getTradeStatus())) {
            throw new BusinessException(400, "物品已下架");
        }
        String remark = reason == null ? null : reason.trim();
        if (remark == null || remark.isEmpty()) {
            throw new BusinessException(400, "请填写下架原因");
        }
        applyOffShelf(listing.getId(), ListingConstants.OFF_SHELF_ADMIN, remark);
        writeOperateLog(adminId, id, "FORCE_OFF_SHELF", remark);
        return buildDetailVO(shareListingMapper.selectById(id), true);
    }

    public ListingDetailVO getDetail(Long id, Long viewerId, boolean isAdmin) {
        ShareListing listing = requireListing(id);
        if (!isAdmin && !listing.getOwnerAccountId().equals(viewerId)) {
            throw new BusinessException(404, "发布不存在");
        }
        return buildDetailVO(listing, true);
    }

    @Transactional
    public ListingDetailVO update(Long id, Long ownerId, ListingUpdateRequest request) {
        ShareListing listing = requireListing(id);
        assertOwner(listing, ownerId);
        assertEditable(listing);

        taxonomyService.requireEnabledById(request.getTaxonomyId());
        listing.setTaxonomyId(request.getTaxonomyId());
        listing.setTitle(request.getTitle().trim());
        listing.setDescription(request.getDescription().trim());
        listing.setContactSnapshot(request.getContactSnapshot().trim());
        shareListingMapper.updateById(listing);

        if (ListingConstants.MOD_PENDING.equals(listing.getModerationStatus())) {
            syncPendingCaseSnapshot(listing);
        }
        return buildDetailVO(shareListingMapper.selectById(id), true);
    }

    @Transactional
    public ListingDetailVO resubmit(Long id, Long ownerId) {
        ShareListing listing = requireListing(id);
        assertOwner(listing, ownerId);
        assertResubmittable(listing);

        int nextSeq = nextCaseSeq(listing.getId());
        ShareReviewCase reviewCase = new ShareReviewCase();
        reviewCase.setListingId(listing.getId());
        reviewCase.setCaseSeq(nextSeq);
        reviewCase.setCaseType(ListingConstants.CASE_TYPE_REVISION);
        reviewCase.setTitleSnapshot(listing.getTitle());
        reviewCase.setDescriptionSnapshot(listing.getDescription());
        reviewCase.setCaseStatus(ListingConstants.CASE_PENDING);
        shareReviewCaseMapper.insert(reviewCase);

        listing.setModerationStatus(ListingConstants.MOD_PENDING);
        listing.setCurrentReviewCaseId(reviewCase.getId());
        shareListingMapper.updateById(listing);

        return buildDetailVO(shareListingMapper.selectById(id), true);
    }

    private void assertResubmittable(ShareListing listing) {
        if (ListingConstants.MOD_REJECTED.equals(listing.getModerationStatus())) {
            if (!ListingConstants.TRADE_OPEN.equals(listing.getTradeStatus())) {
                throw new BusinessException(400, "当前状态不可再次提交");
            }
            return;
        }
        if (ListingConstants.MOD_APPROVED.equals(listing.getModerationStatus())) {
            if (ListingConstants.TRADE_OPEN.equals(listing.getTradeStatus())
                    || ListingConstants.TRADE_IN_PROGRESS.equals(listing.getTradeStatus())) {
                return;
            }
            throw new BusinessException(400, "当前状态不可申请修改审核");
        }
        throw new BusinessException(400, "当前状态不可提交审核");
    }

    public ShareListing requireListing(Long id) {
        ShareListing listing = shareListingMapper.selectById(id);
        if (listing == null || listing.getIsDeleted() != null && listing.getIsDeleted() == 1) {
            throw new BusinessException(404, "发布不存在");
        }
        return listing;
    }

    public void assertOwner(ShareListing listing, Long ownerId) {
        if (!listing.getOwnerAccountId().equals(ownerId)) {
            throw new BusinessException(403, "无权操作该发布");
        }
    }

    private void applyOffShelf(Long listingId, String offShelfBy, String reason) {
        ShareListing listing = requireListing(listingId);
        if (!ListingConstants.MOD_APPROVED.equals(listing.getModerationStatus())) {
            throw new BusinessException(400, "仅已通过审核的发布可下架");
        }
        if (ListingConstants.TRADE_WITHDRAWN.equals(listing.getTradeStatus())) {
            throw new BusinessException(400, "物品已下架");
        }
        if (ListingConstants.TRADE_COMPLETED.equals(listing.getTradeStatus())) {
            throw new BusinessException(400, "已完成的分享不可下架");
        }
        if (!ListingConstants.TRADE_OPEN.equals(listing.getTradeStatus())
                && !ListingConstants.TRADE_IN_PROGRESS.equals(listing.getTradeStatus())) {
            throw new BusinessException(400, "当前状态不可下架");
        }
        LocalDateTime now = LocalDateTime.now();
        String remark = reason != null && !reason.isBlank() ? reason.trim() : null;

        shareParticipationMapper.update(null, new LambdaUpdateWrapper<ShareParticipation>()
                .eq(ShareParticipation::getListingId, listingId)
                .eq(ShareParticipation::getParticipationStatus, ParticipationConstants.STATUS_PENDING)
                .set(ShareParticipation::getParticipationStatus, ParticipationConstants.STATUS_REJECTED)
                .set(ShareParticipation::getDecidedAt, now));

        shareListingMapper.update(null, new LambdaUpdateWrapper<ShareListing>()
                .eq(ShareListing::getId, listingId)
                .set(ShareListing::getTradeStatus, ListingConstants.TRADE_WITHDRAWN)
                .set(ShareListing::getOffShelfBy, offShelfBy)
                .set(ShareListing::getOffShelfReason, remark)
                .set(ShareListing::getOffShelfAt, now));
        chatService.markListingConversationsReadOnly(listingId);
    }

    private void writeOperateLog(Long operatorId, Long listingId, String actionCode, String remark) {
        ShareOperateLog log = new ShareOperateLog();
        log.setOperatorAccountId(operatorId);
        log.setTargetType("LISTING");
        log.setTargetId(listingId);
        log.setActionCode(actionCode);
        if (remark != null && !remark.isBlank()) {
            log.setActionRemark(remark.trim());
        }
        shareOperateLogMapper.insert(log);
    }

    public void assertEditable(ShareListing listing) {
        if (ListingConstants.MOD_REJECTED.equals(listing.getModerationStatus())) {
            return;
        }
        if (ListingConstants.MOD_PENDING.equals(listing.getModerationStatus())) {
            ShareReviewCase current = loadCurrentCase(listing);
            if (current != null && ListingConstants.CASE_PENDING.equals(current.getCaseStatus())) {
                return;
            }
        }
        throw new BusinessException(400, "当前状态不可编辑");
    }

    public ListingDetailVO buildDetailVO(ShareListing listing, boolean withAttachments) {
        ListingDetailVO vo = new ListingDetailVO();
        vo.setId(listing.getId());
        vo.setTitle(listing.getTitle());
        vo.setDescription(listing.getDescription());
        vo.setContactSnapshot(listing.getContactSnapshot());
        vo.setTaxonomyId(listing.getTaxonomyId());
        vo.setTaxonomyName(taxonomyService.getById(listing.getTaxonomyId()).getName());
        vo.setTradeStatus(listing.getTradeStatus());
        vo.setModerationStatus(listing.getModerationStatus());
        vo.setOwnerId(listing.getOwnerAccountId());
        ShareAccount owner = shareAccountMapper.selectById(listing.getOwnerAccountId());
        if (owner != null) {
            vo.setOwnerDisplayName(owner.getDisplayName());
        }
        vo.setCreatedAt(listing.getCreatedAt());
        vo.setUpdatedAt(listing.getUpdatedAt());
        vo.setFirstVisibleAt(listing.getFirstVisibleAt());
        vo.setOffShelfBy(listing.getOffShelfBy());
        vo.setOffShelfReason(listing.getOffShelfReason());
        vo.setOffShelfAt(listing.getOffShelfAt());

        if (withAttachments) {
            List<ShareListingAttachment> attachments = listAttachments(listing.getId());
            vo.setAttachments(toAttachmentVOs(attachments));
            vo.setCoverUri(resolveCoverUri(listing, attachments));
        } else {
            vo.setCoverUri(resolveCoverUri(listing, listAttachments(listing.getId())));
        }

        ShareReviewCase current = loadCurrentCase(listing);
        if (current != null) {
            vo.setCurrentReview(toReviewBrief(current));
        }
        return vo;
    }

    List<ShareListingAttachment> listAttachments(Long listingId) {
        return shareListingAttachmentMapper.selectList(new LambdaQueryWrapper<ShareListingAttachment>()
                .eq(ShareListingAttachment::getListingId, listingId)
                .orderByAsc(ShareListingAttachment::getSortNo)
                .orderByAsc(ShareListingAttachment::getId));
    }

    private void validateFiles(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new BusinessException(400, "请至少上传一张图片");
        }
        if (files.size() > ListingConstants.MAX_ATTACHMENTS) {
            throw new BusinessException(400, "最多上传 " + ListingConstants.MAX_ATTACHMENTS + " 张图片");
        }
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                throw new BusinessException(400, "请至少上传一张图片");
            }
        }
    }

    private List<ShareListingAttachment> saveAttachments(Long listingId, List<MultipartFile> files) {
        List<ShareListingAttachment> result = new ArrayList<>();
        int sort = 0;
        for (MultipartFile file : files) {
            String uri = fileStorageService.saveListingAttachment(listingId, file);
            ShareListingAttachment attachment = new ShareListingAttachment();
            attachment.setListingId(listingId);
            attachment.setStorageUri(uri);
            attachment.setMimeType(file.getContentType());
            attachment.setSortNo(sort++);
            attachment.setIsCover(0);
            shareListingAttachmentMapper.insert(attachment);
            result.add(attachment);
        }
        return result;
    }

    private int resolveCoverIndex(Integer coverSortNo, int size) {
        if (coverSortNo == null || coverSortNo < 0 || coverSortNo >= size) {
            return 0;
        }
        return coverSortNo;
    }

    private void applyCover(ShareListing listing, List<ShareListingAttachment> attachments, int coverIndex) {
        for (int i = 0; i < attachments.size(); i++) {
            ShareListingAttachment att = attachments.get(i);
            att.setIsCover(i == coverIndex ? 1 : 0);
            shareListingAttachmentMapper.updateById(att);
        }
        listing.setCoverAttachmentId(attachments.get(coverIndex).getId());
        shareListingMapper.updateById(listing);
    }

    private void syncPendingCaseSnapshot(ShareListing listing) {
        ShareReviewCase current = loadCurrentCase(listing);
        if (current == null) {
            return;
        }
        current.setTitleSnapshot(listing.getTitle());
        current.setDescriptionSnapshot(listing.getDescription());
        shareReviewCaseMapper.updateById(current);
    }

    private int nextCaseSeq(Long listingId) {
        ShareReviewCase last = shareReviewCaseMapper.selectOne(new LambdaQueryWrapper<ShareReviewCase>()
                .eq(ShareReviewCase::getListingId, listingId)
                .orderByDesc(ShareReviewCase::getCaseSeq)
                .last("LIMIT 1"));
        return last == null ? 1 : last.getCaseSeq() + 1;
    }

    private ShareReviewCase loadCurrentCase(ShareListing listing) {
        if (listing.getCurrentReviewCaseId() == null) {
            return null;
        }
        return shareReviewCaseMapper.selectById(listing.getCurrentReviewCaseId());
    }

    private Map<Long, String> loadTaxonomyNames(List<ShareListing> listings) {
        List<Long> ids = listings.stream().map(ShareListing::getTaxonomyId).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return taxonomyService.listAll().stream()
                .filter(t -> ids.contains(t.getId()))
                .collect(Collectors.toMap(com.stu.idleitems.dto.TaxonomyVO::getId, com.stu.idleitems.dto.TaxonomyVO::getName, (a, b) -> a));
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
                .collect(Collectors.toMap(ShareListingAttachment::getListingId, ShareListingAttachment::getStorageUri, (a, b) -> a));
    }

    private Map<Long, String> loadRejectReasons(List<ShareListing> listings) {
        List<Long> caseIds = listings.stream()
                .filter(l -> ListingConstants.MOD_REJECTED.equals(l.getModerationStatus()))
                .map(ShareListing::getCurrentReviewCaseId)
                .filter(id -> id != null)
                .toList();
        if (caseIds.isEmpty()) {
            return Map.of();
        }
        return shareReviewCaseMapper.selectBatchIds(caseIds).stream()
                .filter(c -> ListingConstants.CASE_REJECTED.equals(c.getCaseStatus()))
                .collect(Collectors.toMap(ShareReviewCase::getListingId, ShareReviewCase::getRejectReason, (a, b) -> a));
    }

    private String resolveCoverUri(ShareListing listing, List<ShareListingAttachment> attachments) {
        if (listing.getCoverAttachmentId() != null) {
            for (ShareListingAttachment att : attachments) {
                if (att.getId().equals(listing.getCoverAttachmentId())) {
                    return att.getStorageUri();
                }
            }
        }
        return attachments.isEmpty() ? null : attachments.get(0).getStorageUri();
    }

    private List<AttachmentVO> toAttachmentVOs(List<ShareListingAttachment> attachments) {
        return attachments.stream().map(att -> {
            AttachmentVO vo = new AttachmentVO();
            vo.setId(att.getId());
            vo.setUri(att.getStorageUri());
            vo.setSortNo(att.getSortNo());
            vo.setCover(att.getIsCover() != null && att.getIsCover() == 1);
            return vo;
        }).toList();
    }

    private ReviewBriefVO toReviewBrief(ShareReviewCase reviewCase) {
        ReviewBriefVO vo = new ReviewBriefVO();
        vo.setCaseId(reviewCase.getId());
        vo.setCaseSeq(reviewCase.getCaseSeq());
        vo.setCaseType(reviewCase.getCaseType());
        vo.setCaseStatus(reviewCase.getCaseStatus());
        vo.setRejectReason(reviewCase.getRejectReason());
        vo.setSubmittedAt(reviewCase.getSubmittedAt());
        vo.setReviewedAt(reviewCase.getReviewedAt());
        return vo;
    }
}
