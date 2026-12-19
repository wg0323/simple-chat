package com.simplechat.server.media.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.simplechat.server.media.entity.MediaFile;
import com.simplechat.server.media.vo.MediaDownload;
import com.simplechat.server.media.vo.MediaVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 媒体服务。
 */
public interface MediaService extends IService<MediaFile> {

    MediaVO upload(MultipartFile file, String type, Long uploaderId);

    MediaFile requireFile(Long fileId);

    MediaDownload download(Long fileId, long offset, long length);

    MediaFile requireOwned(Long fileId, Long userId);

    boolean existsOwned(Long fileId, Long userId);
}
