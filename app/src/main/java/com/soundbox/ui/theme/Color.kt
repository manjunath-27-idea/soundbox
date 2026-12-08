package com.soundbox.ui.theme

import androidx.compose.ui.graphics.Color

// ---------- Dark (default) merchant palette ----------
val DarkBackground = Color(0xFF090A0F)
val DarkSurface = Color(0xFF0F1219)
val DarkCard = Color(0xFF131620)
val DarkCardElevated = Color(0xFF1A1E2A)
val DarkDivider = Color(0xFF2A303C)
val DarkTextPrimary = Color(0xFFFFFFFF)
val DarkTextSecondary = Color(0xFFB0B7C3)
val DarkTextOnSurface = Color(0xFFE4E7EB)

// ---------- Light palette ----------
val LightBackground = Color(0xFFFAFAFA)
val LightCard = Color(0xFFFFFFFF)
val LightDivider = Color(0xFFE5E7EB)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)

// ---------- Brand ----------
val Emerald = Color(0xFF10B981)
val EmeraldContainer = Color(0xFF10B981).copy(alpha = 0.15f)
val Amber = Color(0xFFF59E0B)
val AmberContainer = Color(0xFFF59E0B).copy(alpha = 0.12f)
val ErrorRed = Color(0xFFEF4444)

// UPI app badge colors
val GpayColor = Color(0xFF4285F4)
val PhonePeColor = Color(0xFF652591)
val PaytmColor = Color(0xFF002986)
val BhimColor = Color(0xFF1A73E8)
val AmazonPayColor = Color(0xFFFF9900)
val NaviColor = Color(0xFF00C48F)
val WhatsAppColor = Color(0xFF25D366)
val CredColor = Color(0xFF0A192F)
val SuperMoneyColor = Color(0xFF6C63FF)

fun upiColorFor(packageName: String): Color = when (packageName) {
    "com.google.android.apps.nbu.paisa.user", "com.google.android.apps.nbu.paisa.merchant" -> GpayColor
    "com.phonepe.app", "com.phonepe.app.business" -> PhonePeColor
    "net.one97.paytm", "com.paytm.business" -> PaytmColor
    "in.org.npci.upiapp" -> BhimColor
    "in.amazon.mShop.android.shopping" -> AmazonPayColor
    "com.naviapp" -> NaviColor
    "com.whatsapp" -> WhatsAppColor
    "com.dreamplug.androidapp" -> CredColor
    "money.super.payments" -> SuperMoneyColor
    else -> Color(0xFF6B7280)
}
