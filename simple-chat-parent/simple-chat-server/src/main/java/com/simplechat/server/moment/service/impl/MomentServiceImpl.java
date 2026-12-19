package com.simplechat.server.moment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.server.friend.service.FriendService;
import com.simplechat.server.media.entity.MediaFile;
import com.simplechat.server.media.service.MediaService;
import com.simplechat.server.moment.dto.CreateCommentRequest;
import com.simplechat.server.moment.dto.CreateMomentRequest;
import com.simplechat.server.moment.dto.MomentMediaRequest;
import com.simplechat.server.moment.entity.Moment;
import com.simplechat.server.moment.entity.MomentComment;
import com.simplechat.server.moment.entity.MomentLike;
import com.simplechat.server.moment.entity.MomentMedia;
import com.simplechat.server.moment.mapper.MomentCommentMapper;
import com.simplechat.server.moment.mapper.MomentLikeMapper;
import com.simplechat.server.moment.mapper.MomentMapper;
import com.simplechat.server.moment.mapper.MomentMediaMapper;
import com.simplechat.server.moment.service.MomentService;
import com.simplechat.server.moment.vo.MomentCommentVO;
import com.simplechat.server.moment.vo.MomentLikeVO;
import com.simplechat.server.moment.vo.MomentMediaVO;
import com.simplechat.server.moment.vo.MomentPageVO;
import com.simplechat.server.moment.vo.MomentVO;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 朋友圈服务实现。
 */
