package com.simplechat.server.media.controller;

import com.example.auth.core.model.AuthPrincipal;
import com.simplechat.common.response.Result;
import com.simplechat.framework.idempotency.Idempotent;
import com.simplechat.server.media.entity.MediaFile;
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
import org.springframework.http.HttpStatus;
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

    private static final String ACCEPT_RANGES = "bytes";

    private final MediaService mediaService;

    @Operation(summary = "上传图片、语音或视频")
    @ApiResponse(responseCode = "200", description = "上传成功，返回文件 ID；同 key 重放返回首次结果")
    @Idempotent(scope = "media.upload")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<MediaVO> upload(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "文件内容摘要，sha-256=:<base64>:", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @Parameter(description = "文件类型：image、voice 或 video；不传按 MIME 推断")
            @RequestParam(value = "type", required = false) String type,
            @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(mediaService.upload(file, type, authUser.userId()));
    }

    @Operation(summary = "读取媒体文件，支持 Range 分段读取")
    @ApiResponse(responseCode = "200", description = "完整媒体文件流")
    @ApiResponse(responseCode = "206", description = "Range 分段媒体文件流")
    @GetMapping("/{id}")
    public ResponseEntity<Resource> download(
            @Parameter(description = "文件 ID", required = true)
            @PathVariable Long id,
            @Parameter(description = "Range 请求头，例如 bytes=0-1023", required = false)
            @RequestHeader(value = HttpHeaders.RANGE, required = false) String rangeHeader) {
        MediaFile mediaFile = mediaService.requireFile(id);
        long total = mediaFile.getSizeBytes();
        long[] range;
        try {
            range = parseRange(rangeHeader, total);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
                    .header(HttpHeaders.CONTENT_RANGE, "bytes */" + total)
                    .header(HttpHeaders.ACCEPT_RANGES, ACCEPT_RANGES)
                    .build();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.ACCEPT_RANGES, ACCEPT_RANGES);
        headers.setContentDisposition(ContentDisposition.inline()
                .filename(mediaFile.getOriginalName(), StandardCharsets.UTF_8)
                .build());
        headers.setContentType(MediaType.parseMediaType(mediaFile.getMimeType()));

        if (range == null) {
            MediaDownload download = mediaService.download(id, 0, total);
            headers.setContentLength(total);
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(new InputStreamResource(download.stream()));
        }

        long length = range[1] - range[0] + 1;
        MediaDownload download = mediaService.download(id, range[0], length);
        headers.set(HttpHeaders.CONTENT_RANGE, "bytes " + range[0] + "-" + range[1] + "/" + total);
        headers.setContentLength(length);
        return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT)
                .headers(headers)
                .body(new InputStreamResource(download.stream()));
    }

    /**
     * 解析单段 Range：返回 {start, end}；无 Range、格式不合法或不支持多段时返回 null 表示返回完整文件；
     * Range 合法但不可满足时抛出 IllegalArgumentException，由调用方返回 416。
     */
    private static long[] parseRange(String header, long total) {
        if (header == null || header.isBlank() || total <= 0) {
            return null;
        }
        String value = header.trim();
        if (!value.regionMatches(true, 0, "bytes=", 0, 6) || value.indexOf(',') >= 0) {
            return null;
        }
        String spec = value.substring(6).trim();
        int dash = spec.indexOf('-');
        if (dash < 0) {
            return null;
        }
        String startPart = spec.substring(0, dash).trim();
        String endPart = spec.substring(dash + 1).trim();
        try {
            if (startPart.isEmpty()) {
                if (endPart.isEmpty()) {
                    return null;
                }
                long suffix = Long.parseLong(endPart);
                if (suffix <= 0) {
                    throw new IllegalArgumentException("Range 后缀长度非法");
                }
                long start = Math.max(0, total - suffix);
                return new long[]{start, total - 1};
            }
            long start = Long.parseLong(startPart);
            if (start < 0 || start >= total) {
                throw new IllegalArgumentException("Range 起点越界");
            }
            long end = endPart.isEmpty() ? total - 1 : Long.parseLong(endPart);
            if (end < start) {
                throw new IllegalArgumentException("Range 终点非法");
            }
            return new long[]{start, Math.min(end, total - 1)};
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
