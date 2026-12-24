package com.gymledger.app.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface as AndroidSurface
import android.view.TextureView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.gymledger.app.data.media.ExerciseVideoCache
import com.gymledger.app.data.media.ExerciseVideoCatalog
import com.gymledger.app.domain.model.Exercise
import com.gymledger.app.domain.model.ExerciseCategory
import com.gymledger.app.ui.theme.LocalGymColors
import com.gymledger.app.ui.theme.MonoLabelStyle
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class MovementPattern(val phaseDown: String, val phaseUp: String) {
    BENCH_PRESS("Lower bar smoothly to chest", "Press upward to lockout"),
    SQUAT("Hinge hips & knees down", "Drive evenly through midfoot"),
    DEADLIFT_HINGE("Hinge hips back, flat spine", "Drive hips tall & squeeze glutes"),
    OVERHEAD_PRESS("Lower with control to shoulders", "Press straight overhead"),
    ROW_PULL("Extend arms for full stretch", "Pull elbows back to ribs"),
    PULLDOWN_PULLUP("Control upward to full hang", "Drive elbows down to chest"),
    BICEP_CURL("Lower slowly, elbows pinned", "Curl up squeezing biceps"),
    TRICEP_EXT("Bend elbows under control", "Extend smoothly to lockout"),
    LATERAL_RAISE("Lower slowly over 2 sec", "Raise arms to shoulder level"),
    LUNGE_SPLIT("Lower back knee softly", "Drive up through front foot"),
    HIP_THRUST("Lower hips with control", "Drive hips up & squeeze glutes"),
    CORE_PLANK("Hold straight neutral line", "Brace core & breathe steadily"),
    CORE_CRUNCH("Lower shoulders softly", "Curl ribs smoothly to pelvis"),
    CARDIO_RUN_ROW("Maintain smooth cadence", "Steady rhythmic breathing")
}

fun resolveMovementPattern(exercise: Exercise): MovementPattern {
    val n = exercise.name.lowercase()
    return when {
        "bench" in n || "chest press" in n || "push-up" in n || "push up" in n || "fly" in n || "pec deck" in n || "crossover" in n -> MovementPattern.BENCH_PRESS
        "hip thrust" in n || "glute bridge" in n || "kickback" in n && exercise.category == ExerciseCategory.GLUTES -> MovementPattern.HIP_THRUST
        "deadlift" in n || "rdl" in n || "romanian" in n || "swing" in n -> MovementPattern.DEADLIFT_HINGE
        "lunge" in n || "split squat" in n || "step-up" in n -> MovementPattern.LUNGE_SPLIT
        "squat" in n || "leg press" in n || "leg extension" in n || "calf" in n -> MovementPattern.SQUAT
        "pulldown" in n || "pull-up" in n || "chin-up" in n -> MovementPattern.PULLDOWN_PULLUP
        "row" in n || "face pull" in n || "pull-apart" in n || "shrug" in n -> MovementPattern.ROW_PULL
        "lateral raise" in n || "front raise" in n || "abduction" in n || "lateral walk" in n -> MovementPattern.LATERAL_RAISE
        "overhead" in n || "shoulder press" in n || "arnold" in n || "thruster" in n || "clean and press" in n -> MovementPattern.OVERHEAD_PRESS
        "curl" in n && exercise.category == ExerciseCategory.BICEPS -> MovementPattern.BICEP_CURL
        "tricep" in n || "skull" in n || "dip" in n || "kickback" in n -> MovementPattern.TRICEP_EXT
        "plank" in n || "pallof" in n || "farmer" in n || "dead bug" in n -> MovementPattern.CORE_PLANK
        "crunch" in n || "leg raise" in n || "rollout" in n || "twist" in n -> MovementPattern.CORE_CRUNCH
        exercise.category == ExerciseCategory.CARDIO || "run" in n || "bike" in n || "elliptical" in n || "stair" in n || "rope" in n || "burpee" in n || "climber" in n -> MovementPattern.CARDIO_RUN_ROW
        exercise.category == ExerciseCategory.CHEST -> MovementPattern.BENCH_PRESS
        exercise.category == ExerciseCategory.BACK -> MovementPattern.ROW_PULL
        exercise.category == ExerciseCategory.SHOULDERS -> MovementPattern.OVERHEAD_PRESS
        exercise.category == ExerciseCategory.BICEPS -> MovementPattern.BICEP_CURL
        exercise.category == ExerciseCategory.TRICEPS -> MovementPattern.TRICEP_EXT
        exercise.category == ExerciseCategory.LEGS -> MovementPattern.SQUAT
        exercise.category == ExerciseCategory.GLUTES -> MovementPattern.HIP_THRUST
        exercise.category == ExerciseCategory.CORE -> MovementPattern.CORE_PLANK
        else -> MovementPattern.SQUAT
    }
}

