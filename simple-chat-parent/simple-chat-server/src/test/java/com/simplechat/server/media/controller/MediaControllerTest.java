package com.simplechat.server.media.controller;

import com.simplechat.server.media.entity.MediaFile;
import com.simplechat.server.media.service.MediaService;
import com.simplechat.server.media.vo.MediaDownload;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 媒体下载 Range 处理单元测试。
 */
@ExtendWith(MockitoExtension.class)
class MediaControllerTest {

    private static final byte[] CONTENT = "0123456789".getBytes(StandardCharsets.UTF_8);

    @Mock
    private MediaService mediaService;

    private MediaController mediaController;

    @BeforeEach
    void setUp() {
        mediaController = new MediaController(mediaService);
    }

    @Test
    void should_return206AndPartialContent_when_rangeHeaderValid() {
        when(mediaService.requireFile(1L)).thenReturn(mediaFile());
        when(mediaService.download(1L, 2, 4)).thenReturn(download(CONTENT, 2, 4));

        ResponseEntity<Resource> response = mediaController.download(1L, "bytes=2-5");

        assertEquals(HttpStatus.PARTIAL_CONTENT, response.getStatusCode());
        assertEquals("bytes 2-5/10", response.getHeaders().getFirst(HttpHeaders.CONTENT_RANGE));
        assertEquals("bytes", response.getHeaders().getFirst(HttpHeaders.ACCEPT_RANGES));
        assertEquals(4L, response.getHeaders().getContentLength());
        assertNotNull(response.getBody());
    }

    @Test
    void should_return200AndFullContent_when_noRangeHeader() {
        when(mediaService.requireFile(1L)).thenReturn(mediaFile());
        when(mediaService.download(1L, 0, 10)).thenReturn(download(CONTENT, 0, 10));

        ResponseEntity<Resource> response = mediaController.download(1L, null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("bytes", response.getHeaders().getFirst(HttpHeaders.ACCEPT_RANGES));
        assertEquals(10L, response.getHeaders().getContentLength());
    }

    @Test
    void should_clampRangeEnd_when_rangeExceedsSize() {
        when(mediaService.requireFile(1L)).thenReturn(mediaFile());
        when(mediaService.download(1L, 8, 2)).thenReturn(download(CONTENT, 8, 2));

        ResponseEntity<Resource> response = mediaController.download(1L, "bytes=8-100");

        assertEquals(HttpStatus.PARTIAL_CONTENT, response.getStatusCode());
        assertEquals("bytes 8-9/10", response.getHeaders().getFirst(HttpHeaders.CONTENT_RANGE));
    }

    @Test
    void should_return416_when_rangeStartBeyondSize() {
        when(mediaService.requireFile(1L)).thenReturn(mediaFile());

        ResponseEntity<Resource> response = mediaController.download(1L, "bytes=20-30");

        assertEquals(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE, response.getStatusCode());
        assertEquals("bytes */10", response.getHeaders().getFirst(HttpHeaders.CONTENT_RANGE));
        verify(mediaService, org.mockito.Mockito.never()).download(1L, 0, 10);
    }

    private MediaFile mediaFile() {
        MediaFile mediaFile = new MediaFile();
        mediaFile.setId(1L);
        mediaFile.setOriginalName("demo.mp4");
        mediaFile.setMimeType("video/mp4");
        mediaFile.setSizeBytes((long) CONTENT.length);
        return mediaFile;
    }

    private MediaDownload download(byte[] content, int offset, int length) {
        return new MediaDownload(new ByteArrayInputStream(content, offset, length),
                "demo.mp4", "video/mp4", content.length);
    }
}
