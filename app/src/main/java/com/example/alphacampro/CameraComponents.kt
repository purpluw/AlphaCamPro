package com.example.alphacampro

import android.content.ContentValues
import android.content.Context
import android.hardware.camera2.CaptureRequest
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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

@Composable
fun LeftSonyBtn(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.width(52.dp).clip(RoundedCornerShape(4.dp)).background(SonyTileBg)
            .border(1.dp, SonyGray.copy(0.4f), RoundedCornerShape(4.dp)).clickable { onClick() }.padding(vertical = 6.dp),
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

    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(SonyBlack)
            .border(1.dp, SonyGray.copy(0.4f), RoundedCornerShape(6.dp)).padding(vertical = 4.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = prev, color = SonyGray, fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                modifier = Modifier.clickable(enabled = selectedIndex > 0) { onIndexChange(selectedIndex - 1) }.padding(4.dp)
            )
            Text(curr, color = SonyOrange, fontSize = 14.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold)
            Text(
                text = next, color = SonyGray, fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                modifier = Modifier.clickable(enabled = selectedIndex < items.lastIndex) { onIndexChange(selectedIndex + 1) }.padding(4.dp)
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            repeat(15) { idx ->
                Box(Modifier.width(if (idx == 7) 2.dp else 1.dp).height(if (idx == 7) 7.dp else 4.dp).background(if (idx == 7) SonyOrange else SonyGray))
            }
        }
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
        modifier = modifier.height(42.dp).clickable { onClick() },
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
    imageCapture: ImageCapture, zoomRatio: Float, isManualMode: Boolean, iso: Int, shutterSpeedStr: String, aeLock: Boolean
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

    LaunchedEffect(cameraRef, zoomRatio, isManualMode, iso, shutterSpeedStr, aeLock) {
        val cam = cameraRef ?: return@LaunchedEffect
        cam.cameraControl.setZoomRatio(zoomRatio)
        val cam2Control = Camera2CameraControl.from(cam.cameraControl)
        val optionsBuilder = CaptureRequestOptions.Builder()
        if (isManualMode) {
            optionsBuilder
                .setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
                .setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, iso)
                .setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, parseShutterToNanos(shutterSpeedStr))
        } else {
            optionsBuilder
                .setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                .setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, aeLock)
        }
        cam2Control.setCaptureRequestOptions(optionsBuilder.build())
    }

    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
}

fun takePhoto(context: Context, imageCapture: ImageCapture) {
    val name = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.US).format(System.currentTimeMillis())
    val contentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, "SONY_PRO_$name")
        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AlphaCamPro")
    }
    val outputOptions = ImageCapture.OutputFileOptions.Builder(context.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues).build()
    imageCapture.takePicture(outputOptions, ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageSavedCallback {
        override fun onImageSaved(output: ImageCapture.OutputFileResults) { Toast.makeText(context, "Сохранено в Галерею", Toast.LENGTH_SHORT).show() }
        override fun onError(exc: ImageCaptureException) { Toast.makeText(context, "Ошибка: ${exc.message}", Toast.LENGTH_SHORT).show() }
    })
}
