package com.simplechat.framework.storage;

import java.io.InputStream;

/**
 * 对象存储访问接口。
 */
public interface FileStorageService {

    void putObject(String objectKey, InputStream inputStream, long size, String contentType);

    InputStream getObject(String objectKey);
}
