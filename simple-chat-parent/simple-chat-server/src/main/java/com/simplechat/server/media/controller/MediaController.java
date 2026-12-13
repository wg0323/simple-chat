package com.simplechat.server.media.controller;

import com.simplechat.common.response.Result;
import com.simplechat.framework.idempotency.Idempotent;
import com.example.auth.core.model.AuthPrincipal;
import com.simplechat.server.media.service.MediaService;
import com.simplechat.server.media.vo.MediaDownload;
import com.simplechat.server.media.vo.MediaVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

/**
 * 媒体上传与下载。
 */
@Tag(name = "媒体")
@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
public class MediaController {

    private final MediaService mediaService;

    @Operation(summary = "上传图片或语音")
    @ApiResponse(responseCode = "200", description = "上传成功，返回文件 ID；同 key 重放返回首次结果")
    @Idempotent(scope = "media.upload")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<MediaVO> upload(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "文件内容摘要，sha-256=:<base64>:", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Parameter(description = "文件类型：image 或 voice；不传按 MIME 推断")
            @RequestParam(value = "type", required = false) String type,
            @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(mediaService.upload(file, type, authUser.userId()));
    }

    @Operation(summary = "读取媒体文件")
    @ApiResponse(responseCode = "200", description = "媒体文件流")
    @GetMapping("/{id}")
    public ResponseEntity<Resource> download(
            @Parameter(description = "文件 ID", required = true)
            @PathVariable Long id) {
        MediaDownload download = mediaService.download(id);
        ContentDisposition disposition = ContentDisposition.inline()
                .filename(download.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(download.mimeType()))
                .contentLength(download.sizeBytes())
                .body(new InputStreamResource(download.stream()));
    }
}
