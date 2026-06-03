package com.stu.idleitems.service;

import com.stu.idleitems.dto.SiteBrandingUpdateRequest;
import com.stu.idleitems.dto.SiteBrandingVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class SiteBrandingService {

    public static final String DEFAULT_PAGE_TITLE = "闲置物品分享平台";
    public static final String DEFAULT_BRAND_TITLE = "闲置物品分享平台";

    private final SystemSettingService systemSettingService;
    private final FileStorageService fileStorageService;

    public SiteBrandingVO get() {
        SiteBrandingVO vo = new SiteBrandingVO();
        vo.setPageTitle(resolvePageTitle());
        vo.setBrandTitle(resolveBrandTitle());
        vo.setBrandLogoUri(systemSettingService.getSettingValue(SystemSettingService.KEY_SITE_BRAND_LOGO));
        return vo;
    }

    @Transactional
    public SiteBrandingVO update(SiteBrandingUpdateRequest request) {
        systemSettingService.saveSettingValue(
                SystemSettingService.KEY_SITE_PAGE_TITLE, request.getPageTitle().trim());
        systemSettingService.saveSettingValue(
                SystemSettingService.KEY_SITE_BRAND_TITLE, request.getBrandTitle().trim());
        return get();
    }

    @Transactional
    public SiteBrandingVO uploadLogo(MultipartFile file) {
        String uri = fileStorageService.saveSiteLogo(file);
        systemSettingService.saveSettingValueReplaceFile(SystemSettingService.KEY_SITE_BRAND_LOGO, uri);
        return get();
    }

    @Transactional
    public SiteBrandingVO clearLogo() {
        systemSettingService.clearSetting(SystemSettingService.KEY_SITE_BRAND_LOGO);
        fileStorageService.deleteSiteLogoFiles();
        return get();
    }

    private String resolvePageTitle() {
        String value = systemSettingService.getSettingValue(SystemSettingService.KEY_SITE_PAGE_TITLE);
        return value != null ? value : DEFAULT_PAGE_TITLE;
    }

    private String resolveBrandTitle() {
        String value = systemSettingService.getSettingValue(SystemSettingService.KEY_SITE_BRAND_TITLE);
        return value != null ? value : DEFAULT_BRAND_TITLE;
    }
}
