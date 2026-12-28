package com.example.dmsonly.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dmsonly.R
import com.example.dmsonly.data.DailyFact
import com.example.dmsonly.data.DeReelMetrics
import com.example.dmsonly.data.TodayStats
import com.example.dmsonly.web.StoryTrayItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private object StoryAvatarCache {
    private val cache = object : LruCache<String, Bitmap>(40) {}

    fun get(url: String): Bitmap? = cache.get(url)

    fun put(url: String, bitmap: Bitmap) {
        cache.put(url, bitmap)
    }
}

private val SunsetGold = Color(0xFFFCAF45)
private val SunsetOrange = Color(0xFFF77737)
private val SunsetRose = Color(0xFFE1306C)
private val SunsetMagenta = Color(0xFFC13584)
private val SunsetCoral = Color(0xFFF472A0)
private val SunsetPlum = Color(0xFF833AB4)
private val CalmMint = Color(0xFF4ADE80)
private val TwilightViolet = Color(0xFFA78BFA)

/**
 * Calm, atmospheric Home canvas featuring the DeReel brand header, a time-aware
 * greeting banner with real dusk/dawn artwork, native Stories tray, honest
 * Today focus card (screen time, focus grade, shield saves), and Daily Fact card.
 */
@Composable
fun DeReelHomeScreen(
    stories: List<StoryTrayItem>,
    isLoggedIn: Boolean,
    greeting: String,
    timeBucketLabel: String,
    isDaytime: Boolean,
    todayStats: TodayStats,
    dailyFact: DailyFact,
    onStoryClick: (StoryTrayItem) -> Unit,
    onRefreshStories: () -> Unit,
    onEditProfile: () -> Unit,
    onRefreshSession: () -> Unit,
    onClearSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_background),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "DeReel logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .scale(1.42f),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "DeReel",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.5).sp,
                    )
                }

                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More options",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit name & age") },
                            onClick = {
                                showMenu = false
                                onEditProfile()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Refresh Instagram") },
                            onClick = {
                                showMenu = false
                                onRefreshSession()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Clear Instagram session") },
                            onClick = {
                                showMenu = false
                                onClearSession()
                            },
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                GreetingBannerCard(
                    greeting = greeting,
                    timeBucketLabel = timeBucketLabel,
                    isDaytime = isDaytime,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )

                if (isLoggedIn) {
                    Spacer(modifier = Modifier.height(6.dp))
                    StoriesSection(
                        stories = stories,
                        onStoryClick = onStoryClick,
                        onRefreshStories = onRefreshStories,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    TodayFocusCard(todayStats = todayStats)
                    DailyFactCard(
                        fact = dailyFact,
                        ageBracketLabel = todayStats.ageBracketLabel,
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun GreetingBannerCard(
    greeting: String,
    timeBucketLabel: String,
    isDaytime: Boolean,
    modifier: Modifier = Modifier,
) {
    val artRes = if (isDaytime) R.drawable.home_day else R.drawable.home_night
    val eyebrowColor = if (isDaytime) SunsetGold else TwilightViolet
    val borderColor = if (isDaytime) SunsetRose.copy(alpha = 0.24f) else TwilightViolet.copy(alpha = 0.24f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(142.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(0.75.dp, borderColor, RoundedCornerShape(20.dp)),
    ) {
        Image(
            painter = painterResource(id = artRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color.Black.copy(alpha = 0.62f),
                        0.68f to Color.Black.copy(alpha = 0.22f),
                        1f to Color.Transparent,
                    )
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.55f to Color.Black.copy(alpha = 0.16f),
                        1f to Color.Black.copy(alpha = 0.72f),
                    )
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Text(
                text = timeBucketLabel,
                color = eyebrowColor,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.2.sp,
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = greeting,
                color = Color(0xFFFAFAFC),
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp,
                lineHeight = 25.sp,
            )
        }
    }
}

@Composable
private fun TodayFocusCard(todayStats: TodayStats) {
    // Calm 60-minute daily scale for visual pacing (no "saved time" estimate).
    val progressScaleMinutes = 60f
    val targetProgress = when {
        todayStats.deReelMinutes <= 0 -> 0f
        else -> (todayStats.deReelMinutes.toFloat() / progressScaleMinutes).coerceIn(0.03f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
        label = "screenTimeRing",
    )

    val gradeTint = when (todayStats.focusGrade) {
        "A+", "A" -> CalmMint
        "B" -> SunsetGold
        else -> SunsetCoral
    }

    val ringColors = listOf(
        SunsetGold,
        SunsetOrange,
        SunsetRose,
        SunsetMagenta,
        SunsetPlum,
        SunsetGold,
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 0.75.dp,
                color = SunsetRose.copy(alpha = 0.24f),
                shape = RoundedCornerShape(22.dp),
            ),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0E0C12),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Flagship circular Screen Time ring (Apple/Oura/Opal style in IG sunset palette)
            Box(
                modifier = Modifier.size(144.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 14.dp.toPx()
                    val glowPx = 22.dp.toPx()
                    val inset = glowPx / 2f
                    val arcSize = androidx.compose.ui.geometry.Size(
                        width = size.width - glowPx,
                        height = size.height - glowPx,
                    )
                    val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
                    val sweepBrush = Brush.sweepGradient(
                        colors = ringColors,
                        center = center,
                    )

                    // Rotate canvas so sweepGradient seam starts cleanly at 12 o'clock.
                    rotate(degrees = -90f, pivot = center) {
                        // Subtle chromatically tinted inactive track
                        drawArc(
                            color = SunsetMagenta.copy(alpha = 0.16f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )

                        if (animatedProgress > 0.002f) {
                            val sweep = (animatedProgress * 360f).coerceIn(8f, 360f)
                            // Soft OLED luminance glow beneath active arc
                            drawArc(
                                brush = sweepBrush,
                                startAngle = 0f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                alpha = 0.18f,
                                style = Stroke(width = glowPx, cap = StrokeCap.Round),
                            )
                            // Crisp primary active gradient arc
                            drawArc(
                                brush = sweepBrush,
                                startAngle = 0f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "TODAY",
                        color = SunsetCoral,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = DeReelMetrics.formatDuration(todayStats.deReelMinutes),
                        color = Color(0xFFFAFAFC),
                        fontSize = 27.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.8).sp,
                    )
                    Text(
                        text = "in DeReel",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.5.sp,
                    )
                }
            }

            // Right column: clean, real metrics only
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(gradeTint.copy(alpha = 0.15f))
                            .border(
                                width = 0.75.dp,
                                color = gradeTint.copy(alpha = 0.42f),
                                shape = RoundedCornerShape(10.dp),
                            )
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = todayStats.focusGrade,
                            color = gradeTint,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column {
                        Text(
                            text = "Focus grade",
                            color = Color(0xFFFAFAFC),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "60m calm pace",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                        )
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = Color(0xFF26202B))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(SunsetGold, SunsetRose))
                                ),
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = "${todayStats.shieldSaves}",
                            color = SunsetGold,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.4).sp,
                        )
                    }
                    Text(
                        text = if (todayStats.shieldSaves == 1) {
                            "rabbit hole stopped"
                        } else {
                            "rabbit holes stopped"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyFactCard(
    fact: DailyFact,
    ageBracketLabel: String,
) {
    val audienceLabel = if ("all" in fact.ageGroups && fact.ageGroups.size == 1) {
        "All ages"
    } else {
        "Ages $ageBracketLabel"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = 0.75.dp,
                color = SunsetPlum.copy(alpha = 0.34f),
                shape = RoundedCornerShape(20.dp),
            ),
    ) {
        Image(
            painter = painterResource(id = R.drawable.fact_card_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color.Black.copy(alpha = 0.42f),
                        0.65f to Color.Black.copy(alpha = 0.14f),
                        1f to Color.Black.copy(alpha = 0.08f),
                    )
                ),
        )

        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "DAILY FACT",
                    color = SunsetGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.1.sp,
                )
                Text(
                    text = audienceLabel,
                    color = Color(0xFFF5E9F2),
                    fontSize = 11.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = fact.stat,
                color = Color(0xFFFFFFFF),
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.5).sp,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = fact.body,
                color = Color(0xFFEDEAF0),
                fontSize = 13.5.sp,
                lineHeight = 19.5.sp,
            )

            if (fact.source.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Source: ${fact.source}",
                    color = Color(0xFFD0C4D4),
                    fontSize = 11.5.sp,
                )
            }
        }
    }
}

