package com.sushma.auraanalyzer.ui.scan.camera

import android.Manifest
import android.graphics.Bitmap
import android.util.Size
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import com.sushma.auraanalyzer.data.model.AuraVerdict
import com.sushma.auraanalyzer.ui.common.Pill
import com.sushma.auraanalyzer.ui.common.color
import com.sushma.auraanalyzer.ui.common.label
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sushma.auraanalyzer.R
import com.sushma.auraanalyzer.data.model.MeasureKey
import com.sushma.auraanalyzer.sensors.FaceFrame
import com.sushma.auraanalyzer.sensors.FaceFrameAnalyzer
import com.sushma.auraanalyzer.ui.common.AppearIn
import com.sushma.auraanalyzer.ui.common.CosmicBackground
import com.sushma.auraanalyzer.ui.common.GlassCard
import com.sushma.auraanalyzer.ui.common.GradientButton
import com.sushma.auraanalyzer.ui.common.LiveChip
import com.sushma.auraanalyzer.ui.common.ScreenTopBar
import com.sushma.auraanalyzer.ui.common.SectionTitle
import com.sushma.auraanalyzer.ui.common.appViewModel
import com.sushma.auraanalyzer.ui.common.info
import com.sushma.auraanalyzer.ui.theme.AuraColors
import java.util.concurrent.Executors

@Composable
fun CameraScanScreen(onBack: () -> Unit, onFinished: (String) -> Unit) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.CAMERA) }

    CosmicBackground {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            ScreenTopBar(stringResource(R.string.mode_camera), onBack)
            if (granted) {
                CameraScanContent(onFinished)
            } else {
                PermissionCard { launcher.launch(Manifest.permission.CAMERA) }
            }
        }
    }
}

