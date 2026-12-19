package com.simplechat.server.call.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.simplechat.server.call.entity.Call;
import org.apache.ibatis.annotations.Mapper;

/**
 * 通话记录 Mapper。
 */
@Mapper
public interface CallMapper extends BaseMapper<Call> {
}
