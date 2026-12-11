package com.simplechat.server.group.service;

import com.simplechat.server.group.dto.CreateGroupRequest;
import com.simplechat.server.group.vo.GroupVO;

/**
 * 群服务。
 */
public interface GroupService {

    GroupVO create(Long ownerId, CreateGroupRequest request);

    GroupVO detail(Long userId, Long groupId);
}
