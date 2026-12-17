package com.vodka.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.vodka.android.core.nav.VodkaApp
import com.vodka.android.core.report.AppLog
import com.vodka.android.core.theme.VodkaColors
import com.vodka.android.core.theme.VodkaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        if (savedInstanceState == null) {
            AppLog.i("App", "VODKA-ANDROID ${BuildConfig.VERSION_NAME} khởi động")
        }
        setContent {
            VodkaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = VodkaColors.Background,
                ) {
                    VodkaApp()
                }
            }
        }
    }
}
