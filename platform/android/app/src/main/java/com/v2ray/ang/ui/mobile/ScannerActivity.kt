package com.v2ray.ang.ui.mobile

import android.content.ActivityNotFoundException
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.Camera
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.viewfinder.compose.MutableCoordinateTransformer
import androidx.camera.viewfinder.core.ImplementationMode
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.enums.PermissionType
import com.v2ray.ang.extension.toast
import com.v2ray.ang.ui.mobile.base.HelperBaseComponentActivity
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.vm.ScannerViewModel
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import android.util.Size as TargetSize

private val qrReader = MultiFormatReader()

// Scanner chrome: night-black glass controls over a full-bleed camera preview.
private val ScannerScrim = Color(0xC20A0A0C)
private val ScannerGlass = Color(0x73000000)
private val ScannerGlassBorder = Color(0x29FFFFFF)
private val ScannerHaloDot = Color(0xB3FFFFFF)

class ScannerActivity : HelperBaseComponentActivity() {

    companion object {
        internal const val SCAN_RESULT = "SCAN_RESULT"
    }

    private val viewModel: ScannerViewModel by viewModels()
    private val imagePicker = registerForActivityResult(ImagePicker()) { uri ->
        if (uri != null) viewModel.decodeQrCodeFromUri(uri, contentResolver)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        observeViewModel()
        startScan()
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.viewModelEvent.collect { event ->
                    when (event) {
                        is ScannerViewModel.ScannerViewModelEvent.ScanResult -> {
                            finished(event.text)
                        }
                    }
                }
            }
        }
    }

    @Composable
    override fun ScreenContent() {
        // The scanner always sits on a dark scrim, so keep system bar glyphs white even in light mode.
        DisposableEffect(Unit) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            val lightStatus = controller.isAppearanceLightStatusBars
            val lightNav = controller.isAppearanceLightNavigationBars
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
            onDispose {
                controller.isAppearanceLightStatusBars = lightStatus
                controller.isAppearanceLightNavigationBars = lightNav
            }
        }
        val uiState by viewModel.scanState.collectAsStateWithLifecycle()
        ScannerScreen(
            uiState = uiState,
            onBackClick = { finish() },
            onSelectPhoto = { showFileChooser() },
            onStartScan = { startScan() },
            onStopScan = { viewModel.stopScan() },
            onPasteLink = { pasteLink() },
            onScanResult = { text -> finished(text) }
        )
    }

    private fun startScan() {
        checkAndRequestPermission(PermissionType.CAMERA) {
            viewModel.startScan()
        }
    }

    private fun pasteLink() {
        val clipboard = getSystemService(ClipboardManager::class.java)
        val text = clipboard?.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(this)
            ?.toString()
            ?.trim()
        if (text.isNullOrEmpty()) {
            toast(R.string.toast_none_data_clipboard)
        } else {
            finished(text)
        }
    }

    private fun finished(text: String) {
        val intent = Intent()
        intent.putExtra(SCAN_RESULT, text)
        setResult(RESULT_OK, intent)
        finish()
    }

    private fun showFileChooser() {
        try {
            imagePicker.launch("image/*")
        } catch (e: ActivityNotFoundException) {
            LogUtil.e(AppConfig.TAG, "QR image picker not found", e)
            toast(R.string.toast_require_file_manager)
        }
    }

    private class ImagePicker : ActivityResultContracts.GetContent() {
        override fun createIntent(context: Context, input: String): Intent =
            Intent.createChooser(super.createIntent(context, input), context.getString(R.string.title_file_chooser))
    }
}

enum class ScannerUiState {
    IDLE,
    ACTIVE
}

/**
 * Full-screen QR scanner matching the "Scan Code" layout:
 * live edge-to-edge camera behind a dark scrim with a rounded-square cutout,
 * thick white corner brackets and a dotted halo, glass Cancel / Paste Link pills
 * and compact torch / gallery buttons.
 */