fun categoryAccentColor(category: ExerciseCategory): Color = when (category) {
    ExerciseCategory.CHEST -> Color(0xFF38BDF8)
    ExerciseCategory.BACK -> Color(0xFF34D399)
    ExerciseCategory.SHOULDERS -> Color(0xFFA78BFA)
    ExerciseCategory.BICEPS -> Color(0xFFFB7185)
    ExerciseCategory.TRICEPS -> Color(0xFFF472B6)
    ExerciseCategory.LEGS -> Color(0xFFFB923C)
    ExerciseCategory.GLUTES -> Color(0xFFF59E0B)
    ExerciseCategory.CORE -> Color(0xFF2DD4BF)
    ExerciseCategory.FULL_BODY -> Color(0xFFFACC15)
    ExerciseCategory.CARDIO -> Color(0xFF60A5FA)
}

/**
 * Compact 64x64dp animated/static pose thumbnail with VID (real MP4 mapped) or DEMO (placeholder) badge.
 */
@Composable
fun ExerciseMotionThumbnail(
    exercise: Exercise,
    modifier: Modifier = Modifier
) {
    val pattern = remember(exercise.id, exercise.name, exercise.category) { resolveMovementPattern(exercise) }
    val accent = categoryAccentColor(exercise.category)
    val studioBg = LocalGymColors.current.demoStudioBg
    val hasRealVideo = remember(exercise.id) { ExerciseVideoCatalog.hasVideo(exercise.id) }

    Box(
        modifier = modifier
            .size(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.24f), studioBg)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            drawMovementPose(pattern = pattern, t = 0.35f, bodyColor = Color.White.copy(alpha = 0.92f), accent = accent, compact = true)
        }
        Surface(
            color = if (hasRealVideo) accent.copy(alpha = 0.95f) else Color.White.copy(alpha = 0.85f),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(9.dp)
                )
                Text(
                    text = if (hasRealVideo) "VID" else "DEMO",
                    color = Color.Black,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 9.sp
                )
            }
        }
    }
}

private enum class VideoLoadState {
    NO_VIDEO_PLACEHOLDER,
    LOADING,
    READY_CACHED,
    UNAVAILABLE_OFFLINE
}

/**
 * Full 16:10 interactive Exercise Demonstration Player:
 * - Plays real cached CC0 H.264 MP4 loops for the 69 mapped exercises via native TextureView + MediaPlayer.
 * - Falls back seamlessly to the smooth 60fps vector silhouette placeholder while loading, offline, or for the 41 unmapped exercises.
 */
