package com.stu.idleitems.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.ListingConstants;
import com.stu.idleitems.dto.AttachmentVO;
import com.stu.idleitems.dto.ListingDetailVO;
import com.stu.idleitems.entity.ShareListing;
import com.stu.idleitems.entity.ShareListingAttachment;
import com.stu.idleitems.mapper.ShareListingAttachmentMapper;
import com.stu.idleitems.mapper.ShareListingMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListingAttachmentService {

    private final ShareListingMapper shareListingMapper;
    private final ShareListingAttachmentMapper shareListingAttachmentMapper;
    private final ListingService listingService;
    private final FileStorageService fileStorageService;

    @Transactional
    public ListingDetailVO add(Long listingId, Long ownerId, MultipartFile file) {
        ShareListing listing = listingService.requireListing(listingId);
        listingService.assertOwner(listing, ownerId);
        listingService.assertEditable(listing);

        long count = shareListingAttachmentMapper.selectCount(new LambdaQueryWrapper<ShareListingAttachment>()
                .eq(ShareListingAttachment::getListingId, listingId));
        if (count >= ListingConstants.MAX_ATTACHMENTS) {
            throw new BusinessException(400, "最多上传 " + ListingConstants.MAX_ATTACHMENTS + " 张图片");
        }

        int maxSort = shareListingAttachmentMapper.selectList(new LambdaQueryWrapper<ShareListingAttachment>()
                        .eq(ShareListingAttachment::getListingId, listingId)
                        .orderByDesc(ShareListingAttachment::getSortNo)
                        .last("LIMIT 1"))
                .stream()
                .mapToInt(ShareListingAttachment::getSortNo)
                .max()
                .orElse(-1);

        String uri = fileStorageService.saveListingAttachment(listingId, file);
        ShareListingAttachment attachment = new ShareListingAttachment();
        attachment.setListingId(listingId);
        attachment.setStorageUri(uri);
        attachment.setMimeType(file.getContentType());
        attachment.setSortNo(maxSort + 1);
        attachment.setIsCover(count == 0 ? 1 : 0);
        shareListingAttachmentMapper.insert(attachment);

        if (count == 0) {
            listing.setCoverAttachmentId(attachment.getId());
            shareListingMapper.updateById(listing);
        }
        return listingService.buildDetailVO(shareListingMapper.selectById(listingId), true);
    }

    @Transactional
    public ListingDetailVO remove(Long listingId, Long attachmentId, Long ownerId) {
        ShareListing listing = listingService.requireListing(listingId);
        listingService.assertOwner(listing, ownerId);
        listingService.assertEditable(listing);

        long count = shareListingAttachmentMapper.selectCount(new LambdaQueryWrapper<ShareListingAttachment>()
                .eq(ShareListingAttachment::getListingId, listingId));
        if (count <= 1) {
            throw new BusinessException(400, "至少保留一张图片");
        }

        ShareListingAttachment attachment = shareListingAttachmentMapper.selectById(attachmentId);
        if (attachment == null || !attachment.getListingId().equals(listingId)) {
            throw new BusinessException(404, "附件不存在");
        }

        boolean wasCover = attachment.getIsCover() != null && attachment.getIsCover() == 1;
        fileStorageService.deleteByUri(attachment.getStorageUri());
        shareListingAttachmentMapper.deleteById(attachmentId);

        if (wasCover) {
            ShareListingAttachment next = shareListingAttachmentMapper.selectOne(new LambdaQueryWrapper<ShareListingAttachment>()
                    .eq(ShareListingAttachment::getListingId, listingId)
                    .orderByAsc(ShareListingAttachment::getSortNo)
                    .last("LIMIT 1"));
            if (next != null) {
                next.setIsCover(1);
                shareListingAttachmentMapper.updateById(next);
                listing.setCoverAttachmentId(next.getId());
                shareListingMapper.updateById(listing);
            }
        }
        return listingService.buildDetailVO(shareListingMapper.selectById(listingId), true);
    }
}
