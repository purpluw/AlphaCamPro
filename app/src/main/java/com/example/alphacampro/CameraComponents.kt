package com.example.alphacampro

import android.content.ContentValues
import android.content.Context
import android.hardware.camera2.CaptureRequest
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

@Composable
fun LeftSonyBtn(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.width(50.dp).clip(RoundedCornerShape(4.dp)).background(SonyTileBg)
            .border(1.dp, SonyGray.copy(0.4f), RoundedCornerShape(4.dp)).clickable { onClick() }.padding(vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = SonyWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SonyDialWheel(items: List<String>, selectedIndex: Int, onIndexChange: (Int) -> Unit) {
    val prev = items.getOrNull(selectedIndex - 1) ?: ""
    val curr = items[selectedIndex]
    val next = items.getOrNull(selectedIndex + 1) ?: ""
    var dragAcc by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(SonyBlack)
            .border(1.dp, SonyGray.copy(0.5f), RoundedCornerShape(6.dp))
            .pointerInput(selectedIndex) {
                detectHorizontalDragGestures(
                    onDragEnd = { dragAcc = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAcc += dragAmount
                        if (dragAcc > 35f && selectedIndex > 0) { onIndexChange(selectedIndex - 1); dragAcc = 0f }
                        else if (dragAcc < -35f && selectedIndex < items.lastIndex) { onIndexChange(selectedIndex + 1); dragAcc = 0f }
                    }
                )
            }
            .padding(vertical = 4.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(prev, color = SonyGray, fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                modifier = Modifier.clickable(enabled = selectedIndex > 0) { onIndexChange(selectedIndex - 1) }.padding(3.dp))
            Text(curr, color = SonyOrange, fontSize = 14.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold)
            Text(next, color = SonyGray, fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                modifier = Modifier.clickable(enabled = selectedIndex < items.lastIndex) { onIndexChange(selectedIndex + 1) }.padding(3.dp))
        }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            repeat(15) { idx ->
                Box(Modifier.width(if (idx == 7) 2.dp else 1.dp).height(if (idx == 7) 7.dp else 4.dp).background(if (idx == 7) SonyOrange else SonyGray))
            }
        }
    }
}

@Composable
fun ExposureScaleBar(evOffset: Int) {
    val marks = listOf("-2", "·", "·", "-1", "·", "·", "0", "·", "·", "+1", "·", "·", "+2")
    val activeIdx = (evOffset + 6).coerceIn(0, marks.lastIndex)
    Row(
        modifier = Modifier.fillMaxWidth().height(18.dp).background(SonyBlack).padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        marks.forEachIndexed { idx, mark ->
            val isCursor = idx == activeIdx
            Text(
                text = if (isCursor && mark == "·") "▲" else mark,
                color = if (isCursor) SonyOrange else if (mark == "0") SonyWhite else SonyGray,
                fontSize = 9.sp, fontFamily = FontFamily.Monospace,
                fontWeight = if (isCursor) FontWeight.ExtraBold else FontWeight.Normal
            )
        }
    }
}

@Composable
fun HorizonLevelOverlay(rollAngle: Float) {
    val normalized = (rollAngle - 90f).coerceIn(-45f, 45f)
    val isLevel = abs(normalized) < 1.5f
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.width(140.dp).height(2.dp).rotate(-normalized).background(if (isLevel) SonyGreen else SonyWhite.copy(0.75f)))
    }
}

