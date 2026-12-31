@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package hu.aidstudio.promotion.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import hu.aidstudio.promotion.R

import hu.aidstudio.promotion.ui.theme.Am
import java.io.File
import platform.Foundation.NSURL
import platform.WebKit.WKWebView

private operator fun NSURL.plus(anchor: String?): NSURL = anchor?.let { NSURL.URLWithString("#$it", relativeToURL = this) } ?: this