@Composable
fun ScannerScreen(
    uiState: ScannerUiState,
    onBackClick: () -> Unit,
    onSelectPhoto: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onPasteLink: () -> Unit,
    onScanResult: (String) -> Unit
) {
    val isScanning = uiState == ScannerUiState.ACTIVE
    var cameraControl by remember { mutableStateOf<CameraControl?>(null) }
    var hasTorch by remember { mutableStateOf(false) }
    var torchEnabled by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val scanSize = minOf(maxWidth * 0.72f, 304.dp)

        if (isScanning) {
            CameraXPreview(
                onScanResult = onScanResult,
                onCameraReady = { control, info ->
                    cameraControl = control
                    hasTorch = info.hasFlashUnit()
                    if (torchEnabled && hasTorch) {
                        control.enableTorch(true)
                    }
                }
            )
        }

        ScannerOverlay(scanSize = scanSize)

        // Top row: Cancel pill, centered title, compact torch + gallery buttons.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                .height(46.dp)
        ) {
            ScannerPill(
                modifier = Modifier.align(Alignment.CenterStart),
                onClick = onBackClick
            ) {
                Text(
                    text = stringResource(R.string.scanner_cancel),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
            Text(
                text = stringResource(R.string.scanner_title),
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 88.dp)
            )
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isScanning) {
                    if (hasTorch) {
                        ScannerCircleButton(
                            iconRes = if (torchEnabled) R.drawable.ic_flash_on_24dp else R.drawable.ic_flash_off_24dp,
                            contentDescription = stringResource(
                                if (torchEnabled) R.string.acc_turn_torch_off else R.string.acc_turn_torch_on
                            ),
                            onClick = {
                                torchEnabled = !torchEnabled
                                cameraControl?.enableTorch(torchEnabled)
                            }
                        )
                    }
                } else {
                    ScannerCircleButton(
                        iconRes = R.drawable.ic_play_24dp,
                        contentDescription = stringResource(R.string.acc_start_scanner),
                        onClick = onStartScan
                    )
                }
                ScannerCircleButton(
                    iconRes = R.drawable.ic_image_24dp,
                    contentDescription = stringResource(R.string.acc_select_image),
                    onClick = onSelectPhoto
                )
            }
        }

        // Hint sits just below the rounded-square cutout.
        Text(
            text = stringResource(R.string.scanner_hint),
            color = Color.White.copy(alpha = 0.86f),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = scanSize / 2 + 34.dp)
                .fillMaxWidth()
                .padding(horizontal = 40.dp)
        )

        // Bottom: ghost glass "Paste Link" pill with clipboard glyph.
        ScannerPill(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 26.dp),
            onClick = onPasteLink,
            horizontalPadding = 20.dp
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_content_paste_24dp),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = stringResource(R.string.scanner_paste_link),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ScannerPill(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    horizontalPadding: Dp = 20.dp,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(ScannerGlass)
            .border(1.dp, ScannerGlassBorder, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = horizontalPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        content()
    }
}

