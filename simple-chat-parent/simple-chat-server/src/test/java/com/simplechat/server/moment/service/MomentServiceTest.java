package com.simplechat.server.moment.service;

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
import com.simplechat.server.moment.entity.MomentMedia;
import com.simplechat.server.moment.mapper.MomentCommentMapper;
import com.simplechat.server.moment.mapper.MomentLikeMapper;
import com.simplechat.server.moment.mapper.MomentMapper;
import com.simplechat.server.moment.mapper.MomentMediaMapper;
import com.simplechat.server.moment.service.impl.MomentServiceImpl;
import com.simplechat.server.moment.vo.MomentCommentVO;
import com.simplechat.server.moment.vo.MomentLikeVO;
import com.simplechat.server.moment.vo.MomentPageVO;
import com.simplechat.server.moment.vo.MomentVO;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 朋友圈服务单元测试。
 */
@ExtendWith(MockitoExtension.class)
class MomentServiceTest {

    private static final Long ALICE_ID = 1L;
    private static final Long BOBBY_ID = 2L;
    private static final Long MOMENT_ID = 100L;

    @Mock
    private MomentMapper momentMapper;

    @Mock
    private MomentMediaMapper momentMediaMapper;

    @Mock
    private MomentLikeMapper momentLikeMapper;

    @Mock
    private MomentCommentMapper momentCommentMapper;

    @Mock
    private MediaService mediaService;

    @Mock
    private UserService userService;

    @Mock
    private FriendService friendService;

    private MomentServiceImpl momentService;

    @BeforeEach
    void setUp() {
        momentService = new MomentServiceImpl(momentMapper, momentMediaMapper, momentLikeMapper,
                momentCommentMapper, mediaService, userService, friendService);
    }

    @Test
    void should_rejectCreate_when_contentAndMediaBothEmpty() {
        CreateMomentRequest request = new CreateMomentRequest();
        request.setContent("   ");

        BizException exception = assertThrows(BizException.class,
                () -> momentService.create(ALICE_ID, request));

        assertEquals(ErrorCode.PARAM_INVALID, exception.getErrorCode());
    }

    @Test
    void should_rejectCreate_when_textExceeds1500CodePoints() {
        CreateMomentRequest request = new CreateMomentRequest();
        request.setContent("字".repeat(1501));

        BizException exception = assertThrows(BizException.class,
                () -> momentService.create(ALICE_ID, request));

        assertEquals(ErrorCode.PARAM_INVALID, exception.getErrorCode());
    }

    @Test
    void should_countEmojiAsOneCodePoint_when_textHas1500Emoji() {
        CreateMomentRequest request = new CreateMomentRequest();
        String content = "😀".repeat(1500);
        request.setContent(content);
        when(momentMapper.insert(any(Moment.class))).thenAnswer(invocation -> {
            Moment moment = invocation.getArgument(0);
            moment.setId(MOMENT_ID);
            return 1;
        });
        when(userService.getById(ALICE_ID)).thenReturn(user(ALICE_ID, "Alice"));

        MomentVO result = momentService.create(ALICE_ID, request);

        assertEquals(content, result.getContent());
        assertTrue(result.getMine());
        assertEquals(0, result.getMediaCount());
    }

    @Test
    void should_rejectCreate_when_imageAndVideoMixed() {
        CreateMomentRequest request = new CreateMomentRequest();
        request.setContent("混排");
        request.setMedia(List.of(mediaRequest(1L, "image", null), mediaRequest(2L, "video", 3L)));

        BizException exception = assertThrows(BizException.class,
                () -> momentService.create(ALICE_ID, request));

        assertEquals(ErrorCode.PARAM_INVALID, exception.getErrorCode());
    }

    @Test
    void should_rejectCreate_when_moreThanNineImages() {
        CreateMomentRequest request = new CreateMomentRequest();
        request.setContent("十张图");
        List<MomentMediaRequest> media = new ArrayList<>();
        for (long i = 1; i <= 10; i++) {
            media.add(mediaRequest(i, "image", null));
        }
        request.setMedia(media);

        BizException exception = assertThrows(BizException.class,
                () -> momentService.create(ALICE_ID, request));

        assertEquals(ErrorCode.PARAM_INVALID, exception.getErrorCode());
    }

    @Test
    void should_rejectCreate_when_videoPosterMissing() {
        CreateMomentRequest request = new CreateMomentRequest();
        request.setContent("视频");
        request.setMedia(List.of(mediaRequest(1L, "video", null)));

        BizException exception = assertThrows(BizException.class,
                () -> momentService.create(ALICE_ID, request));

        assertEquals(ErrorCode.PARAM_INVALID, exception.getErrorCode());
    }

