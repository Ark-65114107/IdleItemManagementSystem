package com.stu.idleitems.controller;

import com.stu.idleitems.common.AuthConstants;
import com.stu.idleitems.common.Result;
import com.stu.idleitems.dto.LoginRequest;
import com.stu.idleitems.dto.RegisterRequest;
import com.stu.idleitems.dto.UserVO;
import com.stu.idleitems.service.AuthService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public Result<UserVO> register(@Valid @RequestBody RegisterRequest request, HttpSession session) {
        UserVO user = authService.register(request);
        session.setAttribute(AuthConstants.SESSION_USER, user);
        return Result.ok(user);
    }

    @PostMapping("/login")
    public Result<UserVO> login(@Valid @RequestBody LoginRequest request, HttpSession session) {
        UserVO user = authService.login(request);
        session.setAttribute(AuthConstants.SESSION_USER, user);
        return Result.ok(user);
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpSession session) {
        session.invalidate();
        return Result.ok();
    }

    @GetMapping("/me")
    public Result<UserVO> me(HttpSession session) {
        UserVO user = (UserVO) session.getAttribute(AuthConstants.SESSION_USER);
        if (user == null) {
            return Result.fail(401, "未登录");
        }
        UserVO fresh = authService.getById(user.getId());
        session.setAttribute(AuthConstants.SESSION_USER, fresh);
        return Result.ok(fresh);
    }
}
