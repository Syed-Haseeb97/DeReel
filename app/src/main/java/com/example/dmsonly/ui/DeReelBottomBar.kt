package com.example.dmsonly.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dmsonly.web.DeReelTab

/**
 * Instagram-style bottom navigation bar containing only distraction-free
 * sections: DMs, Search, Explore (filtered), Activity, and Profile.
 * Home Feed and Reels are intentionally excluded.
 */
@Composable
fun DeReelBottomBar(
    selectedTab: DeReelTab?,
    onTabSelected: (DeReelTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val activeColor = MaterialTheme.colorScheme.onSurface
    val inactiveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = surfaceColor,
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BottomBarItem(
                    tab = DeReelTab.DMS,
                    label = "DMs",
                    isSelected = selectedTab == DeReelTab.DMS,
                    activeColor = activeColor,
                    inactiveColor = inactiveColor,
                    onClick = { onTabSelected(DeReelTab.DMS) },
                    modifier = Modifier.weight(1f),
                    cutoutColor = surfaceColor,
                )
                BottomBarItem(
                    tab = DeReelTab.SEARCH,
                    label = "Search",
                    isSelected = selectedTab == DeReelTab.SEARCH,
                    activeColor = activeColor,
                    inactiveColor = inactiveColor,
                    onClick = { onTabSelected(DeReelTab.SEARCH) },
                    modifier = Modifier.weight(1f),
                )
                BottomBarItem(
                    tab = DeReelTab.EXPLORE,
                    label = "Explore",
                    isSelected = selectedTab == DeReelTab.EXPLORE,
                    activeColor = activeColor,
                    inactiveColor = inactiveColor,
                    onClick = { onTabSelected(DeReelTab.EXPLORE) },
                    modifier = Modifier.weight(1f),
                    cutoutColor = surfaceColor,
                )
                BottomBarItem(
                    tab = DeReelTab.NOTIFICATIONS,
                    label = "Activity",
                    isSelected = selectedTab == DeReelTab.NOTIFICATIONS,
                    activeColor = activeColor,
                    inactiveColor = inactiveColor,
                    onClick = { onTabSelected(DeReelTab.NOTIFICATIONS) },
                    modifier = Modifier.weight(1f),
                )
                BottomBarItem(
                    tab = DeReelTab.PROFILE,
                    label = "Profile",
                    isSelected = selectedTab == DeReelTab.PROFILE,
                    activeColor = activeColor,
                    inactiveColor = inactiveColor,
                    onClick = { onTabSelected(DeReelTab.PROFILE) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    tab: DeReelTab,
    label: String,
    isSelected: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cutoutColor: Color = Color.White,
) {
    val tint = if (isSelected) activeColor else inactiveColor
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .semantics {
                contentDescription = label
                selected = isSelected
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Canvas(modifier = Modifier.size(24.dp)) {
                when (tab) {
                    DeReelTab.DMS -> drawDmIcon(tint, cutoutColor, isSelected)
                    DeReelTab.SEARCH -> drawSearchIcon(tint, isSelected)
                    DeReelTab.EXPLORE -> drawExploreIcon(tint, cutoutColor, isSelected)
                    DeReelTab.NOTIFICATIONS -> drawHeartIcon(tint, isSelected)
                    DeReelTab.PROFILE -> drawProfileIcon(tint, isSelected)
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = tint,
                maxLines = 1,
            )
        }
    }
}

private fun DrawScope.strokeFor(filled: Boolean): Stroke = Stroke(
    width = if (filled) size.minDimension * 0.095f else size.minDimension * 0.075f,
    cap = StrokeCap.Round,
    join = StrokeJoin.Round,
)

private fun DrawScope.drawDmIcon(color: Color, cutoutColor: Color, filled: Boolean) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(w * 0.12f, h * 0.20f)
        lineTo(w * 0.88f, h * 0.20f)
        lineTo(w * 0.48f, h * 0.84f)
        lineTo(w * 0.40f, h * 0.50f)
        close()
    }
    if (filled) {
        drawPath(path, color = color, style = Fill)
        drawLine(
            color = cutoutColor,
            start = Offset(w * 0.40f, h * 0.50f),
            end = Offset(w * 0.88f, h * 0.20f),
            strokeWidth = w * 0.085f,
            cap = StrokeCap.Round,
        )
    } else {
        drawPath(path, color = color, style = strokeFor(false))
        drawLine(
            color = color,
            start = Offset(w * 0.40f, h * 0.50f),
            end = Offset(w * 0.88f, h * 0.20f),
            strokeWidth = w * 0.07f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawSearchIcon(color: Color, filled: Boolean) {
    val w = size.width
    val h = size.height
    val radius = w * 0.30f
    val center = Offset(w * 0.43f, h * 0.43f)
    drawCircle(
        color = color,
        radius = radius,
        center = center,
        style = strokeFor(filled),
    )
    drawLine(
        color = color,
        start = Offset(center.x + radius * 0.72f, center.y + radius * 0.72f),
        end = Offset(w * 0.86f, h * 0.86f),
        strokeWidth = if (filled) w * 0.105f else w * 0.078f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawExploreIcon(color: Color, cutoutColor: Color, filled: Boolean) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.5f)
    val radius = w * 0.39f
    drawCircle(
        color = color,
        radius = radius,
        center = center,
        style = if (filled) Fill else strokeFor(false),
    )
    val needle = Path().apply {
        moveTo(w * 0.65f, h * 0.35f)
        lineTo(w * 0.54f, h * 0.54f)
        lineTo(w * 0.35f, h * 0.65f)
        lineTo(w * 0.46f, h * 0.46f)
        close()
    }
    if (filled) {
        drawPath(needle, color = cutoutColor, style = Fill)
    } else {
        drawPath(needle, color = color, style = strokeFor(false))
    }
}

private fun DrawScope.drawHeartIcon(color: Color, filled: Boolean) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(w * 0.50f, h * 0.83f)
        cubicTo(w * 0.14f, h * 0.60f, w * 0.08f, h * 0.28f, w * 0.29f, h * 0.19f)
        cubicTo(w * 0.40f, h * 0.14f, w * 0.47f, h * 0.22f, w * 0.50f, h * 0.29f)
        cubicTo(w * 0.53f, h * 0.22f, w * 0.60f, h * 0.14f, w * 0.71f, h * 0.19f)
        cubicTo(w * 0.92f, h * 0.28f, w * 0.86f, h * 0.60f, w * 0.50f, h * 0.83f)
        close()
    }
    drawPath(
        path = path,
        color = color,
        style = if (filled) Fill else strokeFor(false),
    )
}

private fun DrawScope.drawProfileIcon(color: Color, filled: Boolean) {
    val w = size.width
    val h = size.height
    // Outer rounded ring matching Instagram's profile icon.
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.12f, h * 0.12f),
        size = Size(w * 0.76f, h * 0.76f),
        cornerRadius = CornerRadius(w * 0.38f, w * 0.38f),
        style = strokeFor(filled),
    )
    drawCircle(
        color = color,
        radius = w * 0.135f,
        center = Offset(w * 0.50f, h * 0.40f),
        style = if (filled) Fill else strokeFor(false),
    )
    val shoulders = Path().apply {
        moveTo(w * 0.27f, h * 0.76f)
        cubicTo(w * 0.31f, h * 0.58f, w * 0.69f, h * 0.58f, w * 0.73f, h * 0.76f)
    }
    drawPath(
        path = shoulders,
        color = color,
        style = strokeFor(filled),
    )
}