@Composable
private fun PermissionCard(onRequest: () -> Unit) {
    AppearIn {
        GlassCard(Modifier.fillMaxWidth().padding(20.dp)) {
            Icon(Icons.Rounded.CameraAlt, null, tint = AuraColors.Cyan, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.camera_permission_title), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.camera_permission_body), style = MaterialTheme.typography.bodyMedium, color = AuraColors.TextSecondary)
            Spacer(Modifier.height(16.dp))
            GradientButton(stringResource(R.string.camera_permission_button), onRequest, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun CameraScanContent(onFinished: (String) -> Unit) {
    val vm = appViewModel { CameraScanViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val halo by vm.halo.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    val live = state.liveAura
    val verdict = live?.verdict ?: AuraVerdict.BALANCED
    val primary by animateColorAsState(live?.primary?.color ?: AuraColors.Primary, tween(900), label = "primary")
    val secondary by animateColorAsState(live?.secondary?.color ?: AuraColors.Cyan, tween(900), label = "secondary")
    val mirror = state.useFrontCamera

    fun captureAuraPhoto(): Bitmap? = previewView.bitmap?.let { frame ->
        AuraPhoto.composite(context, frame, halo, mirror, primary, secondary, verdict, live?.positiveEnergy ?: 50)
    }

    LaunchedEffect(state.resultId) { state.resultId?.let(onFinished) }
    // When the scan completes, keep an aura photo with this person's history entry.
    LaunchedEffect(state.phase) {
        if (state.phase == CameraPhase.CAPTURING) {
            val photo = captureAuraPhoto()
            val path = photo?.let { withContext(Dispatchers.IO) { AuraPhoto.saveForHistory(context, it) } }
            vm.finishWithPhoto(path)
        }
    }

    val savedMsg = stringResource(R.string.photo_saved)
    val failedMsg = stringResource(R.string.photo_failed)

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val shape = RoundedCornerShape(28.dp)
            Box(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(shape)
                    .border(2.dp, Brush.linearGradient(listOf(primary, secondary)), shape)
            ) {
                CameraPreview(previewView, state.useFrontCamera, vm::onFrame, Modifier.fillMaxSize())
                val outerImg = remember(halo) { halo?.outer?.asImageBitmap() }
                val innerImg = remember(halo) { halo?.inner?.asImageBitmap() }
                AuraGlowOverlay(outerImg, innerImg, mirror, primary, secondary, verdict, Modifier.fillMaxSize())

                // Live aura label
                Row(
                    Modifier.align(Alignment.TopStart).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Pill(
                        if (live != null) "${stringResource(R.string.camera_live_aura)} · ${stringResource(verdict.label)}"
                        else stringResource(R.string.camera_live_aura),
                        if (live != null) verdict.color else AuraColors.TextSecondary,
                    )
                }
                IconButton(
                    onClick = vm::flipCamera,
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                ) {
                    Icon(Icons.Rounded.Cameraswitch, stringResource(R.string.camera_flip), tint = AuraColors.TextPrimary)
                }

                // Bottom status + progress
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(AuraColors.Transparent, AuraColors.Scrim)))
                        .padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedContent(state.phase, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "status", modifier = Modifier.weight(1f)) { phase ->
                            Text(
                                stringResource(
                                    when (phase) {
                                        CameraPhase.LOOKING -> R.string.camera_looking
                                        CameraPhase.SCANNING -> R.string.camera_scanning
                                        CameraPhase.LOST -> R.string.camera_lost
                                        CameraPhase.CAPTURING, CameraPhase.SAVING, CameraPhase.DONE -> R.string.scan_saving
                                    }
                                ),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        CaptureButton(listOf(primary, secondary)) {
                            scope.launch {
                                val photo = captureAuraPhoto()
                                val ok = photo != null && withContext(Dispatchers.IO) { AuraPhoto.saveToGallery(context, photo) }
                                snackbar.showSnackbar(if (ok) savedMsg else failedMsg)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    GradientProgressBar(state.progress, listOf(primary, secondary))
                }
            }

            Spacer(Modifier.height(18.dp))
            val percent = stringResource(R.string.unit_percent)
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                SectionTitle(stringResource(R.string.scan_live_readings))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiveChip(stringResource(MeasureKey.SMILE.info.label), "${(state.smile * 100).toInt()}$percent", AuraColors.Gold, Modifier.weight(1f))
                    LiveChip(stringResource(MeasureKey.EYES_OPEN.info.label), "${(state.eyesOpen * 100).toInt()}$percent", AuraColors.Cyan, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiveChip(
                        stringResource(R.string.result_positive),
                        live?.let { stringResource(R.string.percent_value, it.positiveEnergy) } ?: stringResource(R.string.percent_value, 0),
                        AuraColors.Positive, Modifier.weight(1f),
                    )
                    LiveChip(stringResource(MeasureKey.LIGHT_WARMTH.info.label), "${((state.warmth + 1f) * 50f).toInt()}$percent", AuraColors.Rose, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.camera_glow_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = AuraColors.TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

@Composable
private fun CaptureButton(colors: List<Color>, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.88f else 1f, label = "capture")
    Box(
        Modifier
            .scale(scale)
            .size(58.dp)
            .clip(CircleShape)
            .background(Brush.sweepGradient(colors + colors.first()))
            .padding(4.dp)
            .clip(CircleShape)
            .background(AuraColors.Night)
            .clickable(interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.PhotoCamera, stringResource(R.string.camera_capture), tint = AuraColors.TextPrimary)
    }
}

@Composable
private fun GradientProgressBar(progress: Float, colors: List<Color>) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(250), label = "bar")
    Box(
        Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(AuraColors.GlassTop)
    ) {
        Box(
            Modifier
                .fillMaxWidth(animated)
                .height(6.dp)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(colors))
        )
    }
}

@Composable
private fun CameraPreview(previewView: PreviewView, useFront: Boolean, onFrame: (FaceFrame) -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val analyzer = remember { FaceFrameAnalyzer(onFrame) }

    DisposableEffect(useFront) {
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        future.addListener({
            val p = future.get()
            provider = p
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val analysis = ImageAnalysis.Builder()
                .setResolutionSelector(
                    ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(Size(640, 480), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER)
                        )
                        .build()
                )
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { it.setAnalyzer(executor, analyzer) }
            val wanted = if (useFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
            val selector = if (runCatching { p.hasCamera(wanted) }.getOrDefault(false)) wanted else CameraSelector.DEFAULT_BACK_CAMERA
            runCatching {
                p.unbindAll()
                p.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose { provider?.unbindAll() }
    }
    DisposableEffect(Unit) {
        onDispose {
            analyzer.close()
            executor.shutdown()
        }
    }
    AndroidView(factory = { previewView }, modifier = modifier)
}
