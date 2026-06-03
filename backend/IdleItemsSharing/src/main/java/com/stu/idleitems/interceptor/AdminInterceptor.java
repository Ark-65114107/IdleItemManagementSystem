package com.stu.idleitems.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stu.idleitems.common.AuthConstants;
import com.stu.idleitems.common.Result;
import com.stu.idleitems.dto.UserVO;
import com.stu.idleitems.util.SessionUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AdminInterceptor implements HandlerInterceptor {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        UserVO user = SessionUtil.getLoginUser(request);
        if (user == null || !AuthConstants.ROLE_ADMIN.equals(user.getRoleCode())) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(objectMapper.writeValueAsString(Result.fail(403, "需要管理员权限")));
            return false;
        }
        return true;
    }
}