    @Test
    void should_rejectCreate_when_videoDurationExceeds15Seconds() {
        CreateMomentRequest request = new CreateMomentRequest();
        request.setContent("长视频");
        request.setMedia(List.of(mediaRequest(1L, "video", 2L)));
        when(mediaService.requireOwned(1L, ALICE_ID))
                .thenReturn(mediaFile(1L, "video/mp4", 1024L, 16_000, 0, 0));

        BizException exception = assertThrows(BizException.class,
                () -> momentService.create(ALICE_ID, request));

        assertEquals(ErrorCode.PARAM_INVALID, exception.getErrorCode());
    }

    @Test
    void should_rejectCreate_when_mediaNotOwned() {
        CreateMomentRequest request = new CreateMomentRequest();
        request.setContent("盗图");
        request.setMedia(List.of(mediaRequest(1L, "image", null)));
        when(mediaService.requireOwned(1L, ALICE_ID))
                .thenThrow(new BizException(ErrorCode.FORBIDDEN, "媒体文件不存在或不属于当前用户"));

        BizException exception = assertThrows(BizException.class,
                () -> momentService.create(ALICE_ID, request));

        assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
    }

    @Test
    void should_insertMomentAndNineImages_when_createSuccess() {
        CreateMomentRequest request = new CreateMomentRequest();
        request.setContent("九宫格");
        List<MomentMediaRequest> media = new ArrayList<>();
        for (long i = 1; i <= 9; i++) {
            media.add(mediaRequest(i, "image", null));
            when(mediaService.requireOwned(i, ALICE_ID))
                    .thenReturn(mediaFile(i, "image/jpeg", 1024L, 0, 1080, 1440));
        }
        request.setMedia(media);
        when(momentMapper.insert(any(Moment.class))).thenAnswer(invocation -> {
            Moment moment = invocation.getArgument(0);
            moment.setId(MOMENT_ID);
            return 1;
        });
        when(userService.getById(ALICE_ID)).thenReturn(user(ALICE_ID, "Alice"));

        MomentVO result = momentService.create(ALICE_ID, request);

        assertEquals(1, result.getMediaType());
        assertEquals(9, result.getMediaCount());
        assertEquals(9, result.getMedia().size());
        assertEquals(1080, result.getMedia().get(0).getWidth());
        verify(momentMediaMapper, times(9)).insert(any(MomentMedia.class));
    }

    @Test
    void should_notIncrementLikeCount_when_duplicateLike() {
        Moment moment = activeMoment(ALICE_ID, 5, 0);
        when(momentMapper.selectById(MOMENT_ID)).thenReturn(moment);
        when(friendService.areFriends(BOBBY_ID, ALICE_ID)).thenReturn(true);
        when(momentLikeMapper.insertIgnore(anyLong(), any(), any(), any(LocalDateTime.class))).thenReturn(0);

        MomentLikeVO result = momentService.like(BOBBY_ID, MOMENT_ID);

        assertEquals(5, result.getLikeCount());
        assertTrue(result.getLiked());
        verify(momentMapper, never()).incrementLikeCount(any(), any());
    }

    @Test
    void should_incrementLikeCount_when_firstLike() {
        Moment moment = activeMoment(ALICE_ID, 5, 0);
        when(momentMapper.selectById(MOMENT_ID)).thenReturn(moment);
        when(friendService.areFriends(BOBBY_ID, ALICE_ID)).thenReturn(true);
        when(momentLikeMapper.insertIgnore(anyLong(), any(), any(), any(LocalDateTime.class))).thenReturn(1);

        MomentLikeVO result = momentService.like(BOBBY_ID, MOMENT_ID);

        assertEquals(5, result.getLikeCount());
        assertTrue(result.getLiked());
        verify(momentMapper).incrementLikeCount(any(), any(LocalDateTime.class));
    }

    @Test
    void should_rejectLike_when_notFriend() {
        Moment moment = activeMoment(ALICE_ID, 5, 0);
        when(momentMapper.selectById(MOMENT_ID)).thenReturn(moment);
        when(friendService.areFriends(BOBBY_ID, ALICE_ID)).thenReturn(false);

        BizException exception = assertThrows(BizException.class,
                () -> momentService.like(BOBBY_ID, MOMENT_ID));

        assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
        verify(momentLikeMapper, never()).insertIgnore(any(), any(), any(), any());
    }

