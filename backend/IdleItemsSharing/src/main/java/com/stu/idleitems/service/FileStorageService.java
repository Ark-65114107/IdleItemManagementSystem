package com.stu.idleitems.service;

import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.config.FileStorageProperties;
import com.stu.idleitems.util.ImageCompressUtil;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileStorageService {

    /** 单张上传上限（与 application.yml max-file-size 一致） */
    public static final long MAX_BYTES = 20L * 1024 * 1024;
    public static final int MAX_BYTES_MB = 20;

    private static final int LISTING_MAX_EDGE = 1920;
    private static final int AVATAR_MAX_EDGE = 800;
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "gif", "webp");

    private final FileStorageProperties properties;

    private Path basePath;

    @PostConstruct
    void init() {
        basePath = Paths.get(properties.getBaseDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(basePath.resolve("avatars"));
            Files.createDirectories(basePath.resolve("system"));
            Files.createDirectories(basePath.resolve("listings"));
        } catch (IOException e) {
            throw new IllegalStateException("无法创建上传目录", e);
        }
    }

    public String saveUserAvatar(Long accountId, MultipartFile file) {
        String ext = resolveExtension(file);
        deleteByUri("/uploads/avatars/" + accountId + ".jpg");
        deleteByUri("/uploads/avatars/" + accountId + ".jpeg");
        deleteByUri("/uploads/avatars/" + accountId + ".png");
        deleteByUri("/uploads/avatars/" + accountId + ".gif");
        deleteByUri("/uploads/avatars/" + accountId + ".webp");
        String outExt = outputExtension(ext);
        Path target = basePath.resolve("avatars").resolve(accountId + "." + outExt);
        storeImage(file, target, ext, AVATAR_MAX_EDGE);
        return "/uploads/avatars/" + accountId + "." + outExt;
    }

    public String saveDefaultAvatar(MultipartFile file) {
        String ext = resolveExtension(file);
        deleteDefaultAvatarFiles();
        String outExt = outputExtension(ext);
        Path target = basePath.resolve("system").resolve("default-avatar." + outExt);
        storeImage(file, target, ext, AVATAR_MAX_EDGE);
        return "/uploads/system/default-avatar." + outExt;
    }

    public boolean isUserAvatarUri(String uri) {
        return uri != null && uri.startsWith("/uploads/avatars/");
    }

    public void deleteByUri(String uri) {
        if (uri == null || uri.isBlank() || !uri.startsWith("/uploads/")) {
            return;
        }
        String relative = uri.substring("/uploads/".length());
        if (relative.contains("..")) {
            return;
        }
        Path path = basePath.resolve(relative).normalize();
        if (!path.startsWith(basePath)) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }

    public void deleteDefaultAvatarFiles() {
        deleteSystemNamedFiles("default-avatar");
    }

    public String saveSiteLogo(MultipartFile file) {
        String ext = resolveExtension(file);
        deleteSiteLogoFiles();
        String outExt = outputExtension(ext);
        Path target = basePath.resolve("system").resolve("site-logo." + outExt);
        storeImage(file, target, ext, AVATAR_MAX_EDGE);
        return "/uploads/system/site-logo." + outExt;
    }

    public void deleteSiteLogoFiles() {
        deleteSystemNamedFiles("site-logo");
    }

    private void deleteSystemNamedFiles(String baseName) {
        Path dir = basePath.resolve("system");
        for (String ext : ALLOWED_EXT) {
            try {
                Files.deleteIfExists(dir.resolve(baseName + "." + ext));
            } catch (IOException ignored) {
            }
        }
    }

    public String saveListingAttachment(Long listingId, MultipartFile file) {
        String ext = resolveExtension(file);
        Path dir = basePath.resolve("listings").resolve(String.valueOf(listingId));
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new BusinessException(500, "无法创建上传目录");
        }
        String outExt = outputExtension(ext);
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + outExt;
        Path target = dir.resolve(filename);
        storeImage(file, target, ext, LISTING_MAX_EDGE);
        return "/uploads/listings/" + listingId + "/" + filename;
    }

    public Path getBasePath() {
        return basePath;
    }

    private void storeImage(MultipartFile file, Path target, String ext, int maxEdge) {
        try {
            if (shouldStoreRaw(ext)) {
                copyRaw(file, target);
                return;
            }
            try (InputStream in = file.getInputStream()) {
                ImageCompressUtil.compressAndSave(in, target, ext, maxEdge);
            }
        } catch (IOException e) {
            log.warn("image compress failed, try raw copy: target={}, ext={}, msg={}", target, ext, e.getMessage());
            try {
                Files.deleteIfExists(target);
                copyRaw(file, target);
            } catch (IOException fallbackEx) {
                log.error("save image failed: target={}, ext={}", target, ext, fallbackEx);
                throw new BusinessException(500, toSaveErrorMessage(fallbackEx));
            }
        }
    }

    /** GIF/WebP 等格式 JDK 常无法解码重编码，直接原样保存 */
    private static boolean shouldStoreRaw(String ext) {
        return "gif".equals(ext) || "webp".equals(ext);
    }

    private static String outputExtension(String ext) {
        if ("gif".equals(ext)) {
            return "gif";
        }
        if ("webp".equals(ext)) {
            return "webp";
        }
        if ("png".equals(ext)) {
            return "png";
        }
        return "jpg";
    }

    private void copyRaw(MultipartFile file, Path target) throws IOException {
        Files.createDirectories(target.getParent());
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String toSaveErrorMessage(IOException e) {
        String msg = e.getMessage();
        if (msg != null && (msg.contains("无法解析") || msg.contains("Unsupported"))) {
            return "图片无法解析，请改用 JPG 或 PNG 后重试";
        }
        return "文件保存失败，请检查图片格式或磁盘写入权限";
    }

    private String resolveExtension(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择图片文件");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException(400, "图片不能超过 " + MAX_BYTES_MB + "MB");
        }
        String original = file.getOriginalFilename();
        String ext = null;
        if (StringUtils.hasText(original) && original.contains(".")) {
            ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase();
        }
        if (ext == null || !ALLOWED_EXT.contains(ext)) {
            String contentType = file.getContentType();
            if ("image/jpeg".equals(contentType)) {
                ext = "jpg";
            } else if ("image/png".equals(contentType)) {
                ext = "png";
            } else if ("image/gif".equals(contentType)) {
                ext = "gif";
            } else if ("image/webp".equals(contentType)) {
                ext = "webp";
            }
        }
        if (ext == null || !ALLOWED_EXT.contains(ext)) {
            throw new BusinessException(400, "仅支持 jpg、png、gif、webp");
        }
        if ("jpeg".equals(ext)) {
            ext = "jpg";
        }
        return ext;
    }
}