@Composable
fun AlphaActionBtn(label: String, isActive: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.height(30.dp).clickable { onClick() },
        color = if (isActive) SonyOrange else SonyTileBg,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, if (isActive) SonyOrange else SonyGray.copy(0.5f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = if (isActive) SonyBlack else SonyWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SonyFnBox(title: String, value: String, isSelected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.height(40.dp).clickable { onClick() },
        color = SonyTileBg,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, if (isSelected) SonyOrange else SonyGray.copy(0.3f))
    ) {
        Column(modifier = Modifier.padding(2.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(title, color = SonyGray, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            Text(value, color = if (isSelected) SonyOrange else SonyWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SonyPopupStrip(items: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.clip(RoundedCornerShape(6.dp)).background(SonyPanel.copy(0.95f))
            .border(1.dp, SonyOrange, RoundedCornerShape(6.dp)).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEachIndexed { index, text ->
            Text(
                text = text, color = if (index == selectedIndex) SonyOrange else SonyWhite,
                fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onSelect(index) }.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun ManualFocusBar(value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.width(240.dp).clip(RoundedCornerShape(6.dp)).background(SonyPanel.copy(0.88f))
            .border(1.dp, SonyOrange.copy(0.7f), RoundedCornerShape(6.dp)).padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("MF", color = SonyOrange, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Slider(
            value = value, onValueChange = onValueChange, modifier = Modifier.weight(1f).height(26.dp),
            colors = SliderDefaults.colors(thumbColor = SonyOrange, activeTrackColor = SonyOrange)
        )
        Text("∞", color = SonyWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SonyMenuOverlay(aspect16x9: Boolean, onToggleAspect: () -> Unit, onReset: () -> Unit, onClose: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(SonyBlack.copy(0.92f)).padding(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("SONY ALPHA PHOTO PRO — MENU", color = SonyOrange, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Text("[X] ЗАКРЫТЬ", color = SonyWhite, fontSize = 11.sp, modifier = Modifier.clickable { onClose() })
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(SonyOrange))
            Text("• Формат кадра: ${if (aspect16x9) "16:9 (9M)" else "4:3 (12M)"}  [Нажми для смены]", color = SonyWhite, fontSize = 12.sp, modifier = Modifier.clickable { onToggleAspect() }.padding(vertical = 3.dp))
            Text("• Кнопка громкости: Физический спуск затвора", color = SonyGray, fontSize = 11.sp)
            Text("• Сбросить все настройки камеры по умолчанию", color = SonyOrange, fontSize = 12.sp, modifier = Modifier.clickable { onReset() }.padding(vertical = 3.dp))
        }
    }
}

@Composable
fun RuleOfThirdsGrid() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val stroke = 1.dp.toPx()
        val lineColor = Color.White.copy(alpha = 0.3f)
        drawLine(lineColor, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), stroke)
        drawLine(lineColor, Offset(2 * size.width / 3f, 0f), Offset(2 * size.width / 3f, size.height), stroke)
        drawLine(lineColor, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), stroke)
        drawLine(lineColor, Offset(0f, 2 * size.height / 3f), Offset(size.width, 2 * size.height / 3f), stroke)
    }
}

fun parseShutterToNanos(shutter: String): Long {
    val parts = shutter.split("/")
    return if (parts.size == 2) (1_000_000_000L / (parts[1].toLongOrNull() ?: 250L)) else 4_000_000L
}

@OptIn(ExperimentalCamera2Interop::class)
@Composable
fun RealManualCameraPreview(
    imageCapture: ImageCapture, zoomRatio: Float, isManualMode: Boolean, iso: Int,
    shutterSpeedStr: String, evStepIndex: Int, wbMode: String, isManualFocus: Boolean,
    focusDist: Float, aeLock: Boolean, focusTrigger: Int
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(Unit) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            try {
                cameraProvider.unbindAll()
                cameraRef = cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
            } catch (e: Exception) { e.printStackTrace() }
        }, ContextCompat.getMainExecutor(context))
    }

    // Принудительный автофокус по кнопке AF-ON
    LaunchedEffect(focusTrigger) {
        if (focusTrigger > 0) {
            val cam = cameraRef ?: return@LaunchedEffect
            val factory = SurfaceOrientedMeteringPointFactory(1f, 1f)
            val point = factory.createPoint(0.5f, 0.5f)
            cam.cameraControl.startFocusAndMetering(FocusMeteringAction.Builder(point).build())
        }
    }

    LaunchedEffect(cameraRef, zoomRatio, isManualMode, iso, shutterSpeedStr, evStepIndex, wbMode, isManualFocus, focusDist, aeLock) {
        val cam = cameraRef ?: return@LaunchedEffect
        cam.cameraControl.setZoomRatio(zoomRatio)
        cam.cameraControl.setExposureCompensationIndex(if (isManualMode) 0 else evStepIndex)

        val cam2Control = Camera2CameraControl.from(cam.cameraControl)
        val optionsBuilder = CaptureRequestOptions.Builder()

        if (isManualMode) {
            val expNanos = parseShutterToNanos(shutterSpeedStr)
            optionsBuilder
                .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_OFF)
                .setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
                .setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, iso)
                .setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, expNanos)
                .setCaptureRequestOption(CaptureRequest.SENSOR_FRAME_DURATION, expNanos.coerceAtLeast(33_333_333L))
        } else {
            optionsBuilder
                .setCaptureRequestOption(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                .setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                .setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, aeLock)
        }

        val awb = when (wbMode) {
            "5500K" -> CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT
            "3200K" -> CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT
            "6500K" -> CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT
            else -> CaptureRequest.CONTROL_AWB_MODE_AUTO
        }
        optionsBuilder.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, awb)

        if (isManualFocus) {
            optionsBuilder
                .setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
                .setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, (1f - focusDist) * 10f)
        } else {
            optionsBuilder.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
        }

        cam2Control.setCaptureRequestOptions(optionsBuilder.build())
    }

    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
}

fun takePhoto(context: Context, imageCapture: ImageCapture, onSaved: (Uri?) -> Unit) {
    val name = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.US).format(System.currentTimeMillis())
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, "SONY_PRO_$name")
        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AlphaCamPro")
    }
    val outputOptions = ImageCapture.OutputFileOptions.Builder(context.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues).build()
    imageCapture.takePicture(outputOptions, ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageSavedCallback {
        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
            Toast.makeText(context, "Сохранено", Toast.LENGTH_SHORT).show()
            onSaved(output.savedUri)
cat << 'EOF' >> app/src/main/java/com/example/alphacampro/CameraComponents.kt
        }
        override fun onError(exc: ImageCaptureException) {
            Toast.makeText(context, "Ошибка: ${exc.message}", Toast.LENGTH_SHORT).show()
        }
    })
}
