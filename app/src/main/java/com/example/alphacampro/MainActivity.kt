package com.example.alphacampro

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.view.KeyEvent
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.atan2

val SonyBlack = Color(0xFF000000)
val SonyPanel = Color(0xFF111111)
val SonyTileBg = Color(0xFF1B1B1B)
val SonyOrange = Color(0xFFFF6600)
val SonyWhite = Color(0xFFF5F5F5)
val SonyGray = Color(0xFF888888)
val SonyGreen = Color(0xFF00E676)

class MainActivity : ComponentActivity() {
    var onVolumeShutter: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        setContent {
            SonyPhotoProOriginalScreen(onRegisterShutter = { action -> onVolumeShutter = action })
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            onVolumeShutter?.invoke()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}

fun getBatteryPercent(context: Context): Int {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
}

@Composable
fun SonyPhotoProOriginalScreen(onRegisterShutter: (() -> Unit) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasPermission = it }
    LaunchedEffect(Unit) { if (!hasPermission) launcher.launch(Manifest.permission.CAMERA) }

    if (!hasPermission) {
        Box(Modifier.fillMaxSize().background(SonyBlack), contentAlignment = Alignment.Center) {
            Text("Разрешите доступ к камере", color = SonyWhite, fontSize = 16.sp)
        }
        return
    }

