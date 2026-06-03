package com.stu.idleitems.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.dto.ProfileSummaryVO;
import com.stu.idleitems.dto.ProfileUpdateRequest;
import com.stu.idleitems.dto.UserVO;
import com.stu.idleitems.entity.ShareAccount;
import com.stu.idleitems.entity.ShareListing;
import com.stu.idleitems.entity.ShareParticipation;
import com.stu.idleitems.mapper.ShareAccountMapper;
import com.stu.idleitems.mapper.ShareListingMapper;
import com.stu.idleitems.mapper.ShareParticipationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final ShareAccountMapper shareAccountMapper;
    private final ShareListingMapper shareListingMapper;
    private final ShareParticipationMapper shareParticipationMapper;
    private final FileStorageService fileStorageService;
    private final SystemSettingService systemSettingService;
    private final AuthService authService;

    @Transactional
    public UserVO uploadAvatar(Long accountId, MultipartFile file) {
        ShareAccount account = requireActiveAccount(accountId);
        String oldUri = account.getAvatarUri();
        String newUri = fileStorageService.saveUserAvatar(accountId, file);
        account.setAvatarUri(newUri);
        shareAccountMapper.updateById(account);
        if (oldUri != null && !oldUri.equals(newUri)) {
            fileStorageService.deleteByUri(oldUri);
        }
        return authService.toUserVO(shareAccountMapper.selectById(accountId));
    }

    @Transactional
    public UserVO updateProfile(Long accountId, ProfileUpdateRequest request) {
        ShareAccount account = requireActiveAccount(accountId);
        account.setDisplayName(request.getDisplayName().trim());
        account.setPhone(StringUtils.hasText(request.getPhone()) ? request.getPhone().trim() : null);
        account.setEmail(StringUtils.hasText(request.getEmail()) ? request.getEmail().trim() : null);
        shareAccountMapper.updateById(account);
        return authService.toUserVO(shareAccountMapper.selectById(accountId));
    }

    public ProfileSummaryVO getSummary(Long accountId) {
        requireActiveAccount(accountId);
        ProfileSummaryVO vo = new ProfileSummaryVO();
        Long listingCount = shareListingMapper.selectCount(new LambdaQueryWrapper<ShareListing>()
                .eq(ShareListing::getOwnerAccountId, accountId)
                .eq(ShareListing::getIsDeleted, 0));
        Long applicationCount = shareParticipationMapper.selectCount(new LambdaQueryWrapper<ShareParticipation>()
                .eq(ShareParticipation::getApplicantAccountId, accountId));
        vo.setListingCount(listingCount != null ? listingCount : 0L);
        vo.setApplicationCount(applicationCount != null ? applicationCount : 0L);
        return vo;
    }

    @Transactional
    public UserVO deleteAvatar(Long accountId) {
        ShareAccount account = requireActiveAccount(accountId);
        String oldUri = account.getAvatarUri();
        String defaultUri = systemSettingService.getDefaultAvatarUri();
        if (defaultUri != null && !defaultUri.isBlank()) {
            account.setAvatarUri(defaultUri);
        } else {
            account.setAvatarUri(null);
        }
        shareAccountMapper.updateById(account);
        if (oldUri != null && fileStorageService.isUserAvatarUri(oldUri)) {
            fileStorageService.deleteByUri(oldUri);
        }
        return authService.toUserVO(shareAccountMapper.selectById(accountId));
    }

    private ShareAccount requireActiveAccount(Long accountId) {
        ShareAccount account = shareAccountMapper.selectById(accountId);
        if (account == null || account.getIsDeleted() != null && account.getIsDeleted() == 1) {
            throw new BusinessException(404, "用户不存在");
        }
        return account;
    }
}
