package com.stu.idleitems.util;

import com.stu.idleitems.common.AuthConstants;
import com.stu.idleitems.dto.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

public final class SessionUtil {

    private SessionUtil() {
    }

    public static UserVO getLoginUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        return (UserVO) session.getAttribute(AuthConstants.SESSION_USER);
    }
}
