package com.example.ui.sandbox

import android.graphics.Color as AndroidColor
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.sandbox.SandboxAppId
import com.example.ui.theme.ElectricCyan

fun parseSandboxColor(hex: String, fallback: Color = ElectricCyan): Color =
    runCatching { Color(AndroidColor.parseColor(hex)) }.getOrDefault(fallback)

fun sandboxAppIcon(appId: SandboxAppId): ImageVector = when (appId) {
    SandboxAppId.HOME -> Icons.Rounded.Home
    SandboxAppId.LIFE_SIM -> Icons.Rounded.Favorite
    SandboxAppId.YOUTUBE -> Icons.Rounded.SmartDisplay
    SandboxAppId.INSTAGRAM -> Icons.Rounded.PhotoCamera
    SandboxAppId.FACEBOOK -> Icons.Rounded.Groups
    SandboxAppId.X_SOCIAL -> Icons.Rounded.Tag
    SandboxAppId.BROWSER -> Icons.Rounded.Public
    SandboxAppId.AI_HUB -> Icons.Rounded.Forum
    SandboxAppId.NOTES -> Icons.Rounded.EditNote
    SandboxAppId.SCREEN_SHARE -> Icons.Rounded.Cast
    SandboxAppId.VOICE_CHAT -> Icons.Rounded.Mic
    SandboxAppId.RECENTS -> Icons.Rounded.ViewCarousel
}