    var rollAngle by remember { mutableFloatStateOf(0f) }
    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                rollAngle = Math.toDegrees(atan2(e.values[1].toDouble(), e.values[0].toDouble())).toFloat()
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }

    val shutterSteps = listOf("1/4000", "1/2000", "1/1000", "1/500", "1/250", "1/125", "1/60", "1/30", "1/15", "1/8", "1/4")
    val evSteps = listOf("-2.0", "-1.7", "-1.3", "-1.0", "-0.7", "-0.3", "0.0", "+0.3", "+0.7", "+1.0", "+1.3", "+1.7", "+2.0")
    val isoSteps = listOf(50, 100, 200, 400, 800, 1600, 3200)
    val wbModes = listOf("AWB", "5500K", "3200K", "6500K")
    val modes = listOf("AUTO", "P", "S", "M")
    val driveModes = listOf("Single", "3s", "Burst")

    var modeIndex by remember { mutableIntStateOf(3) } // M
    var shutterIndex by remember { mutableIntStateOf(4) } // 1/250
    var evIndex by remember { mutableIntStateOf(6) } // 0.0
    var isoIndex by remember { mutableIntStateOf(1) } // 100
    var wbIndex by remember { mutableIntStateOf(0) } // AWB
    var driveIndex by remember { mutableIntStateOf(0) } // Single
    var isManualFocus by remember { mutableStateOf(false) }
    var isCenterArea by remember { mutableStateOf(false) }
    var isSpotMeter by remember { mutableStateOf(false) }
    var focusDistance by remember { mutableFloatStateOf(0.5f) }
    var selectedLens by remember { mutableStateOf("24mm") }
    var dispMode by remember { mutableIntStateOf(2) }
    var aelLocked by remember { mutableStateOf(false) }
    var activePopup by remember { mutableStateOf<String?>(null) }
    var lastPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var timerCount by remember { mutableIntStateOf(0) }
    var aspect16x9 by remember { mutableStateOf(false) }
    var focusTriggerCount by remember { mutableIntStateOf(0) }

    val currentMode = modes[modeIndex]
    val currentShutter = shutterSteps[shutterIndex]
    val currentEv = evSteps[evIndex]
    val currentIso = isoSteps[isoIndex]
    val currentWb = wbModes[wbIndex]
    val currentDrive = driveModes[driveIndex]
    val batteryPct = remember { getBatteryPercent(context) }

    val imageCapture = remember {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build()
    }

    val executeShutter: () -> Unit = {
        if (timerCount == 0) {
            scope.launch {
                if (currentDrive == "3s") {
                    for (t in 3 downTo 1) { timerCount = t; delay(1000) }
                    timerCount = 0
                }
                val shots = if (currentDrive == "Burst") 3 else 1
                repeat(shots) {
                    takePhoto(context, imageCapture) { uri -> lastPhotoUri = uri }
                    if (shots > 1) delay(350)
                }
            }
        }
    }

    LaunchedEffect(imageCapture, currentDrive) { onRegisterShutter(executeShutter) }

    Row(Modifier.fillMaxSize().background(SonyBlack)) {
        // 1. ЛЕВАЯ КОЛОНКА SONY PHOTO PRO
        Column(
            modifier = Modifier.width(60.dp).fillMaxHeight().background(SonyBlack).padding(vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LeftSonyBtn("MENU") { activePopup = if (activePopup == "MENU") null else "MENU" }
                LeftSonyBtn("DISP") { dispMode = (dispMode + 1) % 3 }
            }

            Column(
                modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(SonyTileBg)
                    .border(1.dp, SonyGray.copy(0.4f), RoundedCornerShape(4.dp)).padding(3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Lens", color = SonyGray, fontSize = 9.sp)
                listOf("24mm", "52mm").forEach { lens ->
                    val active = selectedLens == lens
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp))
                            .background(if (active) SonyOrange else Color.Transparent)
                            .clickable { selectedLens = lens }.padding(vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(lens, color = if (active) SonyBlack else SonyWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Box(
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(4.dp)).background(SonyOrange)
                    .clickable { activePopup = if (activePopup == "MODE") null else "MODE" },
                contentAlignment = Alignment.Center
            ) {
                Text(currentMode, color = SonyBlack, fontSize = 9.sp, maxLines = 1, fontWeight = FontWeight.ExtraBold)
            }
        }
        // 2. ЦЕНТРАЛЬНЫЙ ВИДОИСКАТЕЛЬ SONY PHOTO PRO
        Column(Modifier.weight(1f).fillMaxHeight()) {
            // Верхний статус-бар Sony с процентом заряда батареи
            Row(
                modifier = Modifier.fillMaxWidth().height(22.dp).background(SonyBlack).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "[$currentMode]  JPG  ${if (aspect16x9) "16:9 9M" else "4:3 12M"}",
                    color = SonyWhite, fontSize = 10.sp, fontFamily = FontFamily.Monospace
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (aelLocked) Text("AEL*", color = SonyOrange, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(if (isManualFocus) "MF" else "AF-C", color = if (isManualFocus) SonyOrange else SonyGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("BAT $batteryPct%", color = SonyWhite, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
            }

            // Живое окно камеры + сетка + электронный уровень + рамка автофокуса
            Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black), contentAlignment = Alignment.Center) {
                RealManualCameraPreview(
                    imageCapture = imageCapture,
                    zoomRatio = if (selectedLens == "52mm") 2.0f else 1.0f,
                    isManualMode = (currentMode == "M" || currentMode == "S"),
                    iso = if (currentMode == "S") 200 else currentIso,
                    shutterSpeedStr = currentShutter,
                    evStepIndex = evIndex - 6, // от -6 до +6
                    wbMode = currentWb,
                    isManualFocus = isManualFocus,
                    focusDist = focusDistance,
                    aeLock = aelLocked,
                    focusTrigger = focusTriggerCount
                )
                if (dispMode >= 1) RuleOfThirdsGrid()
                if (dispMode == 2) HorizonLevelOverlay(rollAngle)

                // Оранжевая/зелёная рамка точечного фокуса по центру (когда выбрано Area: Center)
                if (isCenterArea) {
                    Box(
                        Modifier.size(64.dp).border(1.5.dp, if (focusTriggerCount > 0) SonyGreen else SonyOrange)
                    )
                }

                // Крупные цифры таймера по центру экрана при съёмке с задержкой 3s
                if (timerCount > 0) {
                    Text("$timerCount", color = SonyOrange, fontSize = 54.sp, fontWeight = FontWeight.ExtraBold)
                }

                // Всплывающие полоски выбора (не накладываются на ползунок MF)
                when (activePopup) {
                    "ISO" -> SonyPopupStrip(isoSteps.map { "ISO $it" }, isoIndex, { isoIndex = it; activePopup = null }, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
                    "WB" -> SonyPopupStrip(wbModes, wbIndex, { wbIndex = it; activePopup = null }, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
                    "MODE" -> SonyPopupStrip(modes, modeIndex, { modeIndex = it; activePopup = null }, Modifier.align(Alignment.BottomStart).padding(8.dp))
                    "MENU" -> SonyMenuOverlay(
                        aspect16x9 = aspect16x9,
                        onToggleAspect = { aspect16x9 = !aspect16x9 },
                        onReset = {
                            modeIndex = 3; shutterIndex = 4; evIndex = 6; isoIndex = 1; wbIndex = 0
                            isManualFocus = false; aelLocked = false; activePopup = null
                        },
                        onClose = { activePopup = null }
                    )
                }

                // Ползунок ручного фокуса MF (показывается только когда не открыты меню сверху)
                if (isManualFocus && activePopup == null) {
                    ManualFocusBar(focusDistance, { focusDistance = it }, Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp))
                }
            }

            // Фирменная шкала экспонометра Sony (-2 .. 0 .. +2) с двигающимся оранжевым курсором
            ExposureScaleBar(evOffset = evIndex - 6)

            // Нижняя строка телеметрии Xperia 5 III
            Row(
                modifier = Modifier.fillMaxWidth().height(28.dp).background(SonyBlack).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (currentMode == "M" || currentMode == "S") currentShutter else "1/125",
                    color = if (currentMode == "M" || currentMode == "S") SonyOrange else SonyWhite,
                    fontSize = 13.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold
                )
                Text("F1.5", color = SonyWhite, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                Text(
                    text = if (currentMode == "M") "M.M. ±0.0" else currentEv,
                    color = if (currentMode == "P" || currentMode == "AUTO") SonyOrange else SonyWhite,
                    fontSize = 12.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (currentMode == "M") "ISO $currentIso" else "ISO AUTO",
                    color = if (activePopup == "ISO") SonyOrange else SonyWhite,
                    fontSize = 13.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(enabled = currentMode == "M") { activePopup = if (activePopup == "ISO") null else "ISO" }
                )
            }
        }

        // 3. ПРАВАЯ ПАНЕЛЬ УПРАВЛЕНИЯ SONY ALPHA
        Column(
            modifier = Modifier.width(206.dp).fillMaxHeight().background(SonyPanel).padding(7.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Верхний барабан: в M/S крутит выдержку, в P/AUTO крутит экспокоррекцию EV
            if (currentMode == "M" || currentMode == "S") {
                SonyDialWheel(items = shutterSteps, selectedIndex = shutterIndex, onIndexChange = { shutterIndex = it })
            } else {
                SonyDialWheel(items = evSteps, selectedIndex = evIndex, onIndexChange = { evIndex = it })
            }

            // Кнопки AF-ON (запуск автофокуса) и AEL (блокировка экспозиции)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AlphaActionBtn("AF-ON", isActive = false, modifier = Modifier.weight(1f)) {
                    isManualFocus = false
                    focusTriggerCount++
                }
                AlphaActionBtn("AEL", isActive = aelLocked, modifier = Modifier.weight(1f)) { aelLocked = !aelLocked }
            }

            // Сетка 3x2 — ВСЕ 6 ПЛИТОК ЖИВЫЕ И РАБОТАЮТ
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SonyFnBox("Focus", if (isManualFocus) "MF" else "AF-C", isManualFocus, Modifier.weight(1f)) { isManualFocus = !isManualFocus }
                    SonyFnBox("Area", if (isCenterArea) "Center" else "Wide", isCenterArea, Modifier.weight(1f)) { isCenterArea = !isCenterArea }
                    SonyFnBox("Meter", if (isSpotMeter) "Spot" else "Multi", isSpotMeter, Modifier.weight(1f)) { isSpotMeter = !isSpotMeter }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SonyFnBox("Drive", currentDrive, currentDrive != "Single", Modifier.weight(1f)) { driveIndex = (driveIndex + 1) % driveModes.size }
                    SonyFnBox("WB", currentWb, activePopup == "WB" || currentWb != "AWB", Modifier.weight(1f)) { activePopup = if (activePopup == "WB") null else "WB" }
                    SonyFnBox("ISO", if (currentMode == "M") "$currentIso" else "AUTO", activePopup == "ISO", Modifier.weight(1f)) {
                        if (currentMode == "M") activePopup = if (activePopup == "ISO") null else "ISO"
                    }
                }
            }

            // Нижний ряд: Кнопка затвора + переход в Галерею
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(4.dp)).background(SonyTileBg)
                        .border(1.dp, SonyGray.copy(0.6f), RoundedCornerShape(4.dp))
                        .clickable {
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                type = "image/*"
                                lastPhotoUri?.let { setDataAndType(it, "image/*") }
                            }
                            runCatching { context.startActivity(intent) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("PLAY", color = SonyWhite, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }

                Box(
                    modifier = Modifier.size(46.dp).clip(CircleShape).border(2.dp, SonyWhite, CircleShape)
                        .padding(4.dp).clip(CircleShape).background(SonyWhite).clickable { executeShutter() }
                )
            }
        }
    }
}
