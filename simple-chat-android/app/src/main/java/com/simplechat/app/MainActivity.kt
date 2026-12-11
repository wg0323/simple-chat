package com.simplechat.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.simplechat.app.navigation.AppRoot
import com.simplechat.app.ui.theme.SimpleChatTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as SimpleChatApp).container
        setContent {
            SimpleChatTheme {
                AppRoot(container)
            }
        }
    }
}
