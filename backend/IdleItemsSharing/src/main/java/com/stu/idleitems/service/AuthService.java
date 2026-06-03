package com.stu.idleitems.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.stu.idleitems.common.AuthConstants;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.EventTrackConstants;
import com.stu.idleitems.dto.LoginRequest;
import com.stu.idleitems.dto.RegisterRequest;
import com.stu.idleitems.dto.UserVO;
import com.stu.idleitems.entity.ShareAccount;
import com.stu.idleitems.mapper.ShareAccountMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final ShareAccountMapper shareAccountMapper;
    private final PasswordEncoder passwordEncoder;
    private final AvatarDisplayService avatarDisplayService;
    private final EventTrackService eventTrackService;

    @Transactional
    public UserVO register(RegisterRequest request) {
        assertLoginNameAvailable(request.getLoginName());
        ShareAccount account = new ShareAccount();
        account.setLoginName(request.getLoginName());
        account.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        account.setDisplayName(request.getDisplayName());
        account.setPhone(request.getPhone());
        account.setEmail(request.getEmail());
        account.setRoleCode(AuthConstants.ROLE_MEMBER);
        account.setAccountState(AuthConstants.STATE_ACTIVE);
        account.setIsDeleted(0);
        shareAccountMapper.insert(account);
        return toUserVO(account);
    }

    @Transactional
    public UserVO login(LoginRequest request) {
        ShareAccount account = shareAccountMapper.selectOne(new LambdaQueryWrapper<ShareAccount>()
                .eq(ShareAccount::getLoginName, request.getLoginName()));
        if (account == null) {
            throw new BusinessException(400, "账号或密码错误");
        }
        if (account.getIsDeleted() != null && account.getIsDeleted() == 1) {
            throw new BusinessException(400, "账号不存在或已删除");
        }
        if (AuthConstants.STATE_FROZEN.equals(account.getAccountState())) {
            throw new BusinessException(403, "账号已冻结");
        }
        if (!passwordEncoder.matches(request.getPassword(), account.getPasswordHash())) {
            throw new BusinessException(400, "账号或密码错误");
        }
        account.setLastLoginAt(LocalDateTime.now());
        shareAccountMapper.updateById(account);
        eventTrackService.track(account.getId(), EventTrackConstants.LOGIN, null, null);
        return toUserVO(account);
    }

    public UserVO getById(Long id) {
        ShareAccount account = shareAccountMapper.selectById(id);
        if (account == null || account.getIsDeleted() != null && account.getIsDeleted() == 1) {
            throw new BusinessException(404, "用户不存在");
        }
        return toUserVO(account);
    }

        private void assertLoginNameAvailable(String loginName) {
        Long count = shareAccountMapper.selectCount(new LambdaQueryWrapper<ShareAccount>()
                .eq(ShareAccount::getLoginName, loginName.trim()));
        if (count != null && count > 0) {
            throw new BusinessException(400, "登录名已存在");
        }
    }

    public UserVO toUserVO(ShareAccount account) {
        UserVO vo = new UserVO();
        vo.setId(account.getId());
        vo.setLoginName(account.getLoginName());
        vo.setDisplayName(account.getDisplayName());
        vo.setPhone(account.getPhone());
        vo.setEmail(account.getEmail());
        vo.setRoleCode(account.getRoleCode());
        vo.setAccountState(account.getAccountState());
        avatarDisplayService.fillUserVO(vo, account);
        return vo;
    }
}
