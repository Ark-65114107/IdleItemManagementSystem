package com.stu.idleitems.service;

import com.stu.idleitems.dto.AdminUserVO;
import com.stu.idleitems.dto.UserVO;
import com.stu.idleitems.entity.ShareAccount;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AvatarDisplayService {

    private final SystemSettingService systemSettingService;

    public String resolveDisplayUri(String personalAvatarUri) {
        if (personalAvatarUri != null && !personalAvatarUri.isBlank()) {
            return personalAvatarUri;
        }
        return systemSettingService.getDefaultAvatarUri();
    }

    public void fillUserVO(UserVO vo, ShareAccount account) {
        vo.setAvatarUri(account.getAvatarUri());
        vo.setDisplayAvatarUri(resolveDisplayUri(account.getAvatarUri()));
    }

    public void fillAdminUserVO(AdminUserVO vo, ShareAccount account) {
        vo.setAvatarUri(account.getAvatarUri());
        vo.setDisplayAvatarUri(resolveDisplayUri(account.getAvatarUri()));
    }
}