@Composable
private fun ScannerCircleButton(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(ScannerGlass)
            .border(1.dp, ScannerGlassBorder, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
fun ScannerOverlay(scanSize: Dp = 304.dp) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val corner = 34.dp.toPx()
        val bracketArm = 46.dp.toPx()
        val bracketWidth = 5.dp.toPx()
        val box = scanSize.toPx()
        val left = (size.width - box) / 2f
        val top = (size.height - box) / 2f
        val right = left + box
        val bottom = top + box

        // Dark scrim with a smooth rounded-square cutout (even-odd leaves the hole clear).
        val scrim = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(0f, 0f, size.width, size.height))
            addRoundRect(
                RoundRect(
                    rect = Rect(left, top, right, bottom),
                    cornerRadius = CornerRadius(corner)
                )
            )
        }
        drawPath(scrim, color = ScannerScrim)

        // Dotted halo ring floating around the frame.
        val haloOutset = 13.dp.toPx()
        val haloPath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(left - haloOutset, top - haloOutset, right + haloOutset, bottom + haloOutset),
                    cornerRadius = CornerRadius(corner + haloOutset)
                )
            )
        }
        val measure = PathMeasure()
        measure.setPath(haloPath, false)
        val dotStep = 11.dp.toPx()
        val dotRadius = 1.7.dp.toPx()
        var distance = 0f
        while (distance < measure.length) {
            drawCircle(
                color = ScannerHaloDot,
                radius = dotRadius,
                center = measure.getPosition(distance)
            )
            distance += dotStep
        }

        // Four thick white corner brackets that follow the rounded corners.
        val brackets = Path().apply {
            // Top-left
            moveTo(left, top + corner + bracketArm)
            lineTo(left, top + corner)
            arcTo(Rect(left, top, left + corner * 2, top + corner * 2), 180f, 90f, false)
            lineTo(left + corner + bracketArm, top)
            // Top-right
            moveTo(right - corner - bracketArm, top)
            lineTo(right - corner, top)
            arcTo(Rect(right - corner * 2, top, right, top + corner * 2), 270f, 90f, false)
            lineTo(right, top + corner + bracketArm)
            // Bottom-right
            moveTo(right, bottom - corner - bracketArm)
            lineTo(right, bottom - corner)
            arcTo(Rect(right - corner * 2, bottom - corner * 2, right, bottom), 0f, 90f, false)
            lineTo(right - corner - bracketArm, bottom)
            // Bottom-left
            moveTo(left + corner + bracketArm, bottom)
            lineTo(left + corner, bottom)
            arcTo(Rect(left, bottom - corner * 2, left + corner * 2, bottom), 90f, 90f, false)
            lineTo(left, bottom - corner - bracketArm)
        }
        drawPath(
            path = brackets,
            color = Color.White,
            style = Stroke(
                width = bracketWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
fun CameraXPreview(
    onScanResult: (String) -> Unit,
    onCameraReady: (CameraControl, CameraInfo) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val foundResult = remember { AtomicBoolean(false) }
    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }

    DisposableEffect(lifecycleOwner) {
        val analysisExecutor = Executors.newSingleThreadExecutor()
        var cameraProvider: ProcessCameraProvider? = null
        var camera: Camera? = null

        val resolutionSelector = ResolutionSelector.Builder()
            .setResolutionStrategy(
                ResolutionStrategy(
                    TargetSize(1280, 720),
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                )
            )
            .build()

        val imageAnalysis = ImageAnalysis.Builder()
            .setResolutionSelector(resolutionSelector)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .apply {
                setAnalyzer(analysisExecutor) { imageProxy ->
                    processImageProxy(imageProxy, foundResult, onScanResult)
                }
            }

        val preview = Preview.Builder().build()
        preview.setSurfaceProvider { request -> surfaceRequest = request }

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener(
            {
                try {
                    cameraProvider = cameraProviderFuture.get()
                    cameraProvider?.unbindAll()
                    camera = cameraProvider?.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                    camera?.let {
                        onCameraReady(it.cameraControl, it.cameraInfo)
                    }
                } catch (e: Exception) {
                    LogUtil.e(AppConfig.TAG, "CameraX bind failed", e)
                }
            },
            ContextCompat.getMainExecutor(context)
        )

        onDispose {
            cameraProvider?.unbindAll()
            analysisExecutor.shutdownNow()
        }
    }

    surfaceRequest?.let { request ->
        val coordinateTransformer = remember { MutableCoordinateTransformer() }
        CameraXViewfinder(
            surfaceRequest = request,
            implementationMode = ImplementationMode.EXTERNAL,
            coordinateTransformer = coordinateTransformer,
            modifier = Modifier.fillMaxSize()
        )
    }
}

private fun processImageProxy(
    imageProxy: ImageProxy,
    foundResult: AtomicBoolean,
    onResult: (String) -> Unit
) {
    if (foundResult.get()) {
        imageProxy.close()
        return
    }
    try {
        val width = imageProxy.width
        val height = imageProxy.height
        val yPlane = imageProxy.planes[0]
        val source = createYPlaneLuminanceSource(
            buffer = yPlane.buffer,
            width = width,
            height = height,
            rowStride = yPlane.rowStride,
        )
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.CHARACTER_SET to "UTF-8"
        )
        val result = qrReader.decode(binaryBitmap, hints)
        val text = result.text
        if (!text.isNullOrEmpty() && foundResult.compareAndSet(false, true)) {
            onResult(text)
        }
    } catch (_: Exception) {
        // do nothing
    } finally {
        imageProxy.close()
    }
}

internal fun createYPlaneLuminanceSource(
    buffer: ByteBuffer,
    width: Int,
    height: Int,
    rowStride: Int,
): PlanarYUVLuminanceSource {
    val bufferCopy = buffer.duplicate()
    val bytes = ByteArray(bufferCopy.remaining())
    bufferCopy.get(bytes)
    // Camera HALs may pad each Y row. ZXing advances rows by dataWidth, so the
    // reported row stride must be used instead of the visible image width.
    return PlanarYUVLuminanceSource(
        bytes,
        rowStride,
        height,
        0,
        0,
        width,
        height,
        false,
    )
}
