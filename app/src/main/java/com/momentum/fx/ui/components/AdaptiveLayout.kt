package com.momentum.fx.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class MomentumWindowClass {
    COMPACT,   // < 600dp (phones, narrow split-screen)
    MEDIUM,    // 600..839dp (foldables unfolded, 7-8" tablets, phone landscape)
    EXPANDED   // >= 840dp (10-14" tablets, landscape foldables, DeX)
}

@Immutable
data class AdaptiveLayoutSpec(
    val widthDp: Int,
    val heightDp: Int,
    val windowClass: MomentumWindowClass,
    val isLandscape: Boolean,
    val isSmallPhone: Boolean,
    val useNavigationRail: Boolean,
    val useSideBySideStudio: Boolean,
    val posterGridColumns: Int,
    val draftGridColumns: Int,
    val horizontalPadding: Dp,
    val contentMaxWidth: Dp,
    val bottomDockSpacer: Dp
) {
    val isTabletOrWide: Boolean get() = windowClass != MomentumWindowClass.COMPACT
}

@Composable
fun rememberAdaptiveLayoutSpec(): AdaptiveLayoutSpec {
    val config = LocalConfiguration.current
    val w = config.screenWidthDp.coerceAtLeast(320)
    val h = config.screenHeightDp.coerceAtLeast(480)
    val landscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE || w > h

    return remember(w, h, landscape) {
        val winClass = when {
            w >= 840 -> MomentumWindowClass.EXPANDED
            w >= 600 -> MomentumWindowClass.MEDIUM
            else -> MomentumWindowClass.COMPACT
        }
        val smallPhone = w < 360 || h < 640
        val useRail = w >= 720
        val sideBySide = w >= 660 || (landscape && w >= 560)
        val posterCols = when {
            w >= 960 -> 4
            w >= 600 -> 3
            else -> 2
        }
        val draftCols = if (w >= 640) 2 else 1
        val hPad = when {
            w >= 960 -> 28.dp
            w >= 600 -> 22.dp
            smallPhone -> 12.dp
            else -> 16.dp
        }
        AdaptiveLayoutSpec(
            widthDp = w,
            heightDp = h,
            windowClass = winClass,
            isLandscape = landscape,
            isSmallPhone = smallPhone,
            useNavigationRail = useRail,
            useSideBySideStudio = sideBySide,
            posterGridColumns = posterCols,
            draftGridColumns = draftCols,
            horizontalPadding = hPad,
            contentMaxWidth = 1280.dp,
            bottomDockSpacer = if (useRail) 28.dp else 104.dp
        )
    }
}

/**
 * Centers content cleanly on ultra-wide tablets and Chromebooks while remaining
 * 100% edge-to-edge on compact phones.
 */
@Composable
fun ResponsiveCenterContainer(
    maxWidth: Dp = 1280.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth),
            content = content
        )
    }
}
