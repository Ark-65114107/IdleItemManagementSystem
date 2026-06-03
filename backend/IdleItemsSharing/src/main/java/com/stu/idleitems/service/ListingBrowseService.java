package com.stu.idleitems.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.EventTrackConstants;
import com.stu.idleitems.common.ListingConstants;
import com.stu.idleitems.dto.AttachmentVO;
import com.stu.idleitems.dto.PageResult;
import com.stu.idleitems.dto.PublicListingCardVO;
import com.stu.idleitems.dto.PublicListingDetailVO;
import com.stu.idleitems.entity.ShareAccount;
import com.stu.idleitems.entity.ShareListing;
import com.stu.idleitems.entity.ShareListingAttachment;
import com.stu.idleitems.entity.ShareTaxonomy;
import com.stu.idleitems.mapper.ShareAccountMapper;
import com.stu.idleitems.mapper.ShareListingAttachmentMapper;
import com.stu.idleitems.mapper.ShareListingMapper;
import com.stu.idleitems.mapper.ShareTaxonomyMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ListingBrowseService {

    private final ShareListingMapper shareListingMapper;
    private final ShareListingAttachmentMapper shareListingAttachmentMapper;
    private final ShareAccountMapper shareAccountMapper;
    private final ShareTaxonomyMapper shareTaxonomyMapper;
    private final TaxonomyService taxonomyService;
    private final ParticipationService participationService;
    private final EventTrackService eventTrackService;

    public PageResult<PublicListingCardVO> search(String keyword, Long taxonomyId, int page, int size, String sort) {
        List<Long> enabledTaxonomyIds = listEnabledTaxonomyIds();
        if (enabledTaxonomyIds.isEmpty()) {
            return new PageResult<>(List.of(), 0, page, size);
        }
        if (taxonomyId != null) {
            taxonomyService.requireEnabledById(taxonomyId);
        }

        LambdaQueryWrapper<ShareListing> wrapper = publicListingWrapper();
        wrapper.in(ShareListing::getTaxonomyId, enabledTaxonomyIds);
        if (taxonomyId != null) {
            List<Long> taxonomyScopeIds = taxonomyService.collectSelfAndDescendantIds(taxonomyId);
            wrapper.in(ShareListing::getTaxonomyId, taxonomyScopeIds);
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            List<Long> taxonomyMatchIds = taxonomyService.findEnabledIdsMatchingKeyword(kw);
            wrapper.and(w -> {
                w.like(ShareListing::getTitle, kw);
                if (!taxonomyMatchIds.isEmpty()) {
                    w.or().in(ShareListing::getTaxonomyId, taxonomyMatchIds);
                }
            });
        }
        applySort(wrapper, sort);

        Page<ShareListing> pageResult = shareListingMapper.selectPage(new Page<>(page, size), wrapper);
        List<ShareListing> records = pageResult.getRecords();
        if (records.isEmpty()) {
            return new PageResult<>(List.of(), pageResult.getTotal(), page, size);
        }

        Map<Long, String> taxonomyNames = loadTaxonomyNames(records);
        Map<Long, String> ownerNames = loadOwnerNames(records);
        Map<Long, String> coverUris = loadCoverUris(records);

        List<PublicListingCardVO> vos = records.stream().map(l -> {
            PublicListingCardVO vo = new PublicListingCardVO();
            vo.setId(l.getId());
            vo.setTitle(l.getTitle());
            vo.setCoverUri(coverUris.get(l.getId()));
            vo.setTaxonomyName(taxonomyNames.get(l.getTaxonomyId()));
            vo.setFirstVisibleAt(l.getFirstVisibleAt());
            vo.setOwnerDisplayName(ownerNames.get(l.getOwnerAccountId()));
            return vo;
        }).toList();

        return new PageResult<>(vos, pageResult.getTotal(), page, size);
    }

    @Transactional
    public PublicListingDetailVO getPublicDetail(Long id, Long viewerAccountId) {
        ShareListing listing = shareListingMapper.selectById(id);
        if (listing == null) {
            throw new BusinessException(404, "物品不存在或已下架");
        }
        boolean publicVisible = isPublicVisible(listing);
        boolean extendedVisible = participationService.canViewListingDetail(listing, viewerAccountId);
        if (!publicVisible && !extendedVisible) {
            throw new BusinessException(404, "物品不存在或已下架");
        }

        if (publicVisible) {
            shareListingMapper.update(null, new LambdaUpdateWrapper<ShareListing>()
                    .eq(ShareListing::getId, id)
                    .setSql("view_count = view_count + 1"));
            listing = shareListingMapper.selectById(id);
            if (viewerAccountId != null) {
                eventTrackService.track(viewerAccountId, EventTrackConstants.VIEW_LISTING,
                        EventTrackConstants.REF_LISTING, id);
            }
        }
        return toDetailVO(listing);
    }

    private void applySort(LambdaQueryWrapper<ShareListing> wrapper, String sort) {
        if (ListingConstants.SORT_HOT.equalsIgnoreCase(sort)) {
            wrapper.last("ORDER BY (IFNULL(view_count, 0) + (SELECT COUNT(*) FROM share_listing c "
                    + "WHERE c.taxonomy_id = share_listing.taxonomy_id AND c.is_deleted = 0 "
                    + "AND c.moderation_status = 'APPROVED' AND c.trade_status = 'OPEN')) DESC, id DESC");
            return;
        }
        wrapper.orderByDesc(ShareListing::getFirstVisibleAt)
                .orderByDesc(ShareListing::getId);
    }

    private LambdaQueryWrapper<ShareListing> publicListingWrapper() {
        return new LambdaQueryWrapper<ShareListing>()
                .eq(ShareListing::getIsDeleted, 0)
                .eq(ShareListing::getModerationStatus, ListingConstants.MOD_APPROVED)
                .eq(ShareListing::getTradeStatus, ListingConstants.TRADE_OPEN);
    }

    private boolean isPublicVisible(ShareListing listing) {
        if (listing == null || listing.getIsDeleted() != null && listing.getIsDeleted() == 1) {
            return false;
        }
        if (!ListingConstants.MOD_APPROVED.equals(listing.getModerationStatus())
                || !ListingConstants.TRADE_OPEN.equals(listing.getTradeStatus())) {
            return false;
        }
        try {
            taxonomyService.requireEnabledById(listing.getTaxonomyId());
            return true;
        } catch (BusinessException ex) {
            return false;
        }
    }

    private List<Long> listEnabledTaxonomyIds() {
        return taxonomyService.listEnabledFlat().stream()
                .map(t -> t.getId())
                .toList();
    }

    private PublicListingDetailVO toDetailVO(ShareListing listing) {
        PublicListingDetailVO vo = new PublicListingDetailVO();
        vo.setId(listing.getId());
        vo.setTitle(listing.getTitle());
        vo.setDescription(listing.getDescription());
        vo.setTaxonomyId(listing.getTaxonomyId());
        vo.setTaxonomyName(taxonomyService.buildFullPath(listing.getTaxonomyId()));
        vo.setTradeStatus(listing.getTradeStatus());
        vo.setOwnerId(listing.getOwnerAccountId());
        ShareAccount owner = shareAccountMapper.selectById(listing.getOwnerAccountId());
        if (owner != null) {
            vo.setOwnerDisplayName(owner.getDisplayName());
        }
        vo.setViewCount(listing.getViewCount());
        vo.setFirstVisibleAt(listing.getFirstVisibleAt());
        vo.setCreatedAt(listing.getCreatedAt());

        List<ShareListingAttachment> attachments = shareListingAttachmentMapper.selectList(
                new LambdaQueryWrapper<ShareListingAttachment>()
                        .eq(ShareListingAttachment::getListingId, listing.getId())
                        .orderByAsc(ShareListingAttachment::getSortNo)
                        .orderByAsc(ShareListingAttachment::getId));
        vo.setAttachments(attachments.stream().map(att -> {
            AttachmentVO a = new AttachmentVO();
            a.setId(att.getId());
            a.setUri(att.getStorageUri());
            a.setSortNo(att.getSortNo());
            a.setCover(att.getIsCover() != null && att.getIsCover() == 1);
            return a;
        }).toList());
        vo.setCoverUri(resolveCoverUri(listing, attachments));
        return vo;
    }

    private Map<Long, String> loadTaxonomyNames(List<ShareListing> listings) {
        List<Long> ids = listings.stream().map(ShareListing::getTaxonomyId).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return taxonomyService.buildFullPathMap(ids);
    }

    private Map<Long, String> loadOwnerNames(List<ShareListing> listings) {
        Set<Long> ids = listings.stream().map(ShareListing::getOwnerAccountId).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return shareAccountMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(ShareAccount::getId, ShareAccount::getDisplayName));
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
}
