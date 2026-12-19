package com.simplechat.server.moment.controller;

import com.example.auth.core.model.AuthPrincipal;
import com.simplechat.common.response.Result;
import com.simplechat.framework.idempotency.Idempotent;
import com.simplechat.server.moment.dto.CreateCommentRequest;
import com.simplechat.server.moment.dto.CreateMomentRequest;
import com.simplechat.server.moment.service.MomentService;
import com.simplechat.server.moment.vo.MomentCommentVO;
import com.simplechat.server.moment.vo.MomentLikeVO;
import com.simplechat.server.moment.vo.MomentPageVO;
import com.simplechat.server.moment.vo.MomentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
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
 * 朋友圈接口。
 */
@Tag(name = "朋友圈")
@RestController
@RequestMapping("/api/moments")
@RequiredArgsConstructor
public class MomentController {

    private final MomentService momentService;

    @Operation(summary = "发布朋友圈动态")
    @ApiResponse(responseCode = "200", description = "发布成功；同 key 重放返回首次结果")
    @Idempotent(scope = "moment.create")
    @PostMapping
    public Result<MomentVO> create(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要，sha-256=:<base64>:", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @RequestBody @Valid CreateMomentRequest request,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(momentService.create(authUser.userId(), request));
    }

    @Operation(summary = "好友朋友圈动态流（好友 + 自己）")
    @ApiResponse(responseCode = "200", description = "按动态 ID 倒序分页")
    @GetMapping
    public Result<MomentPageVO> feed(
            @Parameter(description = "游标：只返回 ID 小于该值的动态")
            @RequestParam(required = false) Long beforeId,
            @Parameter(description = "每页数量，默认 10，最大 50")
            @RequestParam(required = false) Integer limit,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(momentService.feed(authUser.userId(), beforeId, limit));
    }

    @Operation(summary = "我的朋友圈动态")
    @ApiResponse(responseCode = "200", description = "按动态 ID 倒序分页")
    @GetMapping("/mine")
    public Result<MomentPageVO> mine(
            @Parameter(description = "游标：只返回 ID 小于该值的动态")
            @RequestParam(required = false) Long beforeId,
            @Parameter(description = "每页数量，默认 10，最大 50")
            @RequestParam(required = false) Integer limit,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(momentService.mine(authUser.userId(), beforeId, limit));
    }

    @Operation(summary = "删除自己的动态")
    @ApiResponse(responseCode = "200", description = "删除成功（逻辑删除）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @Parameter(description = "动态 ID", required = true)
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        momentService.delete(authUser.userId(), id);
        return Result.ok();
    }

    @Operation(summary = "点赞动态")
    @ApiResponse(responseCode = "200", description = "点赞成功；重复点赞不重复计数")
    @Idempotent(scope = "moment.like")
    @PostMapping("/{id}/like")
    public Result<MomentLikeVO> like(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "动态 ID", required = true)
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(momentService.like(authUser.userId(), id));
    }

    @Operation(summary = "取消点赞")
    @ApiResponse(responseCode = "200", description = "已取消点赞")
    @DeleteMapping("/{id}/like")
    public Result<MomentLikeVO> unlike(
            @Parameter(description = "动态 ID", required = true)
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(momentService.unlike(authUser.userId(), id));
    }

    @Operation(summary = "动态评论列表（平铺，时间正序）")
    @ApiResponse(responseCode = "200", description = "未删除评论列表")
    @GetMapping("/{id}/comments")
    public Result<List<MomentCommentVO>> listComments(
            @Parameter(description = "动态 ID", required = true)
            @PathVariable Long id,
            @Parameter(description = "最多返回条数，默认 100，最大 100")
            @RequestParam(required = false) Integer limit,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(momentService.listComments(authUser.userId(), id, limit));
    }

    @Operation(summary = "发表评论")
    @ApiResponse(responseCode = "200", description = "评论成功；同 key 重放返回首次结果")
    @Idempotent(scope = "moment.comment.create")
    @PostMapping("/{id}/comments")
    public Result<MomentCommentVO> addComment(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要，sha-256=:<base64>:", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Parameter(description = "动态 ID", required = true)
            @PathVariable Long id,
            @RequestBody @Valid CreateCommentRequest request,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(momentService.addComment(authUser.userId(), id, request));
    }

    @Operation(summary = "删除自己的评论")
    @ApiResponse(responseCode = "200", description = "删除成功（逻辑删除）")
    @DeleteMapping("/comments/{commentId}")
    public Result<Void> deleteComment(
            @Parameter(description = "评论 ID", required = true)
            @PathVariable Long commentId,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        momentService.deleteComment(authUser.userId(), commentId);
        return Result.ok();
    }
}