    @Test
    void should_rejectLike_when_momentDeleted() {
        Moment moment = activeMoment(ALICE_ID, 5, 0);
        moment.setIsDeleted(1);
        when(momentMapper.selectById(MOMENT_ID)).thenReturn(moment);

        BizException exception = assertThrows(BizException.class,
                () -> momentService.like(BOBBY_ID, MOMENT_ID));

        assertEquals(ErrorCode.NOT_FOUND, exception.getErrorCode());
    }

    @Test
    void should_decrementLikeCount_when_unlikeExistingLike() {
        Moment moment = activeMoment(ALICE_ID, 5, 0);
        when(momentMapper.selectById(MOMENT_ID)).thenReturn(moment);
        when(friendService.areFriends(BOBBY_ID, ALICE_ID)).thenReturn(true);
        when(momentLikeMapper.deleteByMomentAndUser(MOMENT_ID, BOBBY_ID)).thenReturn(1);

        MomentLikeVO result = momentService.unlike(BOBBY_ID, MOMENT_ID);

        assertFalse(result.getLiked());
        verify(momentMapper).decrementLikeCount(any(), any(LocalDateTime.class));
    }

    @Test
    void should_notDecrementLikeCount_when_unlikeWithoutLike() {
        Moment moment = activeMoment(ALICE_ID, 5, 0);
        when(momentMapper.selectById(MOMENT_ID)).thenReturn(moment);
        when(friendService.areFriends(BOBBY_ID, ALICE_ID)).thenReturn(true);
        when(momentLikeMapper.deleteByMomentAndUser(MOMENT_ID, BOBBY_ID)).thenReturn(0);

        MomentLikeVO result = momentService.unlike(BOBBY_ID, MOMENT_ID);

        assertFalse(result.getLiked());
        verify(momentMapper, never()).decrementLikeCount(any(), any());
    }

    @Test
    void should_rejectDelete_when_notAuthor() {
        when(momentMapper.selectById(MOMENT_ID)).thenReturn(activeMoment(ALICE_ID, 0, 0));

        BizException exception = assertThrows(BizException.class,
                () -> momentService.delete(BOBBY_ID, MOMENT_ID));

        assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
        verify(momentMapper, never()).softDelete(any(), any(), any());
    }

    @Test
    void should_softDeleteMoment_when_authorDeletes() {
        when(momentMapper.selectById(MOMENT_ID)).thenReturn(activeMoment(ALICE_ID, 0, 0));
        when(momentMapper.softDelete(any(), any(), any())).thenReturn(1);

        momentService.delete(ALICE_ID, MOMENT_ID);

        verify(momentMapper).softDelete(any(), any(), any(LocalDateTime.class));
    }

    @Test
    void should_addCommentAndIncrementCount_when_friendComments() {
        when(momentMapper.selectById(MOMENT_ID)).thenReturn(activeMoment(ALICE_ID, 0, 0));
        when(friendService.areFriends(BOBBY_ID, ALICE_ID)).thenReturn(true);
        when(momentCommentMapper.insert(any(MomentComment.class))).thenAnswer(invocation -> {
            MomentComment comment = invocation.getArgument(0);
            comment.setId(200L);
            return 1;
        });
        when(userService.getById(BOBBY_ID)).thenReturn(user(BOBBY_ID, "Bobby"));
        CreateCommentRequest request = new CreateCommentRequest();
        request.setContent("👍 好看");

        MomentCommentVO result = momentService.addComment(BOBBY_ID, MOMENT_ID, request);

        assertEquals(200L, result.getId());
        assertEquals("Bobby", result.getAuthorNickname());
        assertEquals("👍 好看", result.getContent());
        assertTrue(result.getMine());
        verify(momentMapper).incrementCommentCount(any(), any(LocalDateTime.class));
    }

    @Test
    void should_rejectComment_when_textExceeds500CodePoints() {
        when(momentMapper.selectById(MOMENT_ID)).thenReturn(activeMoment(ALICE_ID, 0, 0));
        when(friendService.areFriends(BOBBY_ID, ALICE_ID)).thenReturn(true);
        CreateCommentRequest request = new CreateCommentRequest();
        request.setContent("字".repeat(501));

        BizException exception = assertThrows(BizException.class,
                () -> momentService.addComment(BOBBY_ID, MOMENT_ID, request));

        assertEquals(ErrorCode.PARAM_INVALID, exception.getErrorCode());
        verify(momentCommentMapper, never()).insert(any(MomentComment.class));
    }

