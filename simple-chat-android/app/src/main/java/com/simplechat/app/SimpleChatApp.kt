package com.simplechat.app

import android.app.Application

/**
 * 应用入口：容器首次使用时才创建，避免在 onCreate 里做网络/存储初始化。
 */
class SimpleChatApp : Application() {

    val container: AppContainer by lazy { AppContainer(this) }
}
