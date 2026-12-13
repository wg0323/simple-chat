package com.simplechat.server.chat.controller;

import com.simplechat.common.response.Result;
import com.simplechat.framework.idempotency.Idempotent;
import com.example.auth.core.model.AuthPrincipal;
import com.simplechat.server.chat.dto.MarkReadRequest;
import com.simplechat.server.chat.service.ConversationService;
import com.simplechat.server.chat.service.MessageService;
import com.simplechat.server.chat.vo.ConversationVO;
import com.simplechat.server.chat.vo.MessageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 会话接口。
 */
@Tag(name = "会话")
@RestController
@RequestMapping("/api/conversations")
@RequiredArgsConstructor
public class ConversationController {

    private final ConversationService conversationService;
    private final MessageService messageService;

    @Operation(summary = "会话列表")
    @ApiResponse(responseCode = "200", description = "按最后消息时间倒序的会话列表")
    @GetMapping
    public Result<List<ConversationVO>> list(@AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(conversationService.listConversations(authUser.userId()));
    }

    @Operation(summary = "获取或创建单聊会话")
    @ApiResponse(responseCode = "200", description = "单聊会话")
    @GetMapping("/single")
    public Result<ConversationVO> single(
            @Parameter(description = "对方用户 ID", required = true)
            @RequestParam Long peerUserId,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(conversationService.getSingleVO(authUser.userId(), peerUserId));
    }

    @Operation(summary = "历史消息或增量同步")
    @ApiResponse(responseCode = "200", description = "按 seq 升序返回；afterSeq 优先于 beforeSeq")
    @GetMapping("/{id}/messages")
    public Result<List<MessageVO>> messages(
            @Parameter(description = "会话 ID", required = true)
            @PathVariable Long id,
            @Parameter(description = "向前翻页：返回 seq 小于该值的消息")
            @RequestParam(required = false) Long beforeSeq,
            @Parameter(description = "增量同步：返回 seq 大于该值的消息")
            @RequestParam(required = false) Long afterSeq,
            @Parameter(description = "条数，历史最多 100，同步最多 200")
            @RequestParam(defaultValue = "50") int limit,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        if (afterSeq != null) {
            return Result.ok(messageService.sync(authUser.userId(), id, afterSeq, limit));
        }
        return Result.ok(messageService.history(authUser.userId(), id, beforeSeq, limit));
    }

    @Operation(summary = "上报已读位置")
    @ApiResponse(responseCode = "200", description = "已读位置已更新；同 key 重放返回首次结果")
    @Idempotent(scope = "conversation.read")
    @PostMapping("/{id}/read")
    public Result<Void> read(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要，sha-256=:<base64>:", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Parameter(description = "会话 ID", required = true)
            @PathVariable Long id,
            @RequestBody @Valid MarkReadRequest request,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        conversationService.markRead(authUser.userId(), id, request.getSeq());
        return Result.ok();
    }
}
