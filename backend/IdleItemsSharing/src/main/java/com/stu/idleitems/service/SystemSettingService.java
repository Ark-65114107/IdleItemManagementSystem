package com.stu.idleitems.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.stu.idleitems.entity.ShareSystemSetting;
import com.stu.idleitems.mapper.ShareSystemSettingMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SystemSettingService {

    public static final String KEY_DEFAULT_AVATAR = "default_avatar_uri";
    public static final String KEY_SITE_PAGE_TITLE = "site_page_title";
    public static final String KEY_SITE_BRAND_TITLE = "site_brand_title";
    public static final String KEY_SITE_BRAND_LOGO = "site_brand_logo_uri";

    private final ShareSystemSettingMapper shareSystemSettingMapper;
    private final FileStorageService fileStorageService;

    public String getSettingValue(String key) {
        ShareSystemSetting row = shareSystemSettingMapper.selectOne(new LambdaQueryWrapper<ShareSystemSetting>()
                .eq(ShareSystemSetting::getSettingKey, key));
        if (row == null || row.getSettingValue() == null || row.getSettingValue().isBlank()) {
            return null;
        }
        return row.getSettingValue();
    }

    @Transactional
    public void saveSettingValue(String key, String value) {
        ShareSystemSetting row = shareSystemSettingMapper.selectOne(new LambdaQueryWrapper<ShareSystemSetting>()
                .eq(ShareSystemSetting::getSettingKey, key));
        if (row == null) {
            row = new ShareSystemSetting();
            row.setSettingKey(key);
            row.setSettingValue(value);
            shareSystemSettingMapper.insert(row);
        } else {
            row.setSettingValue(value);
            shareSystemSettingMapper.updateById(row);
        }
    }

    @Transactional
    public String saveSettingValueReplaceFile(String key, String uri) {
        ShareSystemSetting row = shareSystemSettingMapper.selectOne(new LambdaQueryWrapper<ShareSystemSetting>()
                .eq(ShareSystemSetting::getSettingKey, key));
        if (row == null) {
            row = new ShareSystemSetting();
            row.setSettingKey(key);
            row.setSettingValue(uri);
            shareSystemSettingMapper.insert(row);
        } else {
            String old = row.getSettingValue();
            row.setSettingValue(uri);
            shareSystemSettingMapper.updateById(row);
            if (old != null && !old.equals(uri)) {
                fileStorageService.deleteByUri(old);
            }
        }
        return uri;
    }

    @Transactional
    public void clearSetting(String key) {
        ShareSystemSetting row = shareSystemSettingMapper.selectOne(new LambdaQueryWrapper<ShareSystemSetting>()
                .eq(ShareSystemSetting::getSettingKey, key));
        if (row == null) {
            return;
        }
        String old = row.getSettingValue();
        shareSystemSettingMapper.deleteById(row.getId());
        if (old != null) {
            fileStorageService.deleteByUri(old);
        }
    }

    public String getDefaultAvatarUri() {
        return getSettingValue(KEY_DEFAULT_AVATAR);
    }

    @Transactional
    public String saveDefaultAvatarUri(String uri) {
        return saveSettingValueReplaceFile(KEY_DEFAULT_AVATAR, uri);
    }

    @Transactional
    public void clearDefaultAvatar() {
        String old = getDefaultAvatarUri();
        shareSystemSettingMapper.delete(new LambdaQueryWrapper<ShareSystemSetting>()
                .eq(ShareSystemSetting::getSettingKey, KEY_DEFAULT_AVATAR));
        if (old != null) {
            fileStorageService.deleteByUri(old);
        }
        fileStorageService.deleteDefaultAvatarFiles();
    }
}
