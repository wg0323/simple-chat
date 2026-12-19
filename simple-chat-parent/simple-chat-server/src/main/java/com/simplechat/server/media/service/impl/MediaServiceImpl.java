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
import org.jcodec.common.io.ByteBufferSeekableByteChannel;
import org.jcodec.containers.mp4.boxes.MovieBox;
import org.jcodec.containers.mp4.demuxer.MP4Demuxer;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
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
    private static final long MAX_VIDEO_BYTES = 50L * 1024 * 1024;
    private static final long MAX_VIDEO_DURATION_MS = 15_000L;
    private static final String TYPE_IMAGE = "image";
    private static final String TYPE_VOICE = "voice";
    private static final String TYPE_VIDEO = "video";
    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png");
    private static final Set<String> AUDIO_TYPES =
            Set.of("audio/mp4", "audio/x-m4a", "audio/m4a", "audio/aac", "audio/mpeg");
    private static final Set<String> VIDEO_TYPES = Set.of("video/mp4");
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
        long maxBytes = resolveMaxBytes(mediaType);
        if (file.getSize() > maxBytes) {
            throw new BizException(ErrorCode.FILE_TOO_LARGE);
        }

        int width = 0;
        int height = 0;
        int durationMs = 0;
        byte[] videoBytes = null;
        if (TYPE_IMAGE.equals(mediaType)) {
            int[] size = readImageSize(file);
            width = size[0];
            height = size[1];
        } else if (TYPE_VIDEO.equals(mediaType)) {
            videoBytes = readVideoBytes(file);
            durationMs = parseVideoDurationMs(videoBytes);
        }

        String objectKey = buildObjectKey(file.getOriginalFilename(), contentType);
        try (InputStream inputStream = videoBytes != null
                ? new ByteArrayInputStream(videoBytes)
                : file.getInputStream()) {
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
        mediaFile.setDurationMs(durationMs);
        mediaFile.setWidth(width);
        mediaFile.setHeight(height);
        mediaFile.setUploaderId(uploaderId);
        save(mediaFile);
        return toVO(mediaFile);
    }

    @Override
    public MediaFile requireFile(Long fileId) {
        MediaFile mediaFile = fileId == null ? null : getById(fileId);
        if (mediaFile == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "文件不存在");
        }
        return mediaFile;
    }

    @Override
    public MediaDownload download(Long fileId, long offset, long length) {
        MediaFile mediaFile = requireFile(fileId);
        long total = mediaFile.getSizeBytes();
        if (offset < 0 || length <= 0 || offset >= total || offset + length > total) {
            throw new BizException(ErrorCode.PARAM_INVALID, "下载范围非法");
        }
        return new MediaDownload(fileStorageService.getObject(mediaFile.getFileKey(), offset, length),
                mediaFile.getOriginalName(), mediaFile.getMimeType(), total);
    }

    @Override
    public MediaFile requireOwned(Long fileId, Long userId) {
        MediaFile mediaFile = fileId == null ? null : getById(fileId);
        if (mediaFile == null || !Objects.equals(mediaFile.getUploaderId(), userId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "媒体文件不存在或不属于当前用户");
        }
        return mediaFile;
    }

    @Override
    public boolean existsOwned(Long fileId, Long userId) {
        MediaFile mediaFile = fileId == null ? null : getById(fileId);
        return mediaFile != null && Objects.equals(mediaFile.getUploaderId(), userId);
    }

    private long resolveMaxBytes(String mediaType) {
        return switch (mediaType) {
            case TYPE_IMAGE -> MAX_IMAGE_BYTES;
            case TYPE_VOICE -> MAX_AUDIO_BYTES;
            default -> MAX_VIDEO_BYTES;
        };
    }

    private int[] readImageSize(MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            BufferedImage image = ImageIO.read(inputStream);
            if (image == null) {
                throw new BizException(ErrorCode.FILE_TYPE_NOT_ALLOWED, "图片内容无法解析");
            }
            return new int[]{image.getWidth(), image.getHeight()};
        } catch (IOException e) {
            log.warn("图片解析失败 fileName={}", file.getOriginalFilename(), e);
            throw new BizException(ErrorCode.FILE_TYPE_NOT_ALLOWED, "图片内容无法解析");
        }
    }

    private byte[] readVideoBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            log.error("读取视频文件失败 fileName={}", file.getOriginalFilename(), e);
            throw new BizException(ErrorCode.SYSTEM_ERROR, "视频读取失败");
        }
    }

    private int parseVideoDurationMs(byte[] bytes) {
        try (ByteBufferSeekableByteChannel channel =
                     ByteBufferSeekableByteChannel.readFromByteBuffer(ByteBuffer.wrap(bytes));
             MP4Demuxer demuxer = MP4Demuxer.createMP4Demuxer(channel)) {
            if (demuxer.getVideoTracks().isEmpty()) {
                throw new BizException(ErrorCode.FILE_TYPE_NOT_ALLOWED, "仅支持包含视频轨道的 MP4 文件");
            }
            MovieBox movie = demuxer.getMovie();
            int timescale = movie.getTimescale();
            long duration = movie.getDuration();
            if (timescale <= 0 || duration <= 0) {
                throw new BizException(ErrorCode.FILE_TYPE_NOT_ALLOWED, "视频时长无法解析");
            }
            long durationMs = Math.round(duration * 1000.0 / timescale);
            if (durationMs > MAX_VIDEO_DURATION_MS) {
                throw new BizException(ErrorCode.PARAM_INVALID, "视频时长不能超过 15 秒");
            }
            return (int) durationMs;
        } catch (BizException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            log.warn("MP4 解析失败 sizeBytes={}", bytes.length, e);
            throw new BizException(ErrorCode.FILE_TYPE_NOT_ALLOWED, "视频文件无法解析");
        }
    }

    private String resolveMediaType(String type, String contentType) {
        if (StringUtils.hasText(type)) {
            if (!TYPE_IMAGE.equals(type) && !TYPE_VOICE.equals(type) && !TYPE_VIDEO.equals(type)) {
                throw new BizException(ErrorCode.PARAM_INVALID, "type 仅支持 image、voice 或 video");
            }
            boolean matched = switch (type) {
                case TYPE_IMAGE -> IMAGE_TYPES.contains(contentType);
                case TYPE_VOICE -> AUDIO_TYPES.contains(contentType);
                default -> VIDEO_TYPES.contains(contentType);
            };
            if (!matched) {
                throw new BizException(ErrorCode.FILE_TYPE_NOT_ALLOWED);
            }
            return type;
        }
        if (IMAGE_TYPES.contains(contentType)) {
            return TYPE_IMAGE;
        }
        if (AUDIO_TYPES.contains(contentType)) {
            return TYPE_VOICE;
        }
        if (VIDEO_TYPES.contains(contentType)) {
            return TYPE_VIDEO;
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
                case "video/mp4" -> "mp4";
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
