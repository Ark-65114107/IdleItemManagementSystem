package com.stu.idleitems.controller;

import com.stu.idleitems.common.AuthConstants;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.Result;
import com.stu.idleitems.dto.ChatMessageCreateRequest;
import com.stu.idleitems.dto.ChatMessageVO;
import com.stu.idleitems.dto.ChatMessagesPageVO;
import com.stu.idleitems.dto.ChatReadResultVO;
import com.stu.idleitems.dto.ChatUnreadSummaryVO;
import com.stu.idleitems.dto.ConversationCreateRequest;
import com.stu.idleitems.dto.ConversationVO;
import com.stu.idleitems.dto.PageResult;
import com.stu.idleitems.dto.UserVO;
import com.stu.idleitems.service.ChatService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/conversations")
    public Result<ConversationVO> createOrGet(@Valid @RequestBody ConversationCreateRequest request,
                                              HttpSession session) {
        UserVO user = requireUser(session);
        return Result.ok(chatService.createOrGetConversation(user.getId(), request.getListingId()));
    }

    @GetMapping("/conversations")
    public Result<PageResult<ConversationVO>> listConversations(
            @RequestParam(required = false) Long listingId,
            @RequestParam(required = false) Long peerAccountId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpSession session) {
        UserVO user = requireUser(session);
        return Result.ok(chatService.listConversations(user.getId(), listingId, peerAccountId, page, size));
    }

    @GetMapping("/conversations/{id}/messages")
    public Result<ChatMessagesPageVO> listMessages(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime before,
            @RequestParam(defaultValue = "20") int limit,
            HttpSession session) {
        UserVO user = requireUser(session);
        return Result.ok(chatService.listMessages(user.getId(), id, before, limit));
    }

    @PostMapping("/conversations/{id}/messages")
    public Result<ChatMessageVO> sendMessage(@PathVariable Long id,
                                             @Valid @RequestBody ChatMessageCreateRequest request,
                                             HttpSession session) {
        UserVO user = requireUser(session);
        return Result.ok(chatService.sendMessage(user.getId(), id, request));
    }

    @PutMapping("/conversations/{id}/read")
    public Result<ChatReadResultVO> markRead(@PathVariable Long id, HttpSession session) {
        UserVO user = requireUser(session);
        return Result.ok(chatService.markRead(user.getId(), id));
    }

    @GetMapping("/unread-summary")
    public Result<ChatUnreadSummaryVO> unreadSummary(HttpSession session) {
        UserVO user = requireUser(session);
        return Result.ok(chatService.getUnreadSummary(user.getId()));
    }

    private UserVO requireUser(HttpSession session) {
        UserVO user = (UserVO) session.getAttribute(AuthConstants.SESSION_USER);
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        return user;
    }
}
