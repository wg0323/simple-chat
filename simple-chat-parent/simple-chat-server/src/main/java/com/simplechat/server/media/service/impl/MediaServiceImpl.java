package com.simplechat.server.media.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.framework.storage.FileStorageService;
import com.simplechat.server.media.entity.MediaFile;
import com.simplechat.server.media.mapper.MediaFileMapper;
import com.simplechat.server.media.service.MediaService;
import com.simplechat.server.media.vo.MediaDownload;
import com.simplechat.server.media.vo.MediaVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * 媒体上传与下载。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MediaServiceImpl extends ServiceImpl<MediaFileMapper, MediaFile> implements MediaService {

    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;
    private static final long MAX_AUDIO_BYTES = 5L * 1024 * 1024;
    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png");
    private static final Set<String> AUDIO_TYPES =
            Set.of("audio/mp4", "audio/x-m4a", "audio/m4a", "audio/aac", "audio/mpeg");
    private static final DateTimeFormatter DATE_PATH = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    private final FileStorageService fileStorageService;

    @Override
    public MediaVO upload(MultipartFile file, String type, Long uploaderId) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "文件不能为空");
        }
        String contentType = file.getContentType();
        if (!StringUtils.hasText(contentType)) {
            contentType = "application/octet-stream";
        }
        String mediaType = resolveMediaType(type, contentType);
        long maxBytes = "image".equals(mediaType) ? MAX_IMAGE_BYTES : MAX_AUDIO_BYTES;
        if (file.getSize() > maxBytes) {
            throw new BizException(ErrorCode.FILE_TOO_LARGE);
        }
        String objectKey = buildObjectKey(file.getOriginalFilename(), contentType);
        try (InputStream inputStream = file.getInputStream()) {
            fileStorageService.putObject(objectKey, inputStream, file.getSize(), contentType);
        } catch (IOException e) {
            log.error("读取上传文件失败", e);
            throw new BizException(ErrorCode.SYSTEM_ERROR, "文件上传失败");
        }

        MediaFile mediaFile = new MediaFile();
        mediaFile.setFileKey(objectKey);
        mediaFile.setOriginalName(defaultFileName(file.getOriginalFilename()));
        mediaFile.setMimeType(contentType);
        mediaFile.setSizeBytes(file.getSize());
        mediaFile.setDurationMs(0);
        mediaFile.setWidth(0);
        mediaFile.setHeight(0);
        mediaFile.setUploaderId(uploaderId);
        save(mediaFile);
        return toVO(mediaFile);
    }

    @Override
    public MediaDownload download(Long fileId) {
        MediaFile mediaFile = getById(fileId);
        if (mediaFile == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "文件不存在");
        }
        return new MediaDownload(fileStorageService.getObject(mediaFile.getFileKey()),
                mediaFile.getOriginalName(), mediaFile.getMimeType(), mediaFile.getSizeBytes());
    }

    @Override
    public boolean existsOwned(Long fileId, Long userId) {
        MediaFile mediaFile = getById(fileId);
        return mediaFile != null && Objects.equals(mediaFile.getUploaderId(), userId);
    }

    private String resolveMediaType(String type, String contentType) {
        if (StringUtils.hasText(type)) {
            if (!"image".equals(type) && !"voice".equals(type)) {
                throw new BizException(ErrorCode.PARAM_INVALID, "type 仅支持 image 或 voice");
            }
            boolean matched = "image".equals(type)
                    ? IMAGE_TYPES.contains(contentType)
                    : AUDIO_TYPES.contains(contentType);
            if (!matched) {
                throw new BizException(ErrorCode.FILE_TYPE_NOT_ALLOWED);
            }
            return type;
        }
        if (IMAGE_TYPES.contains(contentType)) {
            return "image";
        }
        if (AUDIO_TYPES.contains(contentType)) {
            return "voice";
        }
        throw new BizException(ErrorCode.FILE_TYPE_NOT_ALLOWED);
    }

    private String buildObjectKey(String originalName, String contentType) {
        String extension = StringUtils.getFilenameExtension(originalName);
        if (!StringUtils.hasText(extension)) {
            extension = switch (contentType) {
                case "image/jpeg" -> "jpg";
                case "image/png" -> "png";
                case "audio/mp4", "audio/x-m4a", "audio/m4a" -> "m4a";
                case "audio/aac" -> "aac";
                case "audio/mpeg" -> "mp3";
                default -> "bin";
            };
        }
        extension = extension.toLowerCase(Locale.ROOT);
        return LocalDate.now().format(DATE_PATH) + "/"
                + UUID.randomUUID().toString().replace("-", "") + "." + extension;
    }

    private String defaultFileName(String originalName) {
        return StringUtils.hasText(originalName) ? originalName : "file";
    }

    private MediaVO toVO(MediaFile mediaFile) {
        return MediaVO.builder()
                .id(mediaFile.getId())
                .fileName(mediaFile.getOriginalName())
                .mimeType(mediaFile.getMimeType())
                .sizeBytes(mediaFile.getSizeBytes().intValue())
                .url("/api/media/" + mediaFile.getId())
                .durationMs(mediaFile.getDurationMs())
                .width(mediaFile.getWidth())
                .height(mediaFile.getHeight())
                .build();
    }
}
