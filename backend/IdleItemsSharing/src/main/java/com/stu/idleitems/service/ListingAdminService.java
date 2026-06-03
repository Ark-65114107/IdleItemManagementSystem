package com.stu.idleitems.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.stu.idleitems.dto.AdminListingSummaryVO;
import com.stu.idleitems.dto.PageResult;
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
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ListingAdminService {

    private final ShareListingMapper shareListingMapper;
    private final ShareListingAttachmentMapper shareListingAttachmentMapper;
    private final ShareTaxonomyMapper shareTaxonomyMapper;
    private final ShareAccountMapper shareAccountMapper;
    private final ListingService listingService;

    public PageResult<AdminListingSummaryVO> listListings(String moderationStatus, String tradeStatus,
                                                          int page, int size) {
        LambdaQueryWrapper<ShareListing> wrapper = new LambdaQueryWrapper<ShareListing>()
                .eq(ShareListing::getIsDeleted, 0)
                .orderByDesc(ShareListing::getCreatedAt);
        if (StringUtils.hasText(moderationStatus)) {
            wrapper.eq(ShareListing::getModerationStatus, moderationStatus.trim());
        }
        if (StringUtils.hasText(tradeStatus)) {
            wrapper.eq(ShareListing::getTradeStatus, tradeStatus.trim());
        }
        Page<ShareListing> pageResult = shareListingMapper.selectPage(new Page<>(page, size), wrapper);
        List<ShareListing> records = pageResult.getRecords();
        if (records.isEmpty()) {
            return new PageResult<>(List.of(), pageResult.getTotal(), page, size);
        }
        Map<Long, String> ownerNames = loadOwnerNames(records);
        Map<Long, String> taxonomyNames = loadTaxonomyNames(records);
        Map<Long, String> coverUris = loadCoverUris(records);

        List<AdminListingSummaryVO> vos = records.stream().map(l -> {
            AdminListingSummaryVO vo = new AdminListingSummaryVO();
            vo.setId(l.getId());
            vo.setTitle(l.getTitle());
            vo.setCoverUri(coverUris.get(l.getId()));
            vo.setOwnerDisplayName(ownerNames.get(l.getOwnerAccountId()));
            vo.setTaxonomyName(taxonomyNames.get(l.getTaxonomyId()));
            vo.setModerationStatus(l.getModerationStatus());
            vo.setTradeStatus(l.getTradeStatus());
            vo.setOffShelfBy(l.getOffShelfBy());
            vo.setOffShelfReason(l.getOffShelfReason());
            vo.setOffShelfAt(l.getOffShelfAt());
            vo.setCreatedAt(l.getCreatedAt());
            return vo;
        }).toList();
        return new PageResult<>(vos, pageResult.getTotal(), page, size);
    }

    private Map<Long, String> loadTaxonomyNames(List<ShareListing> listings) {
        Set<Long> ids = listings.stream().map(ShareListing::getTaxonomyId).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return shareTaxonomyMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(ShareTaxonomy::getId, ShareTaxonomy::getName));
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

    private Map<Long, String> loadOwnerNames(List<ShareListing> listings) {
        Set<Long> ids = listings.stream().map(ShareListing::getOwnerAccountId).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return shareAccountMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(ShareAccount::getId, ShareAccount::getDisplayName));
    }
}
