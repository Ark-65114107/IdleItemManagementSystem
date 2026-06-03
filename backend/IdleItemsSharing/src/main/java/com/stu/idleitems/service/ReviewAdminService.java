package com.stu.idleitems.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.ListingConstants;
import com.stu.idleitems.dto.ListingDetailVO;
import com.stu.idleitems.dto.PageResult;
import com.stu.idleitems.dto.ReviewCaseDetailVO;
import com.stu.idleitems.dto.ReviewPendingVO;
import com.stu.idleitems.entity.ShareAccount;
import com.stu.idleitems.entity.ShareListing;
import com.stu.idleitems.entity.ShareListingAttachment;
import com.stu.idleitems.entity.ShareOperateLog;
import com.stu.idleitems.entity.ShareReviewCase;
import com.stu.idleitems.entity.ShareTaxonomy;
import com.stu.idleitems.mapper.ShareAccountMapper;
import com.stu.idleitems.mapper.ShareListingAttachmentMapper;
import com.stu.idleitems.mapper.ShareListingMapper;
import com.stu.idleitems.mapper.ShareOperateLogMapper;
import com.stu.idleitems.mapper.ShareReviewCaseMapper;
import com.stu.idleitems.mapper.ShareTaxonomyMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewAdminService {

    private final ShareReviewCaseMapper shareReviewCaseMapper;
    private final ShareListingMapper shareListingMapper;
    private final ShareListingAttachmentMapper shareListingAttachmentMapper;
    private final ShareAccountMapper shareAccountMapper;
    private final ShareTaxonomyMapper shareTaxonomyMapper;
    private final ShareOperateLogMapper shareOperateLogMapper;
    private final ListingService listingService;

    public PageResult<ReviewPendingVO> listCases(String caseStatus, int page, int size) {
        String status = resolveCaseStatusFilter(caseStatus);
        LambdaQueryWrapper<ShareReviewCase> wrapper = new LambdaQueryWrapper<ShareReviewCase>()
                .eq(ShareReviewCase::getCaseStatus, status);
        if (ListingConstants.CASE_PENDING.equals(status)) {
            wrapper.orderByAsc(ShareReviewCase::getSubmittedAt);
        } else {
            wrapper.orderByDesc(ShareReviewCase::getReviewedAt);
        }

        Page<ShareReviewCase> pageResult = shareReviewCaseMapper.selectPage(new Page<>(page, size), wrapper);
        List<ShareReviewCase> cases = pageResult.getRecords();
        if (cases.isEmpty()) {
            return new PageResult<>(List.of(), pageResult.getTotal(), page, size);
        }

        List<Long> listingIds = cases.stream().map(ShareReviewCase::getListingId).distinct().toList();
        Map<Long, ShareListing> listingMap = shareListingMapper.selectBatchIds(listingIds).stream()
                .collect(Collectors.toMap(ShareListing::getId, l -> l));

        List<Long> ownerIds = listingMap.values().stream().map(ShareListing::getOwnerAccountId).distinct().toList();
        Map<Long, String> ownerNames = shareAccountMapper.selectBatchIds(ownerIds).stream()
                .collect(Collectors.toMap(ShareAccount::getId, ShareAccount::getDisplayName));

        List<Long> taxonomyIds = listingMap.values().stream().map(ShareListing::getTaxonomyId).distinct().toList();
        Map<Long, String> taxonomyNames = shareTaxonomyMapper.selectBatchIds(taxonomyIds).stream()
                .collect(Collectors.toMap(ShareTaxonomy::getId, ShareTaxonomy::getName));

        List<Long> coverIds = listingMap.values().stream()
                .map(ShareListing::getCoverAttachmentId)
                .filter(id -> id != null)
                .toList();
        Map<Long, String> coverUris = coverIds.isEmpty() ? Map.of() : shareListingAttachmentMapper.selectBatchIds(coverIds).stream()
                .collect(Collectors.toMap(ShareListingAttachment::getListingId, ShareListingAttachment::getStorageUri, (a, b) -> a));

        List<ReviewPendingVO> vos = cases.stream().map(c -> {
            ShareListing listing = listingMap.get(c.getListingId());
            ReviewPendingVO vo = new ReviewPendingVO();
            vo.setCaseId(c.getId());
            vo.setListingId(c.getListingId());
            vo.setCaseSeq(c.getCaseSeq());
            vo.setCaseType(c.getCaseType());
            vo.setTitleSnapshot(c.getTitleSnapshot());
            vo.setCaseStatus(c.getCaseStatus());
            vo.setSubmittedAt(c.getSubmittedAt());
            vo.setReviewedAt(c.getReviewedAt());
            vo.setRejectReason(c.getRejectReason());
            if (listing != null) {
                vo.setOwnerDisplayName(ownerNames.get(listing.getOwnerAccountId()));
                vo.setTaxonomyName(taxonomyNames.get(listing.getTaxonomyId()));
                vo.setCoverUri(coverUris.get(listing.getId()));
            }
            return vo;
        }).toList();

        return new PageResult<>(vos, pageResult.getTotal(), page, size);
    }

    private String resolveCaseStatusFilter(String caseStatus) {
        if (!StringUtils.hasText(caseStatus)) {
            return ListingConstants.CASE_PENDING;
        }
        String status = caseStatus.trim().toUpperCase();
        if (ListingConstants.CASE_PENDING.equals(status) || ListingConstants.CASE_APPROVED.equals(status)) {
            return status;
        }
        throw new BusinessException(400, "工单状态仅支持 PENDING 或 APPROVED");
    }

    public ReviewCaseDetailVO getCaseDetail(Long caseId) {
        ShareReviewCase reviewCase = requirePendingOrAnyCase(caseId);
        ShareListing listing = listingService.requireListing(reviewCase.getListingId());
        ListingDetailVO listingVo = listingService.buildDetailVO(listing, true);

        ReviewCaseDetailVO vo = new ReviewCaseDetailVO();
        vo.setCaseId(reviewCase.getId());
        vo.setListingId(reviewCase.getListingId());
        vo.setCaseSeq(reviewCase.getCaseSeq());
        vo.setCaseType(reviewCase.getCaseType());
        vo.setCaseStatus(reviewCase.getCaseStatus());
        vo.setTitleSnapshot(reviewCase.getTitleSnapshot());
        vo.setDescriptionSnapshot(reviewCase.getDescriptionSnapshot());
        vo.setRejectReason(reviewCase.getRejectReason());
        vo.setListing(listingVo);
        return vo;
    }

    @Transactional
    public void approve(Long caseId, Long reviewerId) {
        ShareReviewCase reviewCase = requirePendingCase(caseId);
        LocalDateTime now = LocalDateTime.now();

        int updated = shareReviewCaseMapper.update(null, new LambdaUpdateWrapper<ShareReviewCase>()
                .eq(ShareReviewCase::getId, caseId)
                .eq(ShareReviewCase::getCaseStatus, ListingConstants.CASE_PENDING)
                .set(ShareReviewCase::getCaseStatus, ListingConstants.CASE_APPROVED)
                .set(ShareReviewCase::getReviewerAccountId, reviewerId)
                .set(ShareReviewCase::getReviewedAt, now));
        if (updated == 0) {
            throw new BusinessException(400, "该审核单已处理");
        }

        ShareListing listing = listingService.requireListing(reviewCase.getListingId());
        LambdaUpdateWrapper<ShareListing> listingUpdate = new LambdaUpdateWrapper<ShareListing>()
                .eq(ShareListing::getId, listing.getId())
                .set(ShareListing::getModerationStatus, ListingConstants.MOD_APPROVED);
        if (listing.getFirstVisibleAt() == null) {
            listingUpdate.set(ShareListing::getFirstVisibleAt, now);
        }
        shareListingMapper.update(null, listingUpdate);

        writeOperateLog(reviewerId, listing.getId(), "REVIEW_APPROVE", null);
    }

    @Transactional
    public void reject(Long caseId, Long reviewerId, String rejectReason) {
        ShareReviewCase reviewCase = requirePendingCase(caseId);
        String reason = rejectReason == null ? null : rejectReason.trim();
        if (reason == null || reason.isEmpty()) {
            throw new BusinessException(400, "请填写驳回原因");
        }
        LocalDateTime now = LocalDateTime.now();

        int updated = shareReviewCaseMapper.update(null, new LambdaUpdateWrapper<ShareReviewCase>()
                .eq(ShareReviewCase::getId, caseId)
                .eq(ShareReviewCase::getCaseStatus, ListingConstants.CASE_PENDING)
                .set(ShareReviewCase::getCaseStatus, ListingConstants.CASE_REJECTED)
                .set(ShareReviewCase::getRejectReason, reason)
                .set(ShareReviewCase::getReviewerAccountId, reviewerId)
                .set(ShareReviewCase::getReviewedAt, now));
        if (updated == 0) {
            throw new BusinessException(400, "该审核单已处理");
        }

        ShareListing listing = listingService.requireListing(reviewCase.getListingId());
        shareListingMapper.update(null, new LambdaUpdateWrapper<ShareListing>()
                .eq(ShareListing::getId, listing.getId())
                .set(ShareListing::getModerationStatus, ListingConstants.MOD_REJECTED));

        writeOperateLog(reviewerId, listing.getId(), "REVIEW_REJECT", reason);
    }

    private ShareReviewCase requirePendingCase(Long caseId) {
        ShareReviewCase reviewCase = shareReviewCaseMapper.selectById(caseId);
        if (reviewCase == null) {
            throw new BusinessException(404, "审核单不存在");
        }
        if (!ListingConstants.CASE_PENDING.equals(reviewCase.getCaseStatus())) {
            throw new BusinessException(400, "该审核单已处理");
        }
        return reviewCase;
    }

    private ShareReviewCase requirePendingOrAnyCase(Long caseId) {
        ShareReviewCase reviewCase = shareReviewCaseMapper.selectById(caseId);
        if (reviewCase == null) {
            throw new BusinessException(404, "审核单不存在");
        }
        return reviewCase;
    }

    private void writeOperateLog(Long operatorId, Long listingId, String actionCode, String remark) {
        ShareOperateLog log = new ShareOperateLog();
        log.setOperatorAccountId(operatorId);
        log.setTargetType("LISTING");
        log.setTargetId(listingId);
        log.setActionCode(actionCode);
        log.setActionRemark(remark);
        shareOperateLogMapper.insert(log);
    }
}
