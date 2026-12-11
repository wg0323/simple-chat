package com.simplechat.server.media.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.simplechat.server.media.entity.MediaFile;
import org.apache.ibatis.annotations.Mapper;

/**
 * 媒体文件 Mapper。
 */
@Mapper
public interface MediaFileMapper extends BaseMapper<MediaFile> {
}
