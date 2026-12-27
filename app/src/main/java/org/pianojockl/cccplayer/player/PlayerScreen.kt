package org.pianojockl.cccplayer.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import org.pianojockl.cccplayer.ui.formatDuration
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private enum class DragMode { SEEK, VOLUME, BRIGHTNESS }

private sealed interface GestureHud {
    data class Seek(val deltaMs: Long, val targetMs: Long) : GestureHud
    data class Volume(val percent: Int) : GestureHud
    data class Brightness(val percent: Int) : GestureHud
}

private const val SEEK_RANGE_MS = 120_000f
private const val VOLUME_FULL_SWIPE = 200f
private const val BRIGHTNESS_FULL_SWIPE = 100f
private const val DOUBLE_TAP_SEEK_MS = 10_000L

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val player = viewModel.player
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val view = LocalView.current

    BackHandler(onBack = onBack)

    DisposableEffect(activity, view) {
        val window = activity?.window
        val controller = if (window != null) WindowCompat.getInsetsController(window, view) else null
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    val originalBrightness = remember(activity) {
        activity?.window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }
    var brightness by remember(activity) { mutableFloatStateOf(initialBrightness(activity)) }
    val applyBrightness: (Float) -> Unit = remember(activity) {
        { value ->
            val clamped = value.coerceIn(0.01f, 1f)
            brightness = clamped
            activity?.window?.let { window ->
                val attributes = window.attributes
                attributes.screenBrightness = clamped
                window.attributes = attributes
            }
        }
    }
    DisposableEffect(activity) {
        onDispose {
            activity?.window?.let { window ->
                val attributes = window.attributes
                attributes.screenBrightness = originalBrightness
                window.attributes = attributes
            }
        }
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var scrubMs by remember { mutableStateOf<Long?>(null) }
    var dragMode by remember { mutableStateOf<DragMode?>(null) }
    var dragStartFractions by remember { mutableStateOf(0.5f) }
    var dragStartVolume by remember { mutableIntStateOf(100) }
    var dragStartBrightness by remember { mutableFloatStateOf(brightness) }
    var dragStartPosition by remember { mutableLongStateOf(0L) }
    var dragSeekTarget by remember { mutableLongStateOf(0L) }

    var hud by remember { mutableStateOf<GestureHud?>(null) }
    var hudNonce by remember { mutableIntStateOf(0) }
    val showHud: (GestureHud) -> Unit = {
        hud = it
        hudNonce += 1
    }
    LaunchedEffect(hudNonce) {
        if (hud != null) {
            delay(900L)
            hud = null
        }
    }
    LaunchedEffect(state.resumeNotice) {
        if (state.resumeNotice != null) {
            delay(3_000L)
            viewModel.clearResumeNotice()
        }
    }
    val scrubbing = scrubMs != null
    LaunchedEffect(controlsVisible, state.isPlaying, state.buffering, state.error, scrubbing) {
        if (controlsVisible && state.isPlaying && !state.buffering && state.error == null && !scrubbing) {
            delay(3_500L)
            controlsVisible = false
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        PlayerSurface(player = player, modifier = Modifier.fillMaxSize())

        Box(
            modifier = Modifier.fillMaxSize().playerGestures(
                onTap = { controlsVisible = !controlsVisible },
                onDoubleTap = { xFraction ->
                    if (!state.live) {
                        val duration = state.durationMs
                        if (duration > 0L) {
                            val delta = if (xFraction < 0.5f) -DOUBLE_TAP_SEEK_MS else DOUBLE_TAP_SEEK_MS
                            val target = (state.positionMs + delta).coerceIn(0L, duration)
                            viewModel.seekTo(target)
                            showHud(GestureHud.Seek(delta, target))
                        }
                    }
                },
                onDragStart = { startXFraction ->
                    dragMode = null
                    dragStartFractions = startXFraction
                    dragStartVolume = viewModel.state.value.volumePercent
                    dragStartBrightness = brightness
                    dragStartPosition = viewModel.state.value.positionMs
                    dragSeekTarget = dragStartPosition
                    controlsVisible = false
                },
                onDrag = { dxFraction, dyFraction ->
                    if (dragMode == null) {
                        val horizontal = abs(dxFraction)
                        val vertical = abs(dyFraction)
                        if (max(horizontal, vertical) > 0.012f) {
                            dragMode = when {
                                horizontal > vertical -> DragMode.SEEK
                                dragStartFractions >= 0.5f -> DragMode.VOLUME
                                else -> DragMode.BRIGHTNESS
                            }
                        }
                    }
                    when (dragMode) {
                        DragMode.SEEK -> {
                            if (!state.live) {
                                val duration = state.durationMs
                                if (duration > 0L) {
                                    val delta = (dxFraction * SEEK_RANGE_MS).roundToLong()
                                    val target = (dragStartPosition + delta).coerceIn(0L, duration)
                                    dragSeekTarget = target
                                    showHud(GestureHud.Seek(delta, target))
                                }
                            }
                        }
                        DragMode.VOLUME -> {
                            val delta = -dyFraction * VOLUME_FULL_SWIPE
                            val percent = (dragStartVolume + delta).roundToInt().coerceIn(0, PlayerViewModel.MAX_VOLUME_PERCENT)
                            viewModel.setVolumePercent(percent, persist = false)
                            showHud(GestureHud.Volume(percent))
                        }
                        DragMode.BRIGHTNESS -> {
                            val delta = -dyFraction * BRIGHTNESS_FULL_SWIPE
                            val value = (dragStartBrightness + delta / 100f).coerceIn(0.01f, 1f)
                            applyBrightness(value)
                            showHud(GestureHud.Brightness((value * 100f).roundToInt()))
                        }
                        null -> Unit
                    }
                },
                onDragEnd = { cancelled ->
                    when (dragMode) {
                        DragMode.SEEK -> if (!cancelled && !state.live && state.durationMs > 0L) {
                            viewModel.seekTo(dragSeekTarget)
                        }
                        DragMode.VOLUME -> viewModel.commitVolume()
                        else -> Unit
                    }
                    dragMode = null
                },
            ),
        )

        if (state.error != null) {
            PlaybackErrorOverlay(
                message = state.error ?: "",
                onRetry = viewModel::retry,
                onBack = onBack,
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            if (state.buffering) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 3.dp,
                    modifier = Modifier.align(Alignment.Center).size(46.dp),
                )
            } else if (controlsVisible) {
                IconButton(
                    onClick = {
                        viewModel.togglePlay()
                        controlsVisible = true
                    },
                    modifier = Modifier.align(Alignment.Center).size(76.dp)
                        .background(Color.Black.copy(alpha = 0.45f), CircleShape),
                ) {
                    Icon(
                        imageVector = when {
                            state.ended -> Icons.Filled.Replay
                            state.isPlaying -> Icons.Filled.Pause
                            else -> Icons.Filled.PlayArrow
                        },
                        contentDescription = if (state.isPlaying) "Pause" else "Abspielen",
                        tint = Color.White,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }
        }

        if (controlsVisible && state.error == null) {
            PlayerTopBar(
                state = state,
                onBack = onBack,
                modifier = Modifier.align(Alignment.TopStart),
            )
            PlayerBottomBar(
                state = state,
                scrubMs = scrubMs,
                onScrub = { scrubMs = it },
                onScrubFinished = {
                    val target = scrubMs
                    scrubMs = null
                    if (target != null) viewModel.seekTo(target)
                    controlsVisible = true
                },
                onSeekBy = { delta ->
                    viewModel.seekBy(delta)
                    controlsVisible = true
                },
                onInteract = {
                    controlsVisible = true
                    scrubMs = null
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        if (state.resumeNotice != null) {
            ResumeNotice(
                text = state.resumeNotice ?: "",
                modifier = Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(top = 76.dp),
            )
        }

        hud?.let { currentHud ->
            GestureHudPill(
                hud = currentHud,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun PlayerSurface(player: androidx.media3.common.Player, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            PlayerView(context).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                setShutterBackgroundColor(android.graphics.Color.BLACK)
            }
        },
        update = { view ->
            view.player = player
        },
        onRelease = { view ->
            view.player = null
        },
    )
}

@Composable
private fun PlayerTopBar(
    state: PlayerUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent),
                ),
            )
            .safeDrawingPadding()
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Zurück",
                    tint = Color.White,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = state.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.76f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (state.live) {
                LiveBadge(modifier = Modifier.padding(end = 10.dp))
            }
        }
    }
}

@Composable
private fun PlayerBottomBar(
    state: PlayerUiState,
    scrubMs: Long?,
    onScrub: (Long) -> Unit,
    onScrubFinished: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onInteract: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f)),
                ),
            )
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (!state.live) {
                val duration = state.durationMs.coerceAtLeast(1L)
                val shownPosition = (scrubMs ?: state.positionMs).coerceIn(0L, duration)
                Slider(
                    value = shownPosition.toFloat(),
                    onValueChange = {
                        onInteract()
                        onScrub(it.toLong().coerceIn(0L, duration))
                    },
                    onValueChangeFinished = onScrubFinished,
                    valueRange = 0f..duration.toFloat(),
                    enabled = state.durationMs > 0L,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.30f),
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatDuration(shownPosition),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                    Text(
                        text = formatDuration(state.durationMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LiveBadge()
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (state.isPlaying) "Live-Stream" else "Live-Stream pausiert",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { onSeekBy(-10_000L) },
                    enabled = !state.live && state.durationMs > 0L,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Replay10,
                        contentDescription = "10 Sekunden zurück",
                        tint = if (!state.live && state.durationMs > 0L) Color.White else Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(34.dp),
                    )
                }
                IconButton(
                    onClick = { onSeekBy(30_000L) },
                    enabled = !state.live && state.durationMs > 0L,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Forward30,
                        contentDescription = "30 Sekunden vor",
                        tint = if (!state.live && state.durationMs > 0L) Color.White else Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = "LIVE",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
private fun ResumeNotice(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.74f),
        contentColor = Color.White,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun GestureHudPill(hud: GestureHud, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.width(230.dp),
        shape = RoundedCornerShape(18.dp),
        color = Color.Black.copy(alpha = 0.84f),
        contentColor = Color.White,
        tonalElevation = 0.dp,
        shadowElevation = 6.dp,
    ) {
        when (hud) {
            is GestureHud.Seek -> HudContent(
                icon = if (hud.deltaMs >= 0L) Icons.Filled.FastForward else Icons.Filled.FastRewind,
                title = seekDeltaLabel(hud.deltaMs),
                subtitle = "Springe zu ${formatDuration(hud.targetMs)}",
                progress = null,
            )
            is GestureHud.Volume -> HudContent(
                icon = if (hud.percent == 0) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                title = "Lautstärke ${hud.percent} %",
                subtitle = if (hud.percent > 100) {
                    "Verstärkung +${hud.percent - 100} % · Soft-Limiter"
                } else {
                    "Ton"
                },
                progress = hud.percent / PlayerViewModel.MAX_VOLUME_PERCENT.toFloat(),
            )
            is GestureHud.Brightness -> HudContent(
                icon = if (hud.percent >= 50) Icons.Filled.BrightnessHigh else Icons.Filled.BrightnessLow,
                title = "Helligkeit ${hud.percent} %",
                subtitle = "Bildschirmhelligkeit",
                progress = hud.percent / 100f,
            )
        }
    }
}

@Composable
private fun HudContent(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    progress: Float?,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.76f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (progress != null) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.24f),
            )
        }
    }
}

@Composable
private fun PlaybackErrorOverlay(
    message: String,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.padding(24.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Wiedergabe nicht möglich",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row {
                TextButton(onClick = onRetry) { Text("Erneut versuchen") }
                TextButton(onClick = onBack) { Text("Zurück") }
            }
        }
    }
}

private fun seekDeltaLabel(deltaMs: Long): String {
    val magnitude = formatDuration(abs(deltaMs))
    return if (deltaMs >= 0L) "+$magnitude" else "−$magnitude"
}

private fun initialBrightness(activity: Activity?): Float {
    val current = activity?.window?.attributes?.screenBrightness ?: -1f
    if (current >= 0f) return current.coerceIn(0.01f, 1f)
    val system = runCatching {
        Settings.System.getInt(activity?.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
    }.getOrDefault(128)
    return (system / 255f).coerceIn(0.05f, 1f)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
