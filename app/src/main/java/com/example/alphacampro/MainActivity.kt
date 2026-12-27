package com.example.alphacampro

import android.Manifest
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.KeyEvent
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

val SonyBlack = Color(0xFF050505)
val SonyPanel = Color(0xFF141414)
val SonyTileBg = Color(0xFF1E1E1E)
val SonyOrange = Color(0xFFFF6600)
val SonyWhite = Color(0xFFF5F5F5)
val SonyGray = Color(0xFF888888)

class MainActivity : ComponentActivity() {
    var onVolumeShutter: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        setContent {
            SonyXperiaPhotoProScreen(onRegisterShutter = { action -> onVolumeShutter = action })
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

@Composable
fun SonyXperiaPhotoProScreen(onRegisterShutter: (() -> Unit) -> Unit) {
    val context = LocalContext.current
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

    val shutterSteps = listOf("1/2000", "1/1000", "1/500", "1/250", "1/125", "1/60", "1/30", "1/15", "1/4")
    val isoSteps = listOf(50, 100, 200, 400, 800, 1600, 3200)
    val modes = listOf("AUTO", "P", "S", "M")

    var modeIndex by remember { mutableIntStateOf(3) }
    var shutterIndex by remember { mutableIntStateOf(3) }
    var isoIndex by remember { mutableIntStateOf(1) }
    var selectedLens by remember { mutableStateOf("24mm") }
    var showGrid by remember { mutableStateOf(true) }
    var aelLocked by remember { mutableStateOf(false) }
    var activeFnMenu by remember { mutableStateOf<String?>(null) }

    val currentMode = modes[modeIndex]
    val currentShutter = shutterSteps[shutterIndex]
    val currentIso = isoSteps[isoIndex]

    val imageCapture = remember {
        ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build()
    }

    LaunchedEffect(imageCapture) { onRegisterShutter { takePhoto(context, imageCapture) } }

    Row(Modifier.fillMaxSize().background(SonyBlack)) {
        Column(
            modifier = Modifier.width(64.dp).fillMaxHeight().background(SonyBlack).padding(vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LeftSonyBtn("MENU") { activeFnMenu = if (activeFnMenu == "MODE") null else "MODE" }
                LeftSonyBtn("DISP") { showGrid = !showGrid }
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
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(4.dp))
                    .background(SonyOrange).clickable { modeIndex = (modeIndex + 1) % modes.size },
                contentAlignment = Alignment.Center
            ) {
                Text(currentMode, color = SonyBlack, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(
                modifier = Modifier.fillMaxWidth().height(24.dp).background(SonyBlack).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("[$currentMode]  JPG  4:3  12M", color = SonyWhite, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                Text(if (aelLocked) "AEL *" else "AF-C", color = if (aelLocked) SonyOrange else SonyWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }

            Box(Modifier.weight(1f).fillMaxWidth().background(Color.Black)) {
                RealManualCameraPreview(
                    imageCapture = imageCapture,
                    zoomRatio = if (selectedLens == "52mm") 2.0f else 1.0f,
                    isManualMode = (currentMode == "M"),
                    iso = currentIso,
                    shutterSpeedStr = currentShutter,
                    aeLock = aelLocked
                )
                if (showGrid) RuleOfThirdsGrid()

                if (activeFnMenu == "ISO") {
                    SonyPopupStrip(
                        items = isoSteps.map { "ISO $it" },
                        selectedIndex = isoIndex,
                        onSelect = { isoIndex = it; activeFnMenu = null },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                    )
                } else if (activeFnMenu == "MODE") {
                    SonyPopupStrip(
                        items = modes,
                        selectedIndex = modeIndex,
                        onSelect = { modeIndex = it; activeFnMenu = null },
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(32.dp).background(SonyBlack).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(currentShutter, color = SonyOrange, fontSize = 13.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Text("F1.5", color = SonyWhite, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                Text("±0.0", color = SonyWhite, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                Text(
                    text = if (currentMode == "AUTO") "ISO AUTO" else "ISO $currentIso",
                    color = if (activeFnMenu == "ISO") SonyOrange else SonyWhite,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { activeFnMenu = if (activeFnMenu == "ISO") null else "ISO" }
                )
            }
        }

        Column(
            modifier = Modifier.width(210.dp).fillMaxHeight().background(SonyPanel).padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            SonyDialWheel(items = shutterSteps, selectedIndex = shutterIndex, onIndexChange = { shutterIndex = it })

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AlphaActionBtn("AF-ON", isActive = false, modifier = Modifier.weight(1f)) {}
                AlphaActionBtn("AEL", isActive = aelLocked, modifier = Modifier.weight(1f)) { aelLocked = !aelLocked }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    SonyFnBox("Focus", "AF-C", false, Modifier.weight(1f)) {}
                    SonyFnBox("Area", "Wide", false, Modifier.weight(1f)) {}
                    SonyFnBox("Meter", "Multi", false, Modifier.weight(1f)) {}
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    SonyFnBox("Drive", "Single", false, Modifier.weight(1f)) {}
                    SonyFnBox("WB", "AWB", false, Modifier.weight(1f)) {}
                    SonyFnBox("ISO", if (currentMode == "AUTO") "AUTO" else "$currentIso", activeFnMenu == "ISO", Modifier.weight(1f)) {
                        activeFnMenu = if (activeFnMenu == "ISO") null else "ISO"
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("VOL = SHUTTER", color = SonyGray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier.size(46.dp).clip(CircleShape).border(2.dp, SonyWhite, CircleShape)
                        .padding(4.dp).clip(CircleShape).background(SonyWhite).clickable { takePhoto(context, imageCapture) }
                )
            }
        }
    }
}
