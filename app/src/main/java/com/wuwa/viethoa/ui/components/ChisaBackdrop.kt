package com.wuwa.viethoa.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.provider.Settings
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.wuwa.viethoa.R
import com.wuwa.viethoa.ui.theme.DarkBackground
import com.wuwa.viethoa.ui.theme.TopScrimMid
import com.wuwa.viethoa.ui.theme.TopScrimStart

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    fun readScale(): Boolean = try {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    } catch (_: Exception) {
        false
    }

    var reduceMotion by remember(context) { mutableStateOf(readScale()) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reduceMotion = readScale()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return reduceMotion
}

@Composable
fun ChisaBackdrop(
    modifier: Modifier = Modifier,
    showParticles: Boolean
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_character),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center
        )

        // Brand signature looping video (kept enabled per .unslop-anything/chart.md)
        LoopingVideoBackground(modifier = Modifier.fillMaxSize())

        // Top scrim guarantees header text contrast over bright sakura frames
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            TopScrimStart,
                            TopScrimMid,
                            Color.Transparent
                        )
                    )
                )
        )

        // Bottom subtle grounding scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x66080A0F)
                        )
                    )
                )
        )

        if (showParticles) {
            CyberParticlesMotion(modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun CyberParticlesMotion(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "particles")
    val animY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "particleY"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val p1Y = h - ((animY * h) % h)
        val p2Y = h - (((animY + 0.35f) * h) % h)
        val p3Y = h - (((animY + 0.7f) * h) % h)

        drawCircle(
            color = Color(0x8800F5D4),
            radius = 3.dp.toPx(),
            center = Offset(w * 0.25f, p1Y)
        )
        drawCircle(
            color = Color(0x88FFC107),
            radius = 2.5.dp.toPx(),
            center = Offset(w * 0.75f, p2Y)
        )
        drawCircle(
            color = Color(0x5500F5D4),
            radius = 2.dp.toPx(),
            center = Offset(w * 0.5f, p3Y)
        )
    }
}

@Composable
private fun LoopingVideoBackground(modifier: Modifier = Modifier) {
    if (LocalInspectionMode.current) return
    val lifecycleOwner = LocalLifecycleOwner.current

    val mediaPlayer = remember {
        MediaPlayer().apply {
            isLooping = true
            setVolume(1f, 1f)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    if (mediaPlayer.isPlaying) mediaPlayer.pause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    try {
                        mediaPlayer.start()
                    } catch (_: Exception) {
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            try {
                if (mediaPlayer.isPlaying) mediaPlayer.stop()
                mediaPlayer.release()
            } catch (_: Exception) {
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                var surfaceObj: Surface? = null
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        try {
                            mediaPlayer.reset()
                            surfaceObj?.release()
                            val s = Surface(surface)
                            surfaceObj = s
                            mediaPlayer.setSurface(s)
                            val afd = ctx.resources.openRawResourceFd(R.raw.bg_video)
                            if (afd != null) {
                                mediaPlayer.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                afd.close()
                                mediaPlayer.isLooping = true
                                mediaPlayer.setVolume(1f, 1f)
                                mediaPlayer.prepareAsync()
                                mediaPlayer.setOnPreparedListener { mp ->
                                    adjustVideoAspectRatio(this@apply, mp.videoWidth, mp.videoHeight, width, height)
                                    if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                                        mp.start()
                                    }
                                }
                            }
                        } catch (_: Exception) {
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                        if (mediaPlayer.videoWidth > 0 && mediaPlayer.videoHeight > 0) {
                            adjustVideoAspectRatio(this@apply, mediaPlayer.videoWidth, mediaPlayer.videoHeight, width, height)
                        }
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        try {
                            if (mediaPlayer.isPlaying) mediaPlayer.pause()
                            mediaPlayer.setSurface(null)
                            surfaceObj?.release()
                            surfaceObj = null
                        } catch (_: Exception) {
                        }
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                }
            }
        }
    )
}

private fun adjustVideoAspectRatio(
    textureView: TextureView,
    videoWidth: Int,
    videoHeight: Int,
    viewWidth: Int,
    viewHeight: Int
) {
    if (videoWidth <= 0 || videoHeight <= 0 || viewWidth <= 0 || viewHeight <= 0) return

    val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
    val viewRatio = viewWidth.toFloat() / viewHeight.toFloat()
    val matrix = Matrix()

    if (viewRatio < videoRatio) {
        val scaleX = (viewHeight * videoRatio) / viewWidth
        val dx = (viewWidth / 2f) - (0.5f * viewWidth * scaleX)
        matrix.postScale(scaleX, 1.0f)
        matrix.postTranslate(dx, 0f)
    } else {
        val scaleY = (viewWidth / videoRatio) / viewHeight
        val dy = (viewHeight / 2f) - (viewHeight * scaleY / 2f)
        matrix.postScale(1.0f, scaleY)
        matrix.postTranslate(0f, dy)
    }

    textureView.setTransform(matrix)
}