@Service
@RequiredArgsConstructor
public class MomentServiceImpl implements MomentService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int COMMENT_PAGE_SIZE = 100;
    private static final int COMMENT_PREVIEW_LIMIT = 3;
    private static final int IN_BATCH_SIZE = 500;
    private static final int MAX_TEXT_CODE_POINTS = 1500;
    private static final int MAX_COMMENT_CODE_POINTS = 500;
    private static final int MAX_IMAGE_COUNT = 9;
    private static final int MEDIA_TYPE_NONE = 0;
    private static final int MEDIA_TYPE_IMAGE = 1;
    private static final int MEDIA_TYPE_VIDEO = 2;
    private static final String REQUEST_TYPE_IMAGE = "image";
    private static final String REQUEST_TYPE_VIDEO = "video";
    private static final Set<String> IMAGE_MIMES = Set.of("image/jpeg", "image/png");
    private static final String VIDEO_MIME = "video/mp4";
    private static final long MAX_VIDEO_BYTES = 50L * 1024 * 1024;
    private static final long MAX_VIDEO_DURATION_MS = 15_000L;
    private static final long MIN_VIDEO_DURATION_MS = 1L;
    private static final int NOT_DELETED = 0;
    private static final int DELETED = 1;

    private final MomentMapper momentMapper;
    private final MomentMediaMapper momentMediaMapper;
    private final MomentLikeMapper momentLikeMapper;
    private final MomentCommentMapper momentCommentMapper;
    private final MediaService mediaService;
    private final UserService userService;
    private final FriendService friendService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MomentVO create(Long userId, CreateMomentRequest request) {
        if (request == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求不能为空");
        }
        String content = normalizeContent(request.getContent());
        List<MomentMediaRequest> mediaRequests = request.getMedia() == null ? List.of() : request.getMedia();
        if (content.isEmpty() && mediaRequests.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "文字和媒体不能同时为空");
        }
        List<MomentMedia> mediaEntities = buildMedia(userId, mediaRequests);
        int mediaType = mediaEntities.isEmpty() ? MEDIA_TYPE_NONE : mediaEntities.get(0).getMediaType();
        LocalDateTime now = LocalDateTime.now();

        Moment moment = new Moment();
        moment.setUserId(userId);
        moment.setContent(content);
        moment.setMediaType(mediaType);
        moment.setMediaCount(mediaEntities.size());
        moment.setLikeCount(0);
        moment.setCommentCount(0);
        moment.setIsDeleted(NOT_DELETED);
        moment.setCreateTime(now);
        moment.setUpdateTime(now);
        momentMapper.insert(moment);

        for (MomentMedia media : mediaEntities) {
            media.setMomentId(moment.getId());
            media.setCreateTime(now);
            media.setUpdateTime(now);
            momentMediaMapper.insert(media);
        }
        User author = userService.getById(userId);
        return buildMomentVO(userId, moment, author, mediaEntities, List.of(), false);
    }

    @Override
    public MomentPageVO feed(Long userId, Long beforeId, Integer limit) {
        Set<Long> authorIds = new LinkedHashSet<>();
        authorIds.add(userId);
        authorIds.addAll(friendService.listFriendIds(userId));
        return loadPage(userId, new ArrayList<>(authorIds), beforeId, limit);
    }

    @Override
    public MomentPageVO mine(Long userId, Long beforeId, Integer limit) {
        return loadPage(userId, List.of(userId), beforeId, limit);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long momentId) {
        Moment moment = requireActiveMoment(momentId);
        if (!Objects.equals(moment.getUserId(), userId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "只能删除自己的动态");
        }
        int updated = momentMapper.softDelete(momentId, userId, LocalDateTime.now());
        if (updated == 0) {
            throw new BizException(ErrorCode.NOT_FOUND, "动态不存在");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MomentLikeVO like(Long userId, Long momentId) {
        Moment moment = requireActiveMoment(momentId);
        checkCanView(userId, moment);
        int inserted = momentLikeMapper.insertIgnore(IdWorker.getId(), momentId, userId, LocalDateTime.now());
        if (inserted > 0) {
            momentMapper.incrementLikeCount(momentId, LocalDateTime.now());
        }
        return buildLikeVO(momentId, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MomentLikeVO unlike(Long userId, Long momentId) {
        Moment moment = requireActiveMoment(momentId);
        checkCanView(userId, moment);
        int deleted = momentLikeMapper.deleteByMomentAndUser(momentId, userId);
        if (deleted > 0) {
            momentMapper.decrementLikeCount(momentId, LocalDateTime.now());
        }
        return buildLikeVO(momentId, false);
    }

    @Override
    public List<MomentCommentVO> listComments(Long userId, Long momentId, Integer limit) {
        Moment moment = requireActiveMoment(momentId);
        checkCanView(userId, moment);
        int pageSize = normalizeLimit(limit, COMMENT_PAGE_SIZE, COMMENT_PAGE_SIZE);
        List<MomentComment> comments = momentCommentMapper.selectList(new LambdaQueryWrapper<MomentComment>()
                .eq(MomentComment::getMomentId, momentId)
                .eq(MomentComment::getIsDeleted, NOT_DELETED)
                .orderByAsc(MomentComment::getId)
                .last("LIMIT " + pageSize));
        Set<Long> userIds = comments.stream().map(MomentComment::getUserId).collect(Collectors.toSet());
        return toCommentVOs(comments, loadUsers(userIds), userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MomentCommentVO addComment(Long userId, Long momentId, CreateCommentRequest request) {
        Moment moment = requireActiveMoment(momentId);
        checkCanView(userId, moment);
        String content = normalizeCommentContent(request == null ? null : request.getContent());
        LocalDateTime now = LocalDateTime.now();

        MomentComment comment = new MomentComment();
        comment.setMomentId(momentId);
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setIsDeleted(NOT_DELETED);
        comment.setCreateTime(now);
        comment.setUpdateTime(now);
        momentCommentMapper.insert(comment);
        momentMapper.incrementCommentCount(momentId, now);

        return toCommentVO(comment, userService.getById(userId), userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Long userId, Long commentId) {
        MomentComment comment = commentId == null ? null : momentCommentMapper.selectById(commentId);
        if (comment == null || Objects.equals(comment.getIsDeleted(), DELETED)) {
            throw new BizException(ErrorCode.NOT_FOUND, "评论不存在");
        }
        requireActiveMoment(comment.getMomentId());
        if (!Objects.equals(comment.getUserId(), userId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "只能删除自己的评论");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = momentCommentMapper.softDelete(commentId, userId, now);
        if (updated == 0) {
            throw new BizException(ErrorCode.NOT_FOUND, "评论不存在");
        }
        momentMapper.decrementCommentCount(comment.getMomentId(), now);
    }

    private MomentPageVO loadPage(Long currentUserId, List<Long> authorIds, Long beforeId, Integer limit) {
        int pageSize = normalizeLimit(limit, DEFAULT_PAGE_SIZE, MAX_PAGE_SIZE);
        List<Moment> candidates = new ArrayList<>();
        for (int from = 0; from < authorIds.size(); from += IN_BATCH_SIZE) {
            int to = Math.min(from + IN_BATCH_SIZE, authorIds.size());
            List<Long> batch = authorIds.subList(from, to);
            candidates.addAll(momentMapper.selectList(new LambdaQueryWrapper<Moment>()
                    .in(Moment::getUserId, batch)
                    .eq(Moment::getIsDeleted, NOT_DELETED)
                    .lt(beforeId != null, Moment::getId, beforeId)
                    .orderByDesc(Moment::getId)
                    .last("LIMIT " + (pageSize + 1))));
        }
        if (candidates.isEmpty()) {
            return MomentPageVO.builder().items(List.of()).hasMore(false).nextCursor(null).build();
        }
        candidates.sort(Comparator.comparing(Moment::getId).reversed());
        boolean hasMore = candidates.size() > pageSize;
        List<Moment> page = hasMore ? candidates.subList(0, pageSize) : candidates;
        List<MomentVO> items = assemble(currentUserId, page);
        Long nextCursor = hasMore ? page.get(page.size() - 1).getId() : null;
        return MomentPageVO.builder().items(items).hasMore(hasMore).nextCursor(nextCursor).build();
    }

    private List<MomentVO> assemble(Long currentUserId, List<Moment> moments) {
        List<Long> momentIds = moments.stream().map(Moment::getId).toList();
        Map<Long, List<MomentMedia>> mediaByMoment = momentMediaMapper.selectList(
                        new LambdaQueryWrapper<MomentMedia>()
                                .in(MomentMedia::getMomentId, momentIds)
                                .orderByAsc(MomentMedia::getMomentId)
                                .orderByAsc(MomentMedia::getSortOrder))
                .stream()
                .collect(Collectors.groupingBy(MomentMedia::getMomentId, LinkedHashMap::new, Collectors.toList()));
        Map<Long, List<MomentComment>> commentsByMoment = momentCommentMapper
                .selectLatestPerMoment(momentIds, COMMENT_PREVIEW_LIMIT)
                .stream()
                .collect(Collectors.groupingBy(MomentComment::getMomentId, LinkedHashMap::new, Collectors.toList()));
        Set<Long> likedMomentIds = momentLikeMapper.selectList(new LambdaQueryWrapper<MomentLike>()
                        .eq(MomentLike::getUserId, currentUserId)
                        .in(MomentLike::getMomentId, momentIds))
                .stream()
                .map(MomentLike::getMomentId)
                .collect(Collectors.toSet());

        Set<Long> userIds = new HashSet<>();
        moments.forEach(moment -> userIds.add(moment.getUserId()));
        commentsByMoment.values().forEach(list -> list.forEach(comment -> userIds.add(comment.getUserId())));
        Map<Long, User> users = loadUsers(userIds);

        List<MomentVO> items = new ArrayList<>(moments.size());
        for (Moment moment : moments) {
            List<MomentComment> comments = commentsByMoment.getOrDefault(moment.getId(), List.of());
            items.add(buildMomentVO(currentUserId, moment, users.get(moment.getUserId()),
                    mediaByMoment.getOrDefault(moment.getId(), List.of()),
                    toCommentVOs(comments, users, currentUserId),
                    likedMomentIds.contains(moment.getId())));
        }
        return items;
    }

    private MomentVO buildMomentVO(Long currentUserId, Moment moment, User author,
                                   List<MomentMedia> mediaList, List<MomentCommentVO> comments, boolean liked) {
        return MomentVO.builder()
                .id(moment.getId())
                .userId(moment.getUserId())
                .authorNickname(author == null ? "" : author.getNickname())
                .authorAvatarFileId(author == null ? null : author.getAvatarFileId())
                .content(moment.getContent())
                .mediaType(moment.getMediaType())
                .mediaCount(moment.getMediaCount())
                .media(toMediaVOs(mediaList))
                .likeCount(moment.getLikeCount())
                .commentCount(moment.getCommentCount())
                .liked(liked)
                .mine(Objects.equals(moment.getUserId(), currentUserId))
                .comments(comments)
                .createTime(moment.getCreateTime())
                .build();
    }

    private List<MomentMediaVO> toMediaVOs(List<MomentMedia> mediaList) {
        List<MomentMediaVO> result = new ArrayList<>(mediaList.size());
        for (MomentMedia media : mediaList) {
            result.add(MomentMediaVO.builder()
                    .mediaId(media.getMediaId())
                    .type(media.getMediaType())
                    .posterFileId(media.getPosterFileId())
                    .width(media.getWidth())
                    .height(media.getHeight())
                    .durationMs(media.getDurationMs())
                    .build());
        }
        return result;
    }

    private List<MomentCommentVO> toCommentVOs(List<MomentComment> comments, Map<Long, User> users,
                                               Long currentUserId) {
        List<MomentCommentVO> result = new ArrayList<>(comments.size());
        for (MomentComment comment : comments) {
            result.add(toCommentVO(comment, users.get(comment.getUserId()), currentUserId));
        }
        return result;
    }

    private MomentCommentVO toCommentVO(MomentComment comment, User author, Long currentUserId) {
        return MomentCommentVO.builder()
                .id(comment.getId())
                .momentId(comment.getMomentId())
                .userId(comment.getUserId())
                .authorNickname(author == null ? "" : author.getNickname())
                .authorAvatarFileId(author == null ? null : author.getAvatarFileId())
                .content(comment.getContent())
                .mine(Objects.equals(comment.getUserId(), currentUserId))
                .createTime(comment.getCreateTime())
                .build();
    }

    private Map<Long, User> loadUsers(Set<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
    }

    private List<MomentMedia> buildMedia(Long userId, List<MomentMediaRequest> requests) {
        if (requests.isEmpty()) {
            return List.of();
        }
        boolean hasImage = false;
        boolean hasVideo = false;
        for (MomentMediaRequest request : requests) {
            if (request == null) {
                throw new BizException(ErrorCode.PARAM_INVALID, "媒体项不能为空");
            }
            if (REQUEST_TYPE_IMAGE.equals(request.getType())) {
                hasImage = true;
            } else if (REQUEST_TYPE_VIDEO.equals(request.getType())) {
                hasVideo = true;
            } else {
                throw new BizException(ErrorCode.PARAM_INVALID, "媒体类型仅支持 image 或 video");
            }
        }
        if (hasImage && hasVideo) {
            throw new BizException(ErrorCode.PARAM_INVALID, "图片和视频不能混排");
        }
        List<MomentMedia> result = new ArrayList<>(requests.size());
        if (hasVideo) {
            if (requests.size() != 1) {
                throw new BizException(ErrorCode.PARAM_INVALID, "视频动态仅支持 1 个视频");
            }
            result.add(buildVideoMedia(userId, requests.get(0)));
            return result;
        }
        if (requests.size() > MAX_IMAGE_COUNT) {
            throw new BizException(ErrorCode.PARAM_INVALID, "图片最多 9 张");
        }
        for (int i = 0; i < requests.size(); i++) {
            result.add(buildImageMedia(userId, requests.get(i), i));
        }
        return result;
    }

    private MomentMedia buildImageMedia(Long userId, MomentMediaRequest request, int sortOrder) {
        MediaFile file = mediaService.requireOwned(request.getFileId(), userId);
        if (!IMAGE_MIMES.contains(file.getMimeType())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "图片仅支持 JPEG 或 PNG");
        }
        MomentMedia media = new MomentMedia();
        media.setMediaId(file.getId());
        media.setMediaType(MEDIA_TYPE_IMAGE);
        media.setPosterFileId(null);
        media.setSortOrder(sortOrder);
        media.setWidth(defaultInt(file.getWidth()));
        media.setHeight(defaultInt(file.getHeight()));
        media.setDurationMs(0);
        return media;
    }

    private MomentMedia buildVideoMedia(Long userId, MomentMediaRequest request) {
        if (request.getPosterFileId() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "视频动态必须提供封面图片");
        }
        MediaFile video = mediaService.requireOwned(request.getFileId(), userId);
        if (!VIDEO_MIME.equals(video.getMimeType())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "视频仅支持 MP4");
        }
        long sizeBytes = video.getSizeBytes() == null ? 0L : video.getSizeBytes();
        if (sizeBytes > MAX_VIDEO_BYTES) {
            throw new BizException(ErrorCode.PARAM_INVALID, "视频不能超过 50MB");
        }
        long durationMs = video.getDurationMs() == null ? 0L : video.getDurationMs();
        if (durationMs < MIN_VIDEO_DURATION_MS) {
            throw new BizException(ErrorCode.PARAM_INVALID, "视频时长无效");
        }
        if (durationMs > MAX_VIDEO_DURATION_MS) {
            throw new BizException(ErrorCode.PARAM_INVALID, "视频时长不能超过 15 秒");
        }
        MediaFile poster = mediaService.requireOwned(request.getPosterFileId(), userId);
        if (!IMAGE_MIMES.contains(poster.getMimeType())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "视频封面必须为 JPEG 或 PNG 图片");
        }
        MomentMedia media = new MomentMedia();
        media.setMediaId(video.getId());
        media.setMediaType(MEDIA_TYPE_VIDEO);
        media.setPosterFileId(poster.getId());
        media.setSortOrder(0);
        media.setWidth(defaultInt(poster.getWidth()));
        media.setHeight(defaultInt(poster.getHeight()));
        media.setDurationMs((int) durationMs);
        return media;
    }

    private Moment requireActiveMoment(Long momentId) {
        Moment moment = momentId == null ? null : momentMapper.selectById(momentId);
        if (moment == null || Objects.equals(moment.getIsDeleted(), DELETED)) {
            throw new BizException(ErrorCode.NOT_FOUND, "动态不存在");
        }
        return moment;
    }

    private void checkCanView(Long userId, Moment moment) {
        if (Objects.equals(userId, moment.getUserId())) {
            return;
        }
        if (!friendService.areFriends(userId, moment.getUserId())) {
            throw new BizException(ErrorCode.FORBIDDEN, "仅好友可见");
        }
    }

    private MomentLikeVO buildLikeVO(Long momentId, boolean liked) {
        Moment latest = momentMapper.selectById(momentId);
        int likeCount = latest == null ? 0 : defaultInt(latest.getLikeCount());
        return MomentLikeVO.builder().momentId(momentId).likeCount(likeCount).liked(liked).build();
    }

    private String normalizeContent(String content) {
        if (content == null) {
            return "";
        }
        if (codePointCount(content) > MAX_TEXT_CODE_POINTS) {
            throw new BizException(ErrorCode.PARAM_INVALID, "文字不能超过 1500 个字");
        }
        if (!StringUtils.hasText(content)) {
            return "";
        }
        return content;
    }

    private String normalizeCommentContent(String content) {
        if (!StringUtils.hasText(content)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "评论内容不能为空");
        }
        String trimmed = content.trim();
        if (codePointCount(trimmed) > MAX_COMMENT_CODE_POINTS) {
            throw new BizException(ErrorCode.PARAM_INVALID, "评论不能超过 500 个字");
        }
        return trimmed;
    }

    private int codePointCount(String text) {
        return text.codePointCount(0, text.length());
    }

    private int normalizeLimit(Integer limit, int defaultValue, int max) {
        if (limit == null) {
            return defaultValue;
        }
        if (limit <= 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "limit 必须大于 0");
        }
        return Math.min(limit, max);
    }

    private int defaultInt(Integer value) {
        return value == null ? 0 : value;
    }
}
