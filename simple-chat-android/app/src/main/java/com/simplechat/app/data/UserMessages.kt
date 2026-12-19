package com.simplechat.app.data

import com.simplechat.app.data.model.ApiException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * 将异常转换为可展示给用户的中文提示：业务错误保留业务文案，
 * 网络与未知异常使用固定提示，避免把 IP、端口或英文技术信息显示在页面上。
 */
fun Throwable.toUserMessage(fallback: String): String {
    val safeFallback = fallback.ifBlank { DEFAULT_MESSAGE }
    return when (this) {
        is ApiException -> message?.takeIf { it.isNotBlank() } ?: safeFallback
        is SocketTimeoutException -> "连接服务器超时，请稍后重试"
        is UnknownHostException -> "无法连接服务器，请检查网络"
        is ConnectException -> "无法连接服务器，请检查网络或稍后重试"
        is IOException -> "网络连接失败，请检查网络或稍后重试"
        else -> safeFallback
    }
}

private const val DEFAULT_MESSAGE = "操作失败，请重试"
