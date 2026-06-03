package com.stu.idleitems.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.stu.idleitems.common.AuthConstants;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.dto.AdminPasswordResetRequest;
import com.stu.idleitems.dto.AdminUserCreateRequest;
import com.stu.idleitems.dto.AdminUserUpdateRequest;
import com.stu.idleitems.dto.AdminUserVO;
import com.stu.idleitems.entity.ShareAccount;
import com.stu.idleitems.mapper.ShareAccountMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AccountAdminService {

    private static final Set<String> ALLOWED_STATES = Set.of(
            AuthConstants.STATE_ACTIVE,
            AuthConstants.STATE_FROZEN,
            AuthConstants.STATE_CLOSED
    );

    private final ShareAccountMapper shareAccountMapper;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;
    private final SystemSettingService systemSettingService;
    private final AvatarDisplayService avatarDisplayService;

    public List<AdminUserVO> listAll(boolean includeDeleted) {
        LambdaQueryWrapper<ShareAccount> wrapper = new LambdaQueryWrapper<ShareAccount>()
                .orderByDesc(ShareAccount::getCreatedAt);
        if (!includeDeleted) {
            wrapper.eq(ShareAccount::getIsDeleted, 0);
        }
        return shareAccountMapper.selectList(wrapper).stream().map(this::toAdminVO).toList();
    }

    public AdminUserVO getById(Long id) {
        ShareAccount account = shareAccountMapper.selectById(id);
        if (account == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return toAdminVO(account);
    }

    @Transactional
    public AdminUserVO uploadAvatar(Long id, MultipartFile file) {
        ShareAccount account = shareAccountMapper.selectById(id);
        if (account == null) {
            throw new BusinessException(404, "用户不存在");
        }
        String oldUri = account.getAvatarUri();
        String newUri = fileStorageService.saveUserAvatar(id, file);
        account.setAvatarUri(newUri);
        shareAccountMapper.updateById(account);
        if (oldUri != null && !oldUri.equals(newUri)) {
            fileStorageService.deleteByUri(oldUri);
        }
        return toAdminVO(shareAccountMapper.selectById(id));
    }

    @Transactional
    public AdminUserVO deleteAvatar(Long id) {
        ShareAccount account = shareAccountMapper.selectById(id);
        if (account == null) {
            throw new BusinessException(404, "用户不存在");
        }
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
        return toAdminVO(shareAccountMapper.selectById(id));
    }

    @Transactional
    public AdminUserVO create(AdminUserCreateRequest request) {
        assertLoginNameAvailable(request.getLoginName());
        ShareAccount account = new ShareAccount();
        account.setLoginName(request.getLoginName().trim());
        account.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        account.setDisplayName(request.getDisplayName().trim());
        account.setPhone(emptyToNull(request.getPhone()));
        account.setEmail(emptyToNull(request.getEmail()));
        account.setRoleCode(request.getRoleCode());
        account.setAccountState(resolveState(request.getAccountState(), AuthConstants.STATE_ACTIVE));
        account.setIsDeleted(0);
        shareAccountMapper.insert(account);
        return toAdminVO(account);
    }

    @Transactional
    public AdminUserVO update(Long id, AdminUserUpdateRequest request, Long operatorId) {
        ShareAccount account = requireActiveOrFrozen(id);
        assertNotSelfOperator(id, operatorId, "不能修改当前登录账号的该信息");
        if (AuthConstants.ROLE_ADMIN.equals(account.getRoleCode())
                && AuthConstants.ROLE_MEMBER.equals(request.getRoleCode())) {
            assertHasOtherAdmin(id);
        }
        if (id.equals(operatorId) && !AuthConstants.STATE_ACTIVE.equals(request.getAccountState())) {
            throw new BusinessException(400, "不能冻结或关闭当前登录账号");
        }
        account.setDisplayName(request.getDisplayName().trim());
        account.setPhone(emptyToNull(request.getPhone()));
        account.setEmail(emptyToNull(request.getEmail()));
        account.setRoleCode(request.getRoleCode());
        account.setAccountState(resolveState(request.getAccountState(), account.getAccountState()));
        shareAccountMapper.updateById(account);
        return toAdminVO(account);
    }

    @Transactional
    public AdminUserVO updateAccountState(Long id, String accountState, Long operatorId) {
        if (!ALLOWED_STATES.contains(accountState)) {
            throw new BusinessException(400, "无效的账号状态");
        }
        ShareAccount account = requireActiveOrFrozen(id);
        assertNotSelfOperator(id, operatorId, "不能冻结或关闭当前登录账号");
        account.setAccountState(accountState);
        shareAccountMapper.updateById(account);
        return toAdminVO(account);
    }

    @Transactional
    public AdminUserVO resetPassword(Long id, AdminPasswordResetRequest request, Long operatorId) {
        ShareAccount account = requireActiveOrFrozen(id);
        assertNotSelfOperator(id, operatorId, "请通过个人设置修改自己的密码");
        account.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        shareAccountMapper.updateById(account);
        return toAdminVO(account);
    }

    @Transactional
    public void deleteLogical(Long id, Long operatorId) {
        assertNotSelfOperator(id, operatorId, "不能删除当前登录账号");
        ShareAccount account = requireActiveOrFrozen(id);
        if (AuthConstants.ROLE_ADMIN.equals(account.getRoleCode())) {
            assertHasOtherAdmin(id);
        }
        account.setIsDeleted(1);
        account.setDeletedAt(LocalDateTime.now());
        account.setAccountState(AuthConstants.STATE_CLOSED);
        shareAccountMapper.updateById(account);
    }

    private void assertLoginNameAvailable(String loginName) {
        Long count = shareAccountMapper.selectCount(new LambdaQueryWrapper<ShareAccount>()
                .eq(ShareAccount::getLoginName, loginName.trim()));
        if (count != null && count > 0) {
            throw new BusinessException(400, "登录名已存在");
        }
    }

    private void assertHasOtherAdmin(Long excludeId) {
        Long count = shareAccountMapper.selectCount(new LambdaQueryWrapper<ShareAccount>()
                .eq(ShareAccount::getRoleCode, AuthConstants.ROLE_ADMIN)
                .eq(ShareAccount::getIsDeleted, 0)
                .ne(ShareAccount::getId, excludeId));
        if (count == null || count == 0) {
            throw new BusinessException(400, "系统至少保留一名管理员");
        }
    }

    private void assertNotSelfOperator(Long targetId, Long operatorId, String message) {
        if (targetId.equals(operatorId)) {
            throw new BusinessException(400, message);
        }
    }

    private ShareAccount requireActiveOrFrozen(Long id) {
        ShareAccount account = shareAccountMapper.selectById(id);
        if (account == null || account.getIsDeleted() != null && account.getIsDeleted() == 1) {
            throw new BusinessException(404, "用户不存在或已删除");
        }
        return account;
    }

    private String resolveState(String requested, String fallback) {
        if (requested == null || requested.isBlank()) {
            return fallback;
        }
        if (!ALLOWED_STATES.contains(requested)) {
            throw new BusinessException(400, "无效的账号状态");
        }
        return requested;
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private AdminUserVO toAdminVO(ShareAccount account) {
        AdminUserVO vo = new AdminUserVO();
        vo.setId(account.getId());
        vo.setLoginName(account.getLoginName());
        vo.setDisplayName(account.getDisplayName());
        vo.setPhone(account.getPhone());
        vo.setEmail(account.getEmail());
        vo.setRoleCode(account.getRoleCode());
        vo.setAccountState(account.getAccountState());
        vo.setDeleted(account.getIsDeleted() != null && account.getIsDeleted() == 1);
        vo.setCreatedAt(account.getCreatedAt());
        avatarDisplayService.fillAdminUserVO(vo, account);
        return vo;
    }

    public void test(){
        ShareAccount account = new ShareAccount();
    }
}
