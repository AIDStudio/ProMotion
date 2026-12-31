package hu.aidstudio.promotion.platform

import androidx.compose.runtime.staticCompositionLocalOf

val LocalContext = staticCompositionLocalOf<android.content.Context> { android.content.Desk.context }
