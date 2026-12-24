package com.example.ui.services

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.biometrics.BiometricPrompt
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Build
import android.os.CancellationSignal
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.services.HardwareDiagnosticsHelper
import com.example.ui.components.KeyValueRow
import com.example.ui.components.ServiceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun DisplayTouchTestContent(helper: HardwareDiagnosticsHelper) {
    val result = remember { helper.checkDisplayMetrics() }
    var fullScreenPatternIndex by remember { mutableIntStateOf(-1) }
    var technicianNote by remember { mutableStateOf("") }
    var touchPoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    val patternNames = listOf("Kırmızı", "Yeşil", "Mavi", "Beyaz", "Siyah", "Gri Gradient")

    ServiceCard {
        Text("Panel Özeti", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Text(result.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(
            "Kalibrasyon ölçümü cihaz API'siyle desteklenmiyor; gizli servis kodları veya sysfs yazması kullanılmaz.",
            style = MaterialTheme.typography.bodySmall,
            color = StatusAmber
        )
    }

    ServiceCard {
        Text("Tam Ekran Renk ve Uniformity Testleri", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        patternNames.chunked(3).forEachIndexed { rowIdx, row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEachIndexed { colIdx, name ->
                    val idx = rowIdx * 3 + colIdx
                    OutlinedButton(
                        onClick = { fullScreenPatternIndex = idx },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("display_pattern_$idx"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Text(name, color = TextPrimary, maxLines = 1)
                    }
                }
            }
        }
    }

    ServiceCard {
        Text("Multi-Touch Koordinat Alanı", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CardElevated)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            touchPoints = event.changes.filter { it.pressed }.map { it.position.x to it.position.y }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (touchPoints.isEmpty()) {
                Text("Dokunmatik test için birden fazla parmakla dokunun", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            } else {
                Text(
                    "Aktif temas: ${touchPoints.size}\n" + touchPoints.joinToString(" | ") { "(${it.first.toInt()}, ${it.second.toInt()})" },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = StatusGreen
                )
            }
        }
        OutlinedTextField(
            value = technicianNote,
            onValueChange = { technicianNote = it },
            label = { Text("Ölü piksel / hayalet dokunuş notu (yerel)") },
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (fullScreenPatternIndex >= 0) {
        Dialog(
            onDismissRequest = { fullScreenPatternIndex = -1 },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val bgModifier = when (fullScreenPatternIndex) {
                0 -> Modifier.background(Color.Red)
                1 -> Modifier.background(Color.Green)
                2 -> Modifier.background(Color.Blue)
                3 -> Modifier.background(Color.White)
                4 -> Modifier.background(Color.Black)
                else -> Modifier.background(Brush.horizontalGradient(listOf(Color.Black, Color.Gray, Color.White)))
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(bgModifier)
                    .clickable {
                        fullScreenPatternIndex = if (fullScreenPatternIndex + 1 < patternNames.size) {
                            fullScreenPatternIndex + 1
                        } else {
                            -1
                        }
                    },
                contentAlignment = Alignment.TopEnd
            ) {
                IconButton(
                    onClick = { fullScreenPatternIndex = -1 },
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Tam ekran testi kapat",
                        tint = if (fullScreenPatternIndex == 3) Color.Black else Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun TorchBrightnessTestContent(helper: HardwareDiagnosticsHelper) {
    val context = LocalContext.current
    val activity = context as? Activity
    var torchOn by remember { mutableStateOf(false) }
    var torchStatus by remember { mutableStateOf(helper.checkTorchCapability().summary) }
    var windowBrightness by remember { mutableFloatStateOf(0.5f) }

    DisposableEffect(Unit) {
        onDispose {
            if (torchOn) helper.setTorchEnabled(false)
            activity?.window?.let { win ->
                val attrs = win.attributes
                attrs.screenBrightness = -1f
                win.attributes = attrs
            }
        }
    }

    ServiceCard {
        Text("El Feneri (CameraManager)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Text(torchStatus, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Button(
            onClick = {
                val target = !torchOn
                helper.setTorchEnabled(target)
                    .onSuccess {
                        torchOn = target
                        torchStatus = if (target) "El feneri açık." else "El feneri kapatıldı."
                    }
                    .onFailure {
                        torchStatus = "Fener değiştirilemedi: ${it.message}"
                    }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("torch_toggle_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = if (torchOn) StatusAmber else CrimsonAccent)
        ) {
            Icon(if (torchOn) Icons.Default.FlashlightOff else Icons.Default.FlashlightOn, contentDescription = null)
            Text(if (torchOn) "  Feneri Kapat" else "  Feneri Aç", color = TextPrimary)
        }
    }

    ServiceCard {
        Text("Pencere İçi Parlaklık Testi", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Text("Sistem parlaklık ayarı kalıcı olarak değiştirilmez.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        Slider(
            value = windowBrightness,
            onValueChange = { value ->
                windowBrightness = value
                activity?.window?.let { win ->
                    val attrs = win.attributes
                    attrs.screenBrightness = value.coerceIn(0.05f, 1f)
                    win.attributes = attrs
                }
            }
        )
        KeyValueRow("Seçili oran", "${(windowBrightness * 100).toInt()}%", monospaceValue = true)
    }

    ServiceCard {
        Text("Bildirim LED'i", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Text("Bu modelde standart Android API ile bildirim LED'i algılanmadı.", style = MaterialTheme.typography.bodySmall, color = StatusAmber)
    }
}

@Composable
fun SensorsLiveTestContent() {
    val context = LocalContext.current
    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager }
    val readings = remember { mutableStateMapOf<String, String>() }
    val sensors = remember {
        sensorManager?.let { sm ->
            listOfNotNull(
                sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER),
                sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE),
                sm.getDefaultSensor(Sensor.TYPE_LIGHT),
                sm.getDefaultSensor(Sensor.TYPE_PROXIMITY),
                sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD),
                sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            )
        }.orEmpty()
    }

    DisposableEffect(sensorManager, sensors) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                readings[event.sensor.name] = event.values.take(3).joinToString(", ") { "%.2f".format(it) }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sensors.forEach { s ->
            sensorManager?.registerListener(listener, s, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sensorManager?.unregisterListener(listener) }
    }

    ServiceCard {
        StatusPill("Ölçüm alındı / model referans aralığı gerekli", StatusAmber, StatusAmberBg)
        Text("Canlı Sensör Akışı (${sensors.size} temel sensör)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        if (sensors.isEmpty()) {
            Text("Bu cihazda temel sensör okunamadı.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        } else {
            sensors.forEach { s ->
                KeyValueRow(s.name, readings[s.name] ?: "Bekleniyor...", monospaceValue = true)
            }
        }
    }
}

@Composable
fun FingerprintTestContent(helper: HardwareDiagnosticsHelper) {
    val context = LocalContext.current
    val bioResult = remember { helper.checkBiometricHardware() }
    var promptFeedback by remember { mutableStateOf("Henüz manuel doğrulama başlatılmadı.") }

    ServiceCard {
        Text("Biyometri Donanım Durumu", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Text(bioResult.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(
            "Parmak izi şablonu veya biyometrik veri asla okunmaz/çıkarılmaz.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
        Button(
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    runCatching {
                        val executor = ContextCompat.getMainExecutor(context)
                        val prompt = BiometricPrompt.Builder(context)
                            .setTitle("MiGoat Parmak İzi Testi")
                            .setSubtitle("Yalnızca sensör doğrulama yanıtı test edilir")
                            .setNegativeButton("İptal", executor) { _, _ ->
                                promptFeedback = "Kullanıcı testi iptal etti."
                            }
                            .build()
                        prompt.authenticate(
                            CancellationSignal(),
                            executor,
                            object : BiometricPrompt.AuthenticationCallback() {
                                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                                    promptFeedback = "Biyometrik sensör doğrulamayı onayladı."
                                }
                                override fun onAuthenticationFailed() {
                                    promptFeedback = "Eşleşme sağlanamadı (tekrar deneyebilirsiniz)."
                                }
                                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                                    promptFeedback = "Hata ($errorCode): $errString"
                                }
                            }
                        )
                    }.onFailure { err ->
                        promptFeedback = "BiometricPrompt başlatılamadı: ${err.message}"
                    }
                } else {
                    promptFeedback = "BiometricPrompt Android 9+ gerektirir."
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("fingerprint_test_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
        ) {
            Text("Kullanıcı Doğrulama Testini Başlat", color = TextPrimary)
        }
        Text(promptFeedback, style = MaterialTheme.typography.bodySmall, color = StatusAmber)
    }
}

@SuppressLint("MissingPermission")
@Composable
fun AudioMicSpeakerTestContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var toneJob by remember { mutableStateOf<Job?>(null) }
    var micJob by remember { mutableStateOf<Job?>(null) }
    var micRms by remember { mutableFloatStateOf(0f) }
    var micError by remember { mutableStateOf<String?>(null) }

    fun startMicMonitoring() {
        micError = null
        micJob?.cancel()
        micJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 16000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(1024)
            val recorder = runCatching {
                AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf)
            }.getOrNull() ?: return@launch
            try {
                val buf = ShortArray(minBuf / 2)
                recorder.startRecording()
                while (isActive) {
                    val n = recorder.read(buf, 0, buf.size)
                    if (n > 0) {
                        var sumSq = 0.0
                        for (i in 0 until n) sumSq += buf[i].toDouble() * buf[i].toDouble()
                        micRms = sqrt(sumSq / n).toFloat()
                    }
                }
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                micRms = 0f
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            micError = "Mikrofon izni reddedildi; kayıt testi başlatılmadı."
        } else {
            startMicMonitoring()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            toneJob?.cancel()
            micJob?.cancel()
        }
    }

    ServiceCard {
        Text("Hoparlör Test Tonu (Güvenli Düşük Seviye 440 Hz)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Button(
            onClick = {
                if (toneJob?.isActive == true) {
                    toneJob?.cancel()
                    toneJob = null
                } else {
                    toneJob = scope.launch(Dispatchers.IO) {
                        val rate = 44100
                        val bufferSamples = rate / 10
                        val track = AudioTrack.Builder()
                            .setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                    .build()
                            )
                            .setAudioFormat(
                                AudioFormat.Builder()
                                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                    .setSampleRate(rate)
                                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                    .build()
                            )
                            .setBufferSizeInBytes(bufferSamples * 2)
                            .build()
                        val data = ShortArray(bufferSamples) { i ->
                            (sin(2.0 * PI * 440.0 * i / rate) * 4000).toInt().toShort()
                        }
                        try {
                            track.play()
                            while (isActive) {
                                track.write(data, 0, data.size)
                            }
                        } finally {
                            runCatching { track.stop() }
                            runCatching { track.release() }
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = if (toneJob?.isActive == true) StatusRed else CrimsonAccent)
        ) {
            Icon(if (toneJob?.isActive == true) Icons.Default.Stop else Icons.Default.GraphicEq, contentDescription = null)
            Text(if (toneJob?.isActive == true) "  Tonu Durdur" else "  Test Tonunu Başlat", color = TextPrimary)
        }
    }

    ServiceCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Mic, contentDescription = null, tint = if (micJob?.isActive == true) StatusRed else TextSecondary)
            Text("Mikrofon Seviye Testi (Kayıt Saklanmaz)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        }
        if (micJob?.isActive == true) {
            StatusPill("Canlı mikrofon aktif", StatusRed, StatusRedBg)
        }
        KeyValueRow("Anlık RMS Genliği", "%.0f".format(micRms), monospaceValue = true)
        micError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = StatusRed) }
        Button(
            onClick = {
                if (micJob?.isActive == true) {
                    micJob?.cancel()
                    micJob = null
                } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    startMicMonitoring()
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = if (micJob?.isActive == true) StatusAmber else CrimsonAccent)
        ) {
            Text(if (micJob?.isActive == true) "Mikrofon Testini Durdur" else "Mikrofon Testini Başlat", color = TextPrimary)
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun CameraVibrationKeysTestContent(helper: HardwareDiagnosticsHelper) {
    val context = LocalContext.current
    var cameraPermissionGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var previewEnabled by remember { mutableStateOf(false) }
    var vibStatus by remember { mutableStateOf("Titreşim testi için butona basın.") }
    var volUpChecked by remember { mutableStateOf(false) }
    var volDownChecked by remember { mutableStateOf(false) }
    var powerChecked by remember { mutableStateOf(false) }

    val camLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        cameraPermissionGranted = granted
        if (granted) previewEnabled = true
    }

    ServiceCard {
        Text("Kamera2 Önizleme Kontrolü (Fotoğraf Saklanmaz)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Button(
            onClick = {
                if (!cameraPermissionGranted) {
                    camLauncher.launch(Manifest.permission.CAMERA)
                } else {
                    previewEnabled = !previewEnabled
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
        ) {
            Text(if (previewEnabled) "Önizlemeyi Kapat" else "Kamera Önizlemesini Aç", color = TextPrimary)
        }
        if (previewEnabled && cameraPermissionGranted) {
            Camera2PreviewBox(context = context)
        }
    }

    ServiceCard {
        Text("Titreşim Motoru Testi", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Text(vibStatus, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        OutlinedButton(
            onClick = {
                helper.triggerShortVibration()
                    .onSuccess { vibStatus = "Kısa titreşim darbesi gönderildi." }
                    .onFailure { vibStatus = "Titreşim hatası: ${it.message}" }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Icon(Icons.Default.Vibration, contentDescription = null, tint = TextPrimary)
            Text("  Kısa Titreşim Gönder", color = TextPrimary)
        }
    }

    ServiceCard {
        Text("Manuel Tuş Kontrol Listesi", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Text(
            "Erişilebilirlik izni gereksiz yere istenmez; tuşları manuel doğrulayın.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = volUpChecked, onCheckedChange = { volUpChecked = it })
            Text("Ses Açma tuşu tepki veriyor", color = TextPrimary)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = volDownChecked, onCheckedChange = { volDownChecked = it })
            Text("Ses Kısma tuşu tepki veriyor", color = TextPrimary)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = powerChecked, onCheckedChange = { powerChecked = it })
            Text("Güç tuşu tepki veriyor", color = TextPrimary)
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun Camera2PreviewBox(context: Context) {
    var activeDevice by remember { mutableStateOf<CameraDevice?>(null) }
    var activeSession by remember { mutableStateOf<CameraCaptureSession?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeSession?.close() }
            runCatching { activeDevice?.close() }
        }
    }

    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(12.dp)),
        factory = { ctx ->
            TextureView(ctx).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
                        val camId = cm.cameraIdList.firstOrNull() ?: return
                        runCatching {
                            cm.openCamera(
                                camId,
                                object : CameraDevice.StateCallback() {
                                    override fun onOpened(camera: CameraDevice) {
                                        activeDevice = camera
                                        surface.setDefaultBufferSize(640, 480)
                                        val outSurface = Surface(surface)
                                        val req = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                            addTarget(outSurface)
                                        }
                                        @Suppress("DEPRECATION")
                                        camera.createCaptureSession(
                                            listOf(outSurface),
                                            object : CameraCaptureSession.StateCallback() {
                                                override fun onConfigured(session: CameraCaptureSession) {
                                                    activeSession = session
                                                    runCatching { session.setRepeatingRequest(req.build(), null, null) }
                                                }
                                                override fun onConfigureFailed(session: CameraCaptureSession) {}
                                            },
                                            null
                                        )
                                    }
                                    override fun onDisconnected(camera: CameraDevice) { camera.close() }
                                    override fun onError(camera: CameraDevice, error: Int) { camera.close() }
                                },
                                null
                            )
                        }
                    }
                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {}
                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        runCatching { activeSession?.close() }
                        runCatching { activeDevice?.close() }
                        return true
                    }
                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                }
            }
        }
    )
}
