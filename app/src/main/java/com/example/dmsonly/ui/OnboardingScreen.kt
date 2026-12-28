package com.example.dmsonly.ui

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.dmsonly.R

/**
 * Polished one-time onboarding matching DeReel's OLED dark theme with warm
 * sunset horizon artwork. Collects name and age strictly on-device.
 */
@Composable
fun DeReelOnboardingScreen(
    initialName: String = "",
    initialAge: String = "",
    isEditing: Boolean = false,
    onSubmit: (name: String, age: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by remember { mutableStateOf(initialName) }
    var ageText by remember { mutableStateOf(initialAge) }
    var error by remember { mutableStateOf<String?>(null) }

    val bg = MaterialTheme.colorScheme.background
    val accentGradient = Brush.horizontalGradient(
        listOf(
            Color(0xFFC9345F),
            Color(0xFFB52B75),
            Color(0xFF7B2EA6),
        )
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color(0xFFE1306C),
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        focusedTextColor = MaterialTheme.colorScheme.onBackground,
        unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
        focusedLabelColor = Color(0xFFF472A0),
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        cursorColor = Color(0xFFFCAF45),
        focusedContainerColor = Color(0xFF141118),
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    )

    Surface(
        modifier = modifier.fillMaxSize(),
        color = bg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.Start,
        ) {
            // Atmospheric sunset horizon loop blending seamlessly into OLED black
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.onboarding_hero),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                OnboardingLoopVideo(
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to bg.copy(alpha = 0.15f),
                                0.55f to Color.Transparent,
                                1f to bg,
                            )
                        ),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 28.dp, bottom = 12.dp)
                        .size(62.dp)
                        .clip(RoundedCornerShape(16.dp)),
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
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.Start,
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (isEditing) "Update your details" else "Welcome to DeReel",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.8).sp,
                    lineHeight = 36.sp,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Used only on your phone for time-aware greetings and age-group insights. Nothing is uploaded.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp,
                )

                Spacer(modifier = Modifier.height(28.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(32)
                        error = null
                    },
                    label = { Text("First name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = ageText,
                    onValueChange = { value ->
                        if (value.all(Char::isDigit) && value.length <= 2) {
                            ageText = value
                            error = null
                        }
                    },
                    label = { Text("Age") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )

                error?.let { msg ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = msg,
                        color = Color(0xFFFCAF45),
                        fontSize = 13.sp,
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(accentGradient)
                        .clickable {
                            val trimmedName = name.trim()
                            val parsedAge = ageText.toIntOrNull()
                            when {
                                trimmedName.isEmpty() -> error = "Enter your name to continue."
                                parsedAge == null || parsedAge !in 13..99 -> error = "Enter an age between 13 and 99."
                                else -> onSubmit(trimmedName, parsedAge)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isEditing) "Save" else "Continue",
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

/**
 * Lightweight muted looping background video backed by a TextureView so Compose
 * alpha fades, rounded clips, and overlay badges composite cleanly above it.
 * Falls back silently to the static onboarding_hero drawable underneath if playback fails.
 */
@Composable
private fun OnboardingLoopVideo(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var isVideoReady by remember { mutableStateOf(false) }
    val playerHolder = remember {
        object {
            var player: MediaPlayer? = null
            var surface: Surface? = null
            fun release() {
                runCatching { player?.stop() }
                runCatching { player?.release() }
                player = null
                runCatching { surface?.release() }
                surface = null
            }
        }
    }

    DisposableEffect(context) {
        val activity = context as? ComponentActivity
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching {
                    playerHolder.player?.let { if (!it.isPlaying) it.start() }
                }
                Lifecycle.Event.ON_PAUSE -> runCatching {
                    playerHolder.player?.let { if (it.isPlaying) it.pause() }
                }
                else -> Unit
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose {
            activity?.lifecycle?.removeObserver(observer)
            playerHolder.release()
        }
    }

    AndroidView(
        modifier = modifier.alpha(if (isVideoReady) 1f else 0f),
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = false
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(
                        st: SurfaceTexture,
                        width: Int,
                        height: Int,
                    ) {
                        runCatching {
                            val surface = Surface(st)
                            playerHolder.surface = surface
                            val uri = Uri.parse("android.resource://${ctx.packageName}/${R.raw.onboarding_loop}")
                            MediaPlayer().apply {
                                setSurface(surface)
                                setDataSource(ctx, uri)
                                isLooping = true
                                setVolume(0f, 0f)
                                setOnPreparedListener { mp ->
                                    isVideoReady = true
                                    mp.start()
                                }
                                prepareAsync()
                                playerHolder.player = this
                            }
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(
                        st: SurfaceTexture,
                        width: Int,
                        height: Int,
                    ) = Unit

                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        playerHolder.release()
                        isVideoReady = false
                        return true
                    }

                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
            }
        },
    )
}