@Composable
fun ExerciseMotionDemoPlayer(
    exercise: Exercise,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val pattern = remember(exercise.id, exercise.name, exercise.category) { resolveMovementPattern(exercise) }
    val accent = categoryAccentColor(exercise.category)
    val gymColors = LocalGymColors.current
    val mappedFileName = remember(exercise.id) { ExerciseVideoCatalog.videoFileFor(exercise.id) }

    var isPlaying by remember(exercise.id) { mutableStateOf(true) }
    var slowMotion by remember(exercise.id) { mutableStateOf(false) }
    var videoFile by remember(exercise.id) {
        mutableStateOf(mappedFileName?.let { ExerciseVideoCache.getCachedFile(context, it) })
    }
    var loadState by remember(exercise.id) {
        mutableStateOf(
            when {
                mappedFileName == null -> VideoLoadState.NO_VIDEO_PLACEHOLDER
                videoFile != null -> VideoLoadState.READY_CACHED
                else -> VideoLoadState.LOADING
            }
        )
    }
    var videoProgress by remember(exercise.id) { mutableFloatStateOf(0f) }

    LaunchedEffect(exercise.id, mappedFileName) {
        if (mappedFileName == null) {
            videoFile = null
            loadState = VideoLoadState.NO_VIDEO_PLACEHOLDER
            return@LaunchedEffect
        }
        val cached = ExerciseVideoCache.getCachedFile(context, mappedFileName)
        if (cached != null) {
            videoFile = cached
            loadState = VideoLoadState.READY_CACHED
            return@LaunchedEffect
        }
        loadState = VideoLoadState.LOADING
        val downloaded = ExerciseVideoCache.getOrDownload(context, mappedFileName)
        if (downloaded != null) {
            videoFile = downloaded
            loadState = VideoLoadState.READY_CACHED
        } else {
            videoFile = null
            loadState = VideoLoadState.UNAVAILABLE_OFFLINE
        }
    }

    val durationMs = if (slowMotion) 3600 else 1800
    val infiniteTransition = rememberInfiniteTransition(label = "exercise_demo")
    val animT by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pose_t"
    )
    val scrubberT by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs * 2, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scrubber_t"
    )

    val effectiveT = if (isPlaying) animT else 0.45f
    val phaseLabel = if (effectiveT < 0.5f) pattern.phaseDown else pattern.phaseUp
    val showingRealVideo = videoFile != null && loadState == VideoLoadState.READY_CACHED

    val sourceBadgeText = when (loadState) {
        VideoLoadState.READY_CACHED -> "HD VIDEO • CACHED OFFLINE"
        VideoLoadState.LOADING -> "LOADING HD VIDEO…"
        VideoLoadState.UNAVAILABLE_OFFLINE -> "OFFLINE DEMO • VIDEO READY ONLINE"
        VideoLoadState.NO_VIDEO_PLACEHOLDER -> "PLACEHOLDER DEMO • NO VIDEO"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("exercise_demo_player"),
        shape = RoundedCornerShape(20.dp),
        color = gymColors.demoStudioBg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clickable { isPlaying = !isPlaying }
            ) {
                if (showingRealVideo && videoFile != null) {
                    LocalMp4VideoView(
                        videoFile = videoFile!!,
                        isPlaying = isPlaying,
                        slowMotion = slowMotion,
                        onProgress = { videoProgress = it },
                        onPlaybackError = {
                            videoFile = null
                            loadState = VideoLoadState.UNAVAILABLE_OFFLINE
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Studio grid lines
                        val gridStep = 28.dp.toPx()
                        var x = 0f
                        while (x <= size.width) {
                            drawLine(gymColors.demoStudioGrid, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                            x += gridStep
                        }
                        var y = 0f
                        while (y <= size.height) {
                            drawLine(gymColors.demoStudioGrid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                            y += gridStep
                        }
                        // Subtle spotlight behind athlete
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.20f), Color.Transparent),
                                center = Offset(size.width / 2f, size.height * 0.52f),
                                radius = size.minDimension * 0.55f
                            ),
                            center = Offset(size.width / 2f, size.height * 0.52f),
                            radius = size.minDimension * 0.55f
                        )
                        // Floor line
                        drawLine(
                            color = accent.copy(alpha = 0.45f),
                            start = Offset(size.width * 0.14f, size.height * 0.80f),
                            end = Offset(size.width * 0.86f, size.height * 0.80f),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                        // Animated athletic silhouette + equipment
                        drawMovementPose(
                            pattern = pattern,
                            t = effectiveT,
                            bodyColor = Color(0xFFF8FAFC),
                            accent = accent,
                            compact = false
                        )
                    }
                }

                // Top-left source badge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = null,
                            tint = if (showingRealVideo) gymColors.completedSetAccent else accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = sourceBadgeText,
                            style = MonoLabelStyle.copy(fontSize = 9.sp, letterSpacing = 0.5.sp),
                            color = Color.White,
                            modifier = Modifier.testTag("demo_source_badge")
                        )
                    }
                }

                // Top-right speed pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (slowMotion) accent else Color.Black.copy(alpha = 0.62f),
                    border = BorderStroke(1.dp, if (slowMotion) accent else Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clickable { slowMotion = !slowMotion }
                        .testTag("demo_speed_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SlowMotionVideo,
                            contentDescription = "Toggle slow motion",
                            tint = if (slowMotion) Color.Black else Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (slowMotion) "0.5×" else "1×",
                            style = MonoLabelStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (slowMotion) Color.Black else Color.White
                        )
                    }
                }

                // Live phase instruction pill (always shown for animated placeholder; shown when paused on real video)
                if (!showingRealVideo || !isPlaying) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                    ) {
                        Text(
                            text = if (isPlaying) phaseLabel else "Paused — tap to resume",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Progress Scrubber
            LinearProgressIndicator(
                progress = {
                    when {
                        showingRealVideo -> videoProgress
                        isPlaying -> scrubberT
                        else -> 0.45f
                    }
                },
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = accent,
                trackColor = gymColors.demoStudioGrid
            )

            // Bottom control bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accent,
                        modifier = Modifier
                            .size(34.dp)
                            .clickable { isPlaying = !isPlaying }
                            .testTag("demo_play_pause_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause demo" else "Play demo",
                                tint = Color.Black,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (showingRealVideo) "Real Form Video (CC0)" else "Animated Form Placeholder",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        Text(
                            text = when (loadState) {
                                VideoLoadState.READY_CACHED -> "Cached on device • Works 100% offline"
                                VideoLoadState.LOADING -> "Caching HD clip locally for offline use…"
                                VideoLoadState.UNAVAILABLE_OFFLINE -> "Connect once to cache HD clip offline"
                                VideoLoadState.NO_VIDEO_PLACEHOLDER -> "No matching clip in repo • Offline guide"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                }
                Text(
                    text = if (isPlaying) "LOOP" else "PAUSED",
                    style = MonoLabelStyle.copy(fontSize = 10.sp),
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun LocalMp4VideoView(
    videoFile: File,
    isPlaying: Boolean,
    slowMotion: Boolean,
    onProgress: (Float) -> Unit,
    onPlaybackError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playerHolder = remember(videoFile.absolutePath) { mutableStateOf<MediaPlayer?>(null) }
    val isPreparedState = remember(videoFile.absolutePath) { mutableStateOf(false) }

    LaunchedEffect(playerHolder.value, isPreparedState.value, isPlaying) {
        val mp = playerHolder.value ?: return@LaunchedEffect
        if (!isPreparedState.value) return@LaunchedEffect
        runCatching {
            if (isPlaying && !mp.isPlaying) mp.start()
            else if (!isPlaying && mp.isPlaying) mp.pause()
        }
    }

    LaunchedEffect(playerHolder.value, isPreparedState.value, slowMotion, isPlaying) {
        val mp = playerHolder.value ?: return@LaunchedEffect
        if (!isPreparedState.value) return@LaunchedEffect
        runCatching {
            val speed = if (slowMotion) 0.5f else 1.0f
            val params = mp.playbackParams
            params.speed = speed
            mp.playbackParams = params
            if (!isPlaying && mp.isPlaying) mp.pause()
        }
    }

    LaunchedEffect(playerHolder.value, isPreparedState.value, isPlaying) {
        while (true) {
            val mp = playerHolder.value
            if (mp != null && isPreparedState.value) {
                runCatching {
                    val dur = mp.duration
                    if (dur > 0) onProgress((mp.currentPosition.toFloat() / dur.toFloat()).coerceIn(0f, 1f))
                }
            }
            delay(120L)
        }
    }

    DisposableEffect(videoFile.absolutePath) {
        onDispose {
            isPreparedState.value = false
            runCatching {
                playerHolder.value?.stop()
                playerHolder.value?.release()
            }
            playerHolder.value = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                val textureView = this
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    private var surface: AndroidSurface? = null

                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                        val s = AndroidSurface(st)
                        surface = s
                        isPreparedState.value = false
                        runCatching {
                            val mp = MediaPlayer().apply {
                                setDataSource(videoFile.absolutePath)
                                setSurface(s)
                                isLooping = true
                                setVolume(0f, 0f)
                                setOnPreparedListener { ready ->
                                    isPreparedState.value = true
                                    applyAspectFitTransform(textureView, ready.videoWidth, ready.videoHeight)
                                    if (isPlaying) ready.start()
                                    if (slowMotion) {
                                        runCatching {
                                            val p = ready.playbackParams
                                            p.speed = 0.5f
                                            ready.playbackParams = p
                                        }
                                    }
                                }
                                setOnVideoSizeChangedListener { _, vw, vh ->
                                    applyAspectFitTransform(textureView, vw, vh)
                                }
                                setOnErrorListener { _, _, _ ->
                                    isPreparedState.value = false
                                    onPlaybackError()
                                    true
                                }
                                prepareAsync()
                            }
                            playerHolder.value = mp
                        }.onFailure {
                            isPreparedState.value = false
                            onPlaybackError()
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                        playerHolder.value?.let { mp ->
                            if (isPreparedState.value) {
                                runCatching { applyAspectFitTransform(textureView, mp.videoWidth, mp.videoHeight) }
                            }
                        }
                    }

                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        isPreparedState.value = false
                        runCatching {
                            playerHolder.value?.stop()
                            playerHolder.value?.release()
                        }
                        playerHolder.value = null
                        surface?.release()
                        surface = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
            }
        }
    )
}

private fun applyAspectFitTransform(view: TextureView, videoWidth: Int, videoHeight: Int) {
    val viewW = view.width.toFloat()
    val viewH = view.height.toFloat()
    if (viewW <= 0f || viewH <= 0f || videoWidth <= 0 || videoHeight <= 0) return

    val videoAspect = videoWidth.toFloat() / videoHeight.toFloat()
    val viewAspect = viewW / viewH
    var scaleX = 1f
    var scaleY = 1f
    if (videoAspect > viewAspect) {
        scaleY = viewAspect / videoAspect
    } else {
        scaleX = videoAspect / viewAspect
    }
    val matrix = Matrix().apply {
        setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
    }
    view.setTransform(matrix)
}

private fun DrawScope.drawMovementPose(
    pattern: MovementPattern,
    t: Float,
    bodyColor: Color,
    accent: Color,
    compact: Boolean
) {
    val cx = size.width / 2f
    val floorY = size.height * (if (compact) 0.86f else 0.80f)
    val s = size.minDimension / (if (compact) 168f else 180f)
    val strokeW = (if (compact) 7.5f else 5.5f) * s
    val headR = (if (compact) 11.5f else 9.5f) * s
    val equipColor = accent

    fun joint(x: Float, y: Float) = Offset(cx + x * s, floorY - y * s)

    fun limb(a: Offset, b: Offset, c: Color = bodyColor, w: Float = strokeW) {
        drawLine(c, a, b, strokeWidth = w, cap = StrokeCap.Round)
    }

    fun plateBar(left: Offset, right: Offset) {
        drawLine(equipColor, left, right, strokeWidth = strokeW * 0.65f, cap = StrokeCap.Round)
        drawCircle(equipColor, radius = headR * 0.65f, center = left)
        drawCircle(equipColor, radius = headR * 0.65f, center = right)
    }

    when (pattern) {
        MovementPattern.BENCH_PRESS -> {
            val benchY = 34f
            // Bench
            limb(joint(-58f, benchY - 6f), joint(44f, benchY - 6f), Color.Gray.copy(alpha = 0.55f), strokeW * 1.1f)
            limb(joint(-42f, 0f), joint(-42f, benchY - 6f), Color.Gray.copy(alpha = 0.45f), strokeW * 0.7f)
            limb(joint(30f, 0f), joint(30f, benchY - 6f), Color.Gray.copy(alpha = 0.45f), strokeW * 0.7f)
            // Body lying flat
            val head = joint(-38f, benchY + 6f)
            val shoulder = joint(-22f, benchY + 2f)
            val hip = joint(26f, benchY + 2f)
            val knee = joint(48f, benchY + 2f)
            val foot = joint(52f, 4f)
            drawCircle(bodyColor, headR, head)
            limb(shoulder, hip)
            limb(hip, knee)
            limb(knee, foot)
            // Pressing bar vertically
            val barY = benchY + 20f + t * 44f
            val bar = joint(-16f, barY)
            limb(shoulder, joint(-12f, (benchY + barY) / 2f - 4f))
            limb(joint(-12f, (benchY + barY) / 2f - 4f), bar)
            plateBar(joint(-34f, barY), joint(2f, barY))
        }

        MovementPattern.SQUAT -> {
            val dip = t * 34f
            val ankle = joint(0f, 4f)
            val knee = joint(18f - t * 6f, 36f - dip * 0.35f)
            val hip = joint(-14f - t * 12f, 68f - dip)
            val shoulder = joint(-4f + t * 8f, 114f - dip * 0.85f)
            val head = joint(2f + t * 8f, 130f - dip * 0.85f)
            limb(ankle, knee)
            limb(knee, hip)
            limb(hip, shoulder)
            drawCircle(bodyColor, headR, head)
            // Bar on upper back
            plateBar(joint(-24f + t * 8f, 115f - dip * 0.85f), joint(18f + t * 8f, 115f - dip * 0.85f))
        }

        MovementPattern.DEADLIFT_HINGE -> {
            val hipAngle = t // 0 = bottom hinge, 1 = standing tall
            val ankle = joint(0f, 4f)
            val knee = joint(12f * (1f - hipAngle) + 4f * hipAngle, 34f + hipAngle * 6f)
            val hip = joint(-28f * (1f - hipAngle) - 2f * hipAngle, 52f + hipAngle * 22f)
            val shoulder = joint(26f * (1f - hipAngle), 72f + hipAngle * 46f)
            val head = joint(36f * (1f - hipAngle), 82f + hipAngle * 52f)
            val hand = joint(20f * (1f - hipAngle) + 6f * hipAngle, 22f + hipAngle * 44f)
            limb(ankle, knee)
            limb(knee, hip)
            limb(hip, shoulder)
            limb(shoulder, hand)
            drawCircle(bodyColor, headR, head)
            plateBar(joint(-8f + 16f * (1f - hipAngle), 22f + hipAngle * 44f), joint(34f * (1f - hipAngle) + 20f * hipAngle, 22f + hipAngle * 44f))
        }

        MovementPattern.OVERHEAD_PRESS -> {
            val ankle = joint(0f, 4f)
            val hip = joint(0f, 64f)
            val shoulder = joint(0f, 108f)
            val head = joint(0f, 124f)
            val barY = 104f + t * 44f
            limb(ankle, hip)
            limb(hip, shoulder)
            drawCircle(bodyColor, headR, head)
            limb(shoulder, joint(-18f, 98f + t * 28f))
            limb(joint(-18f, 98f + t * 28f), joint(-16f, barY))
            limb(shoulder, joint(18f, 98f + t * 28f))
            limb(joint(18f, 98f + t * 28f), joint(16f, barY))
            plateBar(joint(-34f, barY), joint(34f, barY))
        }

        MovementPattern.ROW_PULL -> {
            val ankle = joint(-10f, 4f)
            val hip = joint(-26f, 58f)
            val shoulder = joint(20f, 84f)
            val head = joint(34f, 92f)
            val elbow = joint(10f - t * 24f, 64f + t * 18f)
            val hand = joint(24f - t * 28f, 42f + t * 30f)
            limb(ankle, hip)
            limb(hip, shoulder)
            drawCircle(bodyColor, headR, head)
            limb(shoulder, elbow)
            limb(elbow, hand)
            drawCircle(equipColor, headR * 0.72f, hand)
        }

        MovementPattern.PULLDOWN_PULLUP -> {
            // Pull-up bar overhead
            limb(joint(-42f, 146f), joint(42f, 146f), Color.Gray.copy(alpha = 0.6f), strokeW * 0.9f)
            val lift = t * 32f
            val hip = joint(0f, 50f + lift)
            val shoulder = joint(0f, 92f + lift)
            val head = joint(0f, 108f + lift)
            limb(joint(-8f, 14f + lift), hip)
            limb(joint(8f, 14f + lift), hip)
            limb(hip, shoulder)
            drawCircle(bodyColor, headR, head)
            limb(shoulder, joint(-22f, 120f + lift * 0.4f))
            limb(joint(-22f, 120f + lift * 0.4f), joint(-20f, 146f))
            limb(shoulder, joint(22f, 120f + lift * 0.4f))
            limb(joint(22f, 120f + lift * 0.4f), joint(20f, 146f))
            drawCircle(equipColor, headR * 0.45f, joint(-20f, 146f))
            drawCircle(equipColor, headR * 0.45f, joint(20f, 146f))
        }

        MovementPattern.BICEP_CURL -> {
            val ankle = joint(0f, 4f)
            val hip = joint(0f, 64f)
            val shoulder = joint(0f, 108f)
            val head = joint(0f, 124f)
            val elbow = joint(4f, 76f)
            val angle = (-PI / 2.2 + t * PI * 0.78).toFloat()
            val hand = Offset(elbow.x + cos(angle) * 28f * s, elbow.y - sin(angle) * 28f * s)
            limb(ankle, hip)
            limb(hip, shoulder)
            drawCircle(bodyColor, headR, head)
            limb(shoulder, elbow)
            limb(elbow, hand)
            drawCircle(equipColor, headR * 0.65f, hand)
        }

        MovementPattern.TRICEP_EXT -> {
            val ankle = joint(-8f, 4f)
            val hip = joint(-8f, 62f)
            val shoulder = joint(-4f, 106f)
            val head = joint(-2f, 122f)
            val elbow = joint(12f, 82f)
            val angle = (0.35f - t * 1.65f)
            val hand = Offset(elbow.x + cos(angle) * 26f * s, elbow.y - sin(angle) * 26f * s)
            // Cable overhead
            drawLine(equipColor.copy(alpha = 0.6f), joint(36f, 146f), hand, strokeWidth = 2.5f * s)
            limb(ankle, hip)
            limb(hip, shoulder)
            drawCircle(bodyColor, headR, head)
            limb(shoulder, elbow)
            limb(elbow, hand)
            drawCircle(equipColor, headR * 0.55f, hand)
        }

        MovementPattern.LATERAL_RAISE -> {
            val ankle = joint(0f, 4f)
            val hip = joint(0f, 62f)
            val shoulder = joint(0f, 106f)
            val head = joint(0f, 122f)
            val armSpread = 12f + t * 38f
            val armY = 66f + t * 40f
            limb(ankle, hip)
            limb(hip, shoulder)
            drawCircle(bodyColor, headR, head)
            val leftHand = joint(-armSpread, armY)
            val rightHand = joint(armSpread, armY)
            limb(shoulder, leftHand)
            limb(shoulder, rightHand)
            drawCircle(equipColor, headR * 0.58f, leftHand)
            drawCircle(equipColor, headR * 0.58f, rightHand)
        }

        MovementPattern.LUNGE_SPLIT -> {
            val drop = t * 24f
            val frontFoot = joint(26f, 4f)
            val frontKnee = joint(24f, 36f - drop * 0.2f)
            val backFoot = joint(-32f, 4f)
            val backKnee = joint(-20f, 30f - drop)
            val hip = joint(-2f, 64f - drop * 0.6f)
            val shoulder = joint(0f, 106f - drop * 0.6f)
            val head = joint(2f, 122f - drop * 0.6f)
            limb(frontFoot, frontKnee)
            limb(frontKnee, hip)
            limb(backFoot, backKnee)
            limb(backKnee, hip)
            limb(hip, shoulder)
            drawCircle(bodyColor, headR, head)
            drawCircle(equipColor, headR * 0.58f, joint(-6f, 66f - drop * 0.6f))
        }

        MovementPattern.HIP_THRUST -> {
            limb(joint(-54f, 32f), joint(-24f, 32f), Color.Gray.copy(alpha = 0.55f), strokeW * 1.1f)
            val lift = t * 26f
            val shoulder = joint(-28f, 36f)
            val head = joint(-42f, 44f)
            val hip = joint(4f, 18f + lift)
            val knee = joint(34f, 40f)
            val foot = joint(36f, 4f)
            drawCircle(bodyColor, headR, head)
            limb(shoulder, hip)
            limb(hip, knee)
            limb(knee, foot)
            drawCircle(equipColor, headR * 0.85f, hip)
        }

        MovementPattern.CORE_PLANK -> {
            val pulse = sin(t * PI).toFloat() * 3f
            val toes = joint(-44f, 6f)
            val hip = joint(-4f, 32f + pulse)
            val shoulder = joint(32f, 36f)
            val elbow = joint(32f, 8f)
            val hand = joint(46f, 6f)
            val head = joint(44f, 44f)
            limb(toes, hip)
            limb(hip, shoulder)
            limb(shoulder, elbow)
            limb(elbow, hand)
            drawCircle(bodyColor, headR, head)
            drawLine(equipColor, joint(-46f, 2f), joint(52f, 2f), strokeWidth = 2.5f * s)
        }

        MovementPattern.CORE_CRUNCH -> {
            val curl = t * 26f
            val foot = joint(44f, 4f)
            val knee = joint(26f, 32f)
            val hip = joint(0f, 8f)
            val shoulder = joint(-32f + curl * 0.55f, 10f + curl)
            val head = joint(-42f + curl * 0.6f, 18f + curl * 1.1f)
            limb(foot, knee)
            limb(knee, hip)
            limb(hip, shoulder)
            drawCircle(bodyColor, headR, head)
            drawLine(equipColor, joint(-50f, 2f), joint(52f, 2f), strokeWidth = 2.5f * s)
        }

        MovementPattern.CARDIO_RUN_ROW -> {
            val stride = (t - 0.5f) * 2f
            val hip = joint(0f, 64f + (1f - kotlin.math.abs(stride)) * 5f)
            val shoulder = joint(10f, 106f + (1f - kotlin.math.abs(stride)) * 5f)
            val head = joint(14f, 122f + (1f - kotlin.math.abs(stride)) * 5f)
            limb(hip, joint(stride * 28f, 34f))
            limb(joint(stride * 28f, 34f), joint(stride * 34f - 6f, 6f))
            limb(hip, joint(-stride * 28f, 34f))
            limb(joint(-stride * 28f, 34f), joint(-stride * 34f - 6f, 6f))
            limb(hip, shoulder)
            limb(shoulder, joint(10f - stride * 24f, 86f))
            limb(shoulder, joint(10f + stride * 24f, 86f))
            drawCircle(bodyColor, headR, head)
            drawLine(equipColor, joint(-42f, 2f), joint(42f, 2f), strokeWidth = 3f * s, cap = StrokeCap.Round)
        }
    }
}