@Composable
private fun StoriesSection(
    stories: List<StoryTrayItem>,
    onStoryClick: (StoryTrayItem) -> Unit,
    onRefreshStories: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Stories",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.2.sp,
            )
            IconButton(
                onClick = onRefreshStories,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh stories",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        if (stories.isEmpty()) {
            Text(
                text = "No stories available right now.",
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            )
        } else {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(stories, key = { it.username }) { item ->
                    StoryBubble(item = item, onClick = { onStoryClick(item) })
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun StoryBubble(
    item: StoryTrayItem,
    onClick: () -> Unit,
) {
    val bgColor = MaterialTheme.colorScheme.background
    val ringBrush = when {
        item.hasUnseen && item.isCloseFriends -> Brush.linearGradient(
            listOf(Color(0xFF22C55E), CalmMint, Color(0xFF16A34A))
        )
        item.hasUnseen -> Brush.linearGradient(
            listOf(SunsetGold, SunsetRose, SunsetPlum)
        )
        else -> Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.outlineVariant,
                MaterialTheme.colorScheme.outlineVariant,
            )
        )
    }

    Column(
        modifier = Modifier
            .width(74.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .border(
                    width = if (item.hasUnseen) 2.5.dp else 1.25.dp,
                    brush = ringBrush,
                    shape = CircleShape,
                )
                .padding(4.dp)
                .clip(CircleShape)
                .background(bgColor)
                .padding(1.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            StoryAvatarImage(
                url = item.avatarUrl,
                username = item.username,
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = item.username,
            color = if (item.hasUnseen) {
                MaterialTheme.colorScheme.onBackground
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun StoryAvatarImage(
    url: String,
    username: String,
) {
    var bitmap by remember(url) {
        mutableStateOf(if (url.isNotBlank()) StoryAvatarCache.get(url) else null)
    }

    LaunchedEffect(url) {
        if (url.isBlank() || bitmap != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6000
                    readTimeout = 6000
                    instanceFollowRedirects = true
                }
                connection.inputStream.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }?.also { decoded ->
                    StoryAvatarCache.put(url, decoded)
                }
            }.getOrNull()
        }
        if (loaded != null) bitmap = loaded
    }

    val loadedBitmap = bitmap
    if (loadedBitmap != null) {
        Image(
            bitmap = loadedBitmap.asImageBitmap(),
            contentDescription = "$username story",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        Text(
            text = username.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
