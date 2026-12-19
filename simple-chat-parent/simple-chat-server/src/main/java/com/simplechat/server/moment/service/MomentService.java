package com.simplechat.server.moment.service;

import com.simplechat.server.moment.dto.CreateCommentRequest;
import com.simplechat.server.moment.dto.CreateMomentRequest;
import com.simplechat.server.moment.vo.MomentCommentVO;
import com.simplechat.server.moment.vo.MomentLikeVO;
import com.simplechat.server.moment.vo.MomentPageVO;
import com.simplechat.server.moment.vo.MomentVO;

import java.util.List;

/**
 * 朋友圈服务。
 */
public interface MomentService {

    MomentVO create(Long userId, CreateMomentRequest request);

    MomentPageVO feed(Long userId, Long beforeId, Integer limit);

    MomentPageVO mine(Long userId, Long beforeId, Integer limit);

    void delete(Long userId, Long momentId);

    MomentLikeVO like(Long userId, Long momentId);

    MomentLikeVO unlike(Long userId, Long momentId);

    List<MomentCommentVO> listComments(Long userId, Long momentId, Integer limit);

    MomentCommentVO addComment(Long userId, Long momentId, CreateCommentRequest request);

    void deleteComment(Long userId, Long commentId);
}
