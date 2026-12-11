package com.simplechat.server.media.vo;

import java.io.InputStream;

/**
 * 媒体下载数据。
 *
 * @param stream     文件流
 * @param fileName   文件名
 * @param mimeType   MIME 类型
 * @param sizeBytes  文件大小
 */
public record MediaDownload(InputStream stream, String fileName, String mimeType, long sizeBytes) {
}
