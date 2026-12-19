package com.simplechat.framework.storage;

import java.io.InputStream;

/**
 * 对象存储访问接口。
 */
public interface FileStorageService {

    void putObject(String objectKey, InputStream inputStream, long size, String contentType);

    /**
     * 读取对象片段，供媒体下载与 Range 断点续传使用。
     *
     * @param objectKey 对象 key
     * @param offset    起始字节偏移
     * @param length    读取长度（字节）
     * @return 对象片段流
     */
    InputStream getObject(String objectKey, long offset, long length);
}
