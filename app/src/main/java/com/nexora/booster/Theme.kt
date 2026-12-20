package com.nexora.booster

import androidx.compose.ui.graphics.Color

val Background = Color(0xFF07070D)
val CardColor = Color(0xFF14141F)
val Muted = Color(0xFF9898B1)
val Healthy = Color(0xFF49E7AC)
val Warning = Color(0xFFFFB54A)
val Danger = Color(0xFFFF5371)

data class NexoraPalette(
    val name: String,
    val primary: Color,
    val secondary: Color
)

val Palettes = listOf(
    NexoraPalette(
        "HYBRID",
        Color(0xFFA36AFF),
        Color(0xFF38EAFF)
    ),
    NexoraPalette(
        "INFERNO",
        Color(0xFFFF385F),
        Color(0xFFFF9345)
    ),
    NexoraPalette(
        "ICE",
        Color(0xFF458EFF),
        Color(0xFF4AFFF5)
    ),
    NexoraPalette(
        "TOXIC",
        Color(0xFF7CFF54),
        Color(0xFF00EBA5)
    ),
    NexoraPalette(
        "PREMIUM",
        Color(0xFFFFCB55),
        Color(0xFFFFF1B0)
    )
)
