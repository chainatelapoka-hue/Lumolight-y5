package com.lumolight.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFFFC857),
    onPrimary = Color(0xFF1A1200),
    secondary = Color(0xFF9AA0B4),
    background = Color(0xFF0B0B0F),
    onBackground = Color(0xFFEDEDF2),
    surface = Color(0xFF16161D),
    onSurface = Color(0xFFEDEDF2),
    surfaceVariant = Color(0xFF23232D),
    onSurfaceVariant = Color(0xFFA6A6B4),
)

@Composable
fun LumoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkScheme, content = content)
}

/** Walks up the ContextWrapper chain to find the hosting Activity. */
fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
