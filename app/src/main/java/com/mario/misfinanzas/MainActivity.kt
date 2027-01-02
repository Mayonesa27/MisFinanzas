package com.mario.misfinanzas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import com.mario.misfinanzas.data.AppSettings
import com.mario.misfinanzas.data.Repo
import com.mario.misfinanzas.data.ThemeMode
import com.mario.misfinanzas.ui.AppRoot
import com.mario.misfinanzas.ui.MisFinanzasTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppSettings.init(applicationContext)
        Repo.init(applicationContext)
        setContent {
            val darkTheme = when (AppSettings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            MisFinanzasTheme(darkTheme = darkTheme, accent = AppSettings.appAccent) {
                AppRoot()
            }
        }
    }
}
