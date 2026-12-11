package com.kriztech.scan.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.PointF
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.kriztech.scan.A11y
import com.kriztech.scan.CameraMode
import com.kriztech.scan.DocViewModel
import com.kriztech.scan.PendingEditorTool
import com.kriztech.scan.Tab
import com.kriztech.scan.data.PdfQualityPreset
import com.kriztech.scan.scan.BitmapUtil
import com.kriztech.scan.scan.Cleanup
import com.kriztech.scan.scan.DocumentComposer
import com.kriztech.scan.scan.OcrEngine
import com.kriztech.scan.scan.WarpTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import kotlin.math.hypot

@Composable
fun CameraScreen(vm: DocViewModel, snackbar: SnackbarHostState) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val bitmaps = withContext(Dispatchers.IO) {
                    uris.mapNotNull { BitmapUtil.loadFromUri(context, it, DocViewModel.MAX_IMPORT_DIM) }
                }
                if (bitmaps.isNotEmpty()) vm.addBitmaps(bitmaps)
                else snackbar.showSnackbar("Couldn't load those images")
            }
        }
    }

    if (!hasPermission) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                Modifier
                    .align(Alignment.Center)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            AppIcons.SmartScan,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "Camera Access Needed",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Allow camera access to scan documents, detect corners live, and read QR/OCR locally on your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, bottom = 20.dp)
                )
                Button(
                    onClick = { permLauncher.launch(Manifest.permission.CAMERA) },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Grant Camera Permission")
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { vm.closeCamera() }) {
                    Text("Go Back")
                }
            }
        }
        return
    }

    val captureExecutor = remember { Executors.newSingleThreadExecutor() }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val mainExecutor = remember { ContextCompat.getMainExecutor(context) }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashOn by remember { mutableStateOf(false) }
    var capturing by remember { mutableStateOf(false) }
    var autoCapture by remember { mutableStateOf(vm.settings.autoCapture) }
    var dpi by remember { mutableIntStateOf(vm.settings.captureDpi) }

    // Live detected normalized 4-corner quad (0..1 in preview coordinates)
    var detectedQuad by remember { mutableStateOf<List<PointF>?>(null) }
    var stableFrames by remember { mutableIntStateOf(0) }
    var lastAutoCaptureAt by remember { mutableLongStateOf(0L) }
    var lastAnalysisAt by remember { mutableLongStateOf(0L) }
    var previousQuad by remember { mutableStateOf<List<PointF>?>(null) }

    // ID Card 2-step state
    var idCardFront by remember { mutableStateOf<Bitmap?>(null) }

    // QR / OCR quick result dialog
    var qrResultDialog by remember { mutableStateOf<OcrEngine.QrResult?>(null) }

    val previewViewRef = remember { mutableStateOf<PreviewView?>(null) }
    val providerRef = remember { mutableStateOf<ProcessCameraProvider?>(null) }

    fun autoWarpIfPossible(bmp: Bitmap): Bitmap {
        val corners = runCatching { Cleanup.detectCorners(bmp) }.getOrNull()
        if (corners != null && corners.size == 4) {
            val (outW, outH) = WarpTarget.compute(
                corners.toTypedArray(),
                WarpTarget.WarpMode.AUTO_PROJECTIVE,
                null,
                bmp.width,
                bmp.height
            )
            return BitmapUtil.perspectiveWarp(bmp, corners, outW, outH)
        }
        return bmp
    }

    fun capture() {
        if (capturing) return
        capturing = true
        A11y.buzz(view)
        imageCapture.flashMode = if (flashOn) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
        imageCapture.takePicture(captureExecutor, object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val buffer = image.planes[0].buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                val rot = image.imageInfo.rotationDegrees
                image.close()
                val decoded = BitmapUtil.decodeBytes(bytes, DocViewModel.MAX_IMPORT_DIM)
                val rotated = if (decoded != null && rot != 0) BitmapUtil.rotate(decoded, rot) else decoded
                if (rotated == null) {
                    mainExecutor.execute {
                        capturing = false
                        scope.launch { snackbar.showSnackbar("Capture failed") }
                    }
                    return
                }

                when (vm.cameraMode) {
                    CameraMode.ID_CARD -> {
                        val warped = autoWarpIfPossible(rotated)
                        mainExecutor.execute {
                            capturing = false
                            val front = idCardFront
                            if (front == null) {
                                idCardFront = warped
                                A11y.speak("Front captured. Now scan the back of the ID card.")
                                scope.launch { snackbar.showSnackbar("Front captured! Now scan the back side.") }
                            } else {
                                val combined = DocumentComposer.composeIdCard(front, warped)
                                idCardFront = null
                                A11y.speak("ID card scanned")
                                vm.docFolder = "ID Cards"
                                vm.addBitmap(combined, openEditor = true)
                            }
                        }
                    }

                    CameraMode.BOOK -> {
                        val (left, right) = DocumentComposer.splitBookSpread(rotated)
                        A11y.speak("Book spread split into 2 pages")
                        mainExecutor.execute {
                            capturing = false
                            vm.addBitmaps(listOf(left, right), openEditor = true)
                        }
                    }

                    CameraMode.BATCH -> {
                        val warped = autoWarpIfPossible(rotated)
                        A11y.speak("Page added to batch")
                        mainExecutor.execute {
                            capturing = false
                            lastAutoCaptureAt = System.currentTimeMillis()
                            stableFrames = 0
                            vm.addBitmap(warped, openEditor = false)
                        }
                    }

                    CameraMode.QR_OCR -> {
                        scope.launch {
                            val codes = OcrEngine.scanBarcodes(rotated)
                            mainExecutor.execute {
                                capturing = false
                                if (codes.isNotEmpty()) {
                                    qrResultDialog = codes.first()
                                } else {
                                    val warped = autoWarpIfPossible(rotated)
                                    vm.addBitmap(warped, openEditor = true, pendingTool = PendingEditorTool.OCR)
                                }
                            }
                        }
                    }

                    CameraMode.DOCS, CameraMode.SINGLE -> {
                        val warped = autoWarpIfPossible(rotated)
                        A11y.speak("Document scanned")
                        mainExecutor.execute {
                            capturing = false
                            vm.addBitmap(warped, openEditor = true)
                        }
                    }
                }
            }

            override fun onError(exception: ImageCaptureException) {
                A11y.speak("Capture failed")
                mainExecutor.execute {
                    capturing = false
                    scope.launch { snackbar.showSnackbar("Capture failed") }
                }
            }
        })
    }

    fun bind() {
        val pv = previewViewRef.value ?: return
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                provider.unbindAll()
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
                val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                analysis.setAnalyzer(analysisExecutor) { proxy ->
                    val now = System.currentTimeMillis()
                    if (now - lastAnalysisAt < 260L || capturing) {
                        proxy.close()
                        return@setAnalyzer
                    }
                    lastAnalysisAt = now
                    try {
                        val rawBmp = proxy.toBitmap()
                        val rot = proxy.imageInfo.rotationDegrees
                        val upright = if (rot != 0) BitmapUtil.rotate(rawBmp, rot) else rawBmp
                        if (upright !== rawBmp) rawBmp.recycle()

                        val corners = Cleanup.detectCorners(upright)
                        val normQuad = if (corners != null && corners.size == 4) {
                            corners.map { pt ->
                                PointF(
                                    (pt.x / upright.width).coerceIn(0.02f, 0.98f),
                                    (pt.y / upright.height).coerceIn(0.02f, 0.98f)
                                )
                            }
                        } else null
                        upright.recycle()

                        mainExecutor.execute {
                            detectedQuad = normQuad
                            val prev = previousQuad
                            if (normQuad != null && prev != null && prev.size == 4) {
                                val maxDelta = (0..3).maxOf { i ->
                                    hypot(
                                        (normQuad[i].x - prev[i].x).toDouble(),
                                        (normQuad[i].y - prev[i].y).toDouble()
                                    )
                                }
                                if (maxDelta < 0.032) {
                                    stableFrames++
                                } else {
                                    stableFrames = 0
                                }
                            } else {
                                stableFrames = 0
                            }
                            previousQuad = normQuad

                            val allowAuto = autoCapture &&
                                vm.cameraMode in listOf(CameraMode.DOCS, CameraMode.SINGLE, CameraMode.BATCH) &&
                                !capturing &&
                                stableFrames >= 5 &&
                                (System.currentTimeMillis() - lastAutoCaptureAt > 2800L)
                            if (allowAuto) {
                                lastAutoCaptureAt = System.currentTimeMillis()
                                stableFrames = 0
                                capture()
                            }
                        }
                    } catch (_: Exception) {
                    } finally {
                        proxy.close()
                    }
                }

                provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture, analysis)
                providerRef.value = provider
            } catch (e: Exception) {
                scope.launch { snackbar.showSnackbar("Camera error: ${e.message}") }
            }
        }, mainExecutor)
    }

    DisposableEffect(lensFacing) {
        bind()
        onDispose {}
    }

    DisposableEffect(Unit) {
        onDispose {
            providerRef.value?.unbindAll()
            captureExecutor.shutdown()
            analysisExecutor.shutdown()
        }
    }

    DisposableEffect(Unit) {
        A11y.captureHandler = { capture() }
        A11y.active = vm.settings.accessibilityEnabled
        if (vm.settings.accessibilityEnabled) {
            A11y.speak("Camera open. Press the volume button to capture.")
        }
        onDispose {
            A11y.active = false
            A11y.captureHandler = null
        }
    }

    val tealColor = MaterialTheme.colorScheme.primary
    val topBarBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
    val bottomDockBg = MaterialTheme.colorScheme.surface

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // ===== 1. Top Clean Bar (Exact Match to Screen 02) =====
        Surface(
            color = topBarBg,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            idCardFront = null
                            vm.closeCamera()
                        },
                        modifier = Modifier.testTag("camera_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close camera")
                    }
                    IconButton(
                        onClick = { flashOn = !flashOn },
                        modifier = Modifier.testTag("camera_flash_button")
                    ) {
                        Icon(
                            if (flashOn) AppIcons.FlashOn else AppIcons.FlashOff,
                            contentDescription = "Toggle flash",
                            tint = if (flashOn) tealColor else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Center Pills: AUTO-CAPTURE: ON + 300 DPI HD
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = {
                            autoCapture = !autoCapture
                            vm.updateSettings(vm.settings.copy(autoCapture = autoCapture))
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = if (autoCapture) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (autoCapture) tealColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.testTag("camera_autocapture_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (autoCapture) tealColor else MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (autoCapture) "AUTO-CAPTURE: ON" else "AUTO: OFF",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (autoCapture) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            dpi = when (dpi) {
                                300 -> 200
                                200 -> 150
                                else -> 300
                            }
                            val preset = when (dpi) {
                                300 -> PdfQualityPreset.HIGH.name
                                200 -> PdfQualityPreset.STANDARD.name
                                else -> PdfQualityPreset.SMALL.name
                            }
                            vm.updateSettings(vm.settings.copy(captureDpi = dpi, pdfQuality = preset))
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.testTag("camera_dpi_pill")
                    ) {
                        Text(
                            text = if (dpi >= 300) "300 DPI HD" else "$dpi DPI",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                IconButton(
                    onClick = { vm.selectTab(Tab.Me) },
                    modifier = Modifier.testTag("camera_settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Camera settings")
                }
            }
        }

        // ===== 2. Live Viewfinder with Glowing Teal 4-Corner Overlay =====
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        previewViewRef.value = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Live OpenCV Edge Quadrilateral + Mode Framing Guides
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                when (vm.cameraMode) {
                    CameraMode.ID_CARD -> {
                        val cardW = w * 0.84f
                        val cardH = cardW / 1.586f
                        val left = (w - cardW) / 2f
                        val top = (h - cardH) / 2f
                        drawRoundRect(
                            color = tealColor.copy(alpha = 0.10f),
                            topLeft = Offset(left, top),
                            size = Size(cardW, cardH),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(24f, 24f)
                        )
                        drawRoundRect(
                            color = tealColor,
                            topLeft = Offset(left, top),
                            size = Size(cardW, cardH),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(24f, 24f),
                            style = Stroke(
                                width = 3.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 14f))
                            )
                        )
                    }

                    CameraMode.BOOK -> {
                        val pad = w * 0.06f
                        drawRect(
                            color = tealColor,
                            topLeft = Offset(pad, h * 0.14f),
                            size = Size(w - pad * 2f, h * 0.72f),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawLine(
                            color = tealColor,
                            start = Offset(w / 2f, h * 0.12f),
                            end = Offset(w / 2f, h * 0.88f),
                            strokeWidth = 2.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
                        )
                    }

                    CameraMode.QR_OCR -> {
                        val box = minOf(w, h) * 0.68f
                        val left = (w - box) / 2f
                        val top = (h - box) / 2f
                        drawRoundRect(
                            color = tealColor,
                            topLeft = Offset(left, top),
                            size = Size(box, box),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(24f, 24f),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }

                    else -> {
                        val quad = detectedQuad
                        if (quad != null && quad.size == 4) {
                            val pts = quad.map { Offset(it.x * w, it.y * h) }
                            val path = Path().apply {
                                moveTo(pts[0].x, pts[0].y)
                                lineTo(pts[1].x, pts[1].y)
                                lineTo(pts[2].x, pts[2].y)
                                lineTo(pts[3].x, pts[3].y)
                                close()
                            }
                            drawPath(path, color = tealColor.copy(alpha = 0.15f))
                            drawPath(path, color = tealColor, style = Stroke(width = 3.dp.toPx()))
                            pts.forEach { p ->
                                drawCircle(color = Color.White, radius = 9.dp.toPx(), center = p)
                                drawCircle(color = tealColor, radius = 9.dp.toPx(), center = p, style = Stroke(width = 2.5.dp.toPx()))
                            }
                        }
                    }
                }
            }

            // ID Card floating step banner
            if (vm.cameraMode == CameraMode.ID_CARD) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 14.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = if (idCardFront == null) "Step 1 of 2 • Align FRONT of ID Card"
                        else "Step 2 of 2 • Align BACK of ID Card",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // ===== 3. Clean Bottom White Control Dock (Exact Match to Screen 02) =====
        Surface(
            color = bottomDockBg,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Mode Selector Carousel
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    items(CameraMode.entries) { mode ->
                        val active = vm.cameraMode == mode
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    vm.cameraMode = mode
                                    idCardFront = null
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) tealColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                Modifier
                                    .size(width = if (active) 5.dp else 0.dp, height = 5.dp)
                                    .clip(CircleShape)
                                    .background(tealColor)
                            )
                        }
                    }
                }

                // Live Mint Status Strip
                val statusText = when {
                    capturing -> "Processing & straightening page…"
                    vm.cameraMode == CameraMode.ID_CARD && idCardFront == null -> "Align front side of ID card inside guide"
                    vm.cameraMode == CameraMode.ID_CARD -> "Front saved • Now capture back side"
                    vm.cameraMode == CameraMode.BOOK -> "Align book spine along center guide • Splits into 2 pages"
                    vm.cameraMode == CameraMode.QR_OCR -> "Point at QR code, barcode, or printed text"
                    detectedQuad != null -> "Document detected • Hold steady to capture • 4 corners locked"
                    else -> "Point camera at document • Auto edge detection active"
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = tealColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Pro Shutter Row: Left (+N Scans stack or Flip), Center (Teal Concentric Shutter), Right (Gallery)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left slot: Stacked Scans Thumbnail if pages exist, else Flip camera
                    if (vm.pages.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(width = 58.dp, height = 52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.5.dp, tealColor, RoundedCornerShape(10.dp))
                                .clickable { vm.openEditorWithTool(PendingEditorTool.NONE) }
                                .testTag("camera_batch_done_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = vm.pages.last().bitmap.asImageBitmap(),
                                contentDescription = "Open scanned pages",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+${vm.pages.size}\nScans",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 13.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    } else {
                        Surface(
                            onClick = {
                                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                    CameraSelector.LENS_FACING_FRONT
                                } else {
                                    CameraSelector.LENS_FACING_BACK
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Switch camera",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Center: Signature Teal Concentric Shutter Button
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(3.dp, tealColor, CircleShape)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(if (capturing) tealColor.copy(alpha = 0.5f) else tealColor)
                            .clickable(enabled = !capturing) { capture() }
                            .testTag("camera_shutter_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (capturing) {
                            Text("…", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Right: Gallery Import Button
                    Surface(
                        onClick = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("camera_gallery_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                AppIcons.Gallery,
                                contentDescription = "Import from gallery",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    qrResultDialog?.let { qr ->
        AlertDialog(
            onDismissRequest = { qrResultDialog = null },
            title = { Text("${qr.formatLabel} Detected") },
            text = {
                Text(qr.displayValue, style = MaterialTheme.typography.bodyMedium)
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("QR Result", qr.rawValue))
                        qrResultDialog = null
                        scope.launch { snackbar.showSnackbar("Copied to clipboard") }
                    }) { Text("Copy") }
                    if (qr.isUrl) {
                        TextButton(onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(qr.rawValue)))
                            }
                            qrResultDialog = null
                        }) { Text("Open Link") }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { qrResultDialog = null }) { Text("Done") }
            }
        )
    }
}