    @Test
    void should_rejectDeleteComment_when_notOwner() {
        MomentComment comment = new MomentComment();
        comment.setId(200L);
        comment.setMomentId(MOMENT_ID);
        comment.setUserId(BOBBY_ID);
        comment.setIsDeleted(0);
        when(momentCommentMapper.selectById(200L)).thenReturn(comment);
        when(momentMapper.selectById(MOMENT_ID)).thenReturn(activeMoment(ALICE_ID, 0, 1));

        BizException exception = assertThrows(BizException.class,
                () -> momentService.deleteComment(ALICE_ID, 200L));

        assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
    }

    @Test
    void should_softDeleteCommentAndDecrementCount_when_ownerDeletes() {
        MomentComment comment = new MomentComment();
        comment.setId(200L);
        comment.setMomentId(MOMENT_ID);
        comment.setUserId(BOBBY_ID);
        comment.setIsDeleted(0);
        when(momentCommentMapper.selectById(200L)).thenReturn(comment);
        when(momentMapper.selectById(MOMENT_ID)).thenReturn(activeMoment(ALICE_ID, 0, 1));
        when(momentCommentMapper.softDelete(any(), any(), any())).thenReturn(1);

        momentService.deleteComment(BOBBY_ID, 200L);

        verify(momentMapper).decrementCommentCount(any(), any(LocalDateTime.class));
    }

    @Test
    void should_returnPageWithNextCursor_when_feedHasMore() {
        when(friendService.listFriendIds(ALICE_ID)).thenReturn(List.of(BOBBY_ID));
        List<Moment> moments = List.of(
                activeMomentWithId(30L, ALICE_ID, 0, 0),
                activeMomentWithId(20L, BOBBY_ID, 0, 0),
                activeMomentWithId(10L, BOBBY_ID, 0, 0));
        when(momentMapper.selectList(any())).thenReturn(moments);
        when(momentMediaMapper.selectList(any())).thenReturn(List.of());
        when(momentCommentMapper.selectLatestPerMoment(any(), anyInt())).thenReturn(List.of());
        when(momentLikeMapper.selectList(any())).thenReturn(List.of());
        when(userService.listByIds(any())).thenReturn(List.of(user(ALICE_ID, "Alice"), user(BOBBY_ID, "Bobby")));

        MomentPageVO result = momentService.feed(ALICE_ID, null, 2);

        assertTrue(result.getHasMore());
        assertEquals(20L, result.getNextCursor());
        assertEquals(2, result.getItems().size());
        assertEquals(30L, result.getItems().get(0).getId());
        verify(momentMapper).selectList(any());
    }

    @Test
    void should_returnMineOnly_when_mine() {
        when(momentMapper.selectList(any())).thenReturn(List.of());

        MomentPageVO result = momentService.mine(ALICE_ID, null, null);

        assertEquals(List.of(), result.getItems());
        assertFalse(result.getHasMore());
        assertNull(result.getNextCursor());
        verify(friendService, never()).listFriendIds(any());
    }

    private MomentMediaRequest mediaRequest(Long fileId, String type, Long posterFileId) {
        MomentMediaRequest request = new MomentMediaRequest();
        request.setFileId(fileId);
        request.setType(type);
        request.setPosterFileId(posterFileId);
        return request;
    }

    private MediaFile mediaFile(Long id, String mimeType, long sizeBytes, int durationMs, int width, int height) {
        MediaFile mediaFile = new MediaFile();
        mediaFile.setId(id);
        mediaFile.setMimeType(mimeType);
        mediaFile.setSizeBytes(sizeBytes);
        mediaFile.setDurationMs(durationMs);
        mediaFile.setWidth(width);
        mediaFile.setHeight(height);
        mediaFile.setUploaderId(ALICE_ID);
        return mediaFile;
    }

    private Moment activeMoment(Long userId, int likeCount, int commentCount) {
        return activeMomentWithId(MOMENT_ID, userId, likeCount, commentCount);
    }

    private Moment activeMomentWithId(Long id, Long userId, int likeCount, int commentCount) {
        Moment moment = new Moment();
        moment.setId(id);
        moment.setUserId(userId);
        moment.setContent("内容");
        moment.setMediaType(0);
        moment.setMediaCount(0);
        moment.setLikeCount(likeCount);
        moment.setCommentCount(commentCount);
        moment.setIsDeleted(0);
        moment.setCreateTime(LocalDateTime.now());
        return moment;
    }

    private User user(Long id, String nickname) {
        User user = new User();
        user.setId(id);
        user.setNickname(nickname);
        return user;
    }
}
