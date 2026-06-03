package com.stu.idleitems.service;

import com.stu.idleitems.dto.AvatarUriVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class DefaultAvatarService {

    private final FileStorageService fileStorageService;
    private final SystemSettingService systemSettingService;

    public AvatarUriVO get() {
        String uri = systemSettingService.getDefaultAvatarUri();
        return new AvatarUriVO(uri);
    }

    @Transactional
    public AvatarUriVO upload(MultipartFile file) {
        String uri = fileStorageService.saveDefaultAvatar(file);
        systemSettingService.saveDefaultAvatarUri(uri);
        return new AvatarUriVO(uri);
    }

    @Transactional
    public void clear() {
        systemSettingService.clearDefaultAvatar();
    }
}
