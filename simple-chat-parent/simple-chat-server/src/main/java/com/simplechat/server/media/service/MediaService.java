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

    MediaDownload download(Long fileId);

    boolean existsOwned(Long fileId, Long userId);
}
