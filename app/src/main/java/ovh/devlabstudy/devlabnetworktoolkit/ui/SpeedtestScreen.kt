package ovh.devlabstudy.devlabnetworktoolkit.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

enum class SpeedPhase(val label: String) {
    IDLE("Gotowy do startu"),
    PING("Ping / opóźnienie..."),
    DOWNLOAD("Pobieranie (Download)..."),
    UPLOAD("Wysyłanie (Upload)..."),
    DONE("Gotowe")
}

data class SpeedResult(
    val pingMs: Double? = null,
    val jitterMs: Double? = null,
    val maxSpikeMs: Double? = null,
    val lossPct: Int? = null,
    val downloadMbps: Double? = null,
    val uploadMbps: Double? = null
)

@Composable
fun MetricCard(title: String, value: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier
            .width(160.dp)
            .padding(4.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall)
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SpeedGauge(value: Float, unit: String, phase: SpeedPhase, phaseProgress: Float) {
    // płynna animacja wartości (efekt licznika)
    val animatedValue by animateFloatAsState(value, tween(400, easing = FastOutSlowInEasing), label = "value")
    val animatedProgress by animateFloatAsState(phaseProgress, tween(300), label = "progress")
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "pulseAlpha"
    )
    val track = MaterialTheme.colorScheme.surfaceVariant
    val arc = MaterialTheme.colorScheme.primary
    val running = phase != SpeedPhase.IDLE && phase != SpeedPhase.DONE
    Box(modifier = Modifier.size(220.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            val stroke = Stroke(width = 22f, cap = StrokeCap.Round)
            drawArc(track, 135f, 270f, false, Offset.Zero, Size(size.width, size.height), style = stroke)
            drawArc(
                arc.copy(alpha = if (running) pulse else 1f), 135f, 270f * animatedProgress.coerceIn(0f, 1f),
                false, Offset.Zero, Size(size.width, size.height), style = stroke
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                String.format(Locale.US, "%.1f", animatedValue),
                style = MaterialTheme.typography.displayMedium
            )
            Text(unit, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ResultCard(title: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = modifier.padding(4.dp)
    ) {
        Column(Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text(unit, style = MaterialTheme.typography.labelSmall)
        }
    }
}

private fun fmt(v: Double?, digits: Int = 1) =
    v?.let { String.format(Locale.US, "%.${digits}f", it) } ?: "—"

@Composable
fun SpeedtestScreen() {
    var phase by remember { mutableStateOf(SpeedPhase.IDLE) }
    var phaseProgress by remember { mutableFloatStateOf(0f) }
    var liveValue by remember { mutableFloatStateOf(0f) }
    var liveUnit by remember { mutableStateOf("Mbps") }
    var result by remember { mutableStateOf(SpeedResult()) }
    var networkError by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val isTesting = phase != SpeedPhase.IDLE && phase != SpeedPhase.DONE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Speedtest i Analiza Łącza", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(4.dp))
        Text("Pomiary stabilności, pobierania i wysyłania", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))

        SpeedGauge(liveValue, liveUnit, phase, phaseProgress)
        Spacer(Modifier.height(8.dp))
        Text(
            phase.label,
            style = MaterialTheme.typography.titleMedium,
            color = if (phase == SpeedPhase.DONE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        if (isTesting) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { phaseProgress }, modifier = Modifier.fillMaxWidth())
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (!isTesting) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    networkError = null
                    result = SpeedResult()
                    liveValue = 0f
                    phaseProgress = 0f
                    coroutineScope.launch {
                        try {
                            runFullSpeedTest(
                                onPhase = { p, unit ->
                                    phase = p; phaseProgress = 0f; liveUnit = unit
                                    if (p == SpeedPhase.DOWNLOAD || p == SpeedPhase.UPLOAD) liveValue = 0f
                                },
                                onProgress = { progress, live ->
                                    phaseProgress = progress
                                    live?.let { liveValue = it.toFloat() }
                                },
                                onResult = { result = it }
                            )
                            phase = SpeedPhase.DONE
                            phaseProgress = 1f
                            liveValue = (result.downloadMbps ?: 0.0).toFloat()
                            liveUnit = "Mbps ↓"
                        } catch (e: CancellationException) {
                            phase = SpeedPhase.IDLE
                            throw e
                        } catch (error: Exception) {
                            networkError = networkErrorMessage(error, "test łącza")
                            phase = SpeedPhase.IDLE
                        }
                    }
                }
            },
            enabled = !isTesting,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isTesting) "Trwa test łączności..." else "Uruchom Pełny Speedtest")
        }

        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth()) {
            ResultCard("Ping", fmt(result.pingMs), "ms", Modifier.weight(1f))
            ResultCard("Jitter", fmt(result.jitterMs, 2), "ms", Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth()) {
            ResultCard("Download", fmt(result.downloadMbps), "Mbps", Modifier.weight(1f))
            ResultCard("Upload", fmt(result.uploadMbps), "Mbps", Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth()) {
            ResultCard("Maks. skok", fmt(result.maxSpikeMs), "ms", Modifier.weight(1f))
            ResultCard("Utrata pakietów", result.lossPct?.toString() ?: "—", "%", Modifier.weight(1f))
        }

        Spacer(Modifier.height(8.dp))
        val report = """
            DevLab Network Toolkit — test łącza
            Średni ping: ${fmt(result.pingMs)} ms
            Jitter: ${fmt(result.jitterMs, 2)} ms
            Maksymalny skok: ${fmt(result.maxSpikeMs)} ms
            Utrata pakietów: ${result.lossPct?.let { "$it%" } ?: "—"}
            Pobieranie: ${fmt(result.downloadMbps)} Mbps
            Wysyłanie: ${fmt(result.uploadMbps)} Mbps
            ${networkError.orEmpty()}
        """.trimIndent()
        ResultActions(
            report = report,
            enabled = networkError != null || result.pingMs != null || result.downloadMbps != null || result.uploadMbps != null
        )
        networkError?.let {
            Spacer(Modifier.height(8.dp))
            DiagnosticResultRow(it)
        }
    }
}

/** Samples [counter] every 250 ms and reports live Mbps + time-based progress. */
private suspend fun monitorThroughput(
    counter: AtomicLong,
    durationMs: Long,
    onProgress: suspend (Float, Double?) -> Unit
) {
    val start = System.currentTimeMillis()
    var lastBytes = 0L
    var lastTime = start
    while (true) {
        delay(250)
        val now = System.currentTimeMillis()
        val bytes = counter.get()
        val dt = (now - lastTime) / 1000.0
        val mbps = if (dt > 0) (bytes - lastBytes) * 8 / 1_000_000.0 / dt else 0.0
        lastBytes = bytes; lastTime = now
        val progress = ((now - start).toFloat() / durationMs).coerceIn(0f, 1f)
        withContext(Dispatchers.Main) { onProgress(progress, mbps) }
        if (now - start >= durationMs) break
    }
}

suspend fun runFullSpeedTest(
    onPhase: (SpeedPhase, String) -> Unit,
    onProgress: (Float, Double?) -> Unit,
    onResult: (SpeedResult) -> Unit
) = coroutineScope {
    var res = SpeedResult()

    // 1. Ping i stabilność
    withContext(Dispatchers.Main) { onPhase(SpeedPhase.PING, "ms") }
    withContext(Dispatchers.IO) {
        val timesMs = mutableListOf<Double>()
        var lost = 0
        val totalPings = 15
        val target = InetAddress.getByName("1.1.1.1")
        for (i in 1..totalPings) {
            val t0 = System.nanoTime()
            if (target.isReachable(500)) timesMs.add((System.nanoTime() - t0) / 1_000_000.0) else lost++
            withContext(Dispatchers.Main) {
                onProgress(i / totalPings.toFloat(), timesMs.lastOrNull())
            }
            delay(20)
        }
        if (timesMs.isNotEmpty()) {
            val jit = if (timesMs.size > 1)
                timesMs.zipWithNext { a, b -> abs(a - b) }.average() else 0.0
            res = res.copy(
                pingMs = timesMs.average(), jitterMs = jit, maxSpikeMs = timesMs.max(),
                lossPct = (lost * 100) / totalPings
            )
        } else res = res.copy(lossPct = 100)
    }
    withContext(Dispatchers.Main) { onResult(res) }

    // 2. Download (4 wątki, 5 s)
    withContext(Dispatchers.Main) { onPhase(SpeedPhase.DOWNLOAD, "Mbps ↓") }
    val dlBytes = AtomicLong(0)
    val dlStart = System.currentTimeMillis()
    val monitorDl = launch { monitorThroughput(dlBytes, 5000, onProgress) }
    withContext(Dispatchers.IO) {
        (1..4).map {
            async {
                try {
                    val conn = URL("https://speed.cloudflare.com/__down?bytes=50000000")
                        .openConnection() as HttpURLConnection
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0")
                    conn.connectTimeout = 4000
                    conn.readTimeout = 6000
                    conn.inputStream.use { s ->
                        val buf = ByteArray(32768)
                        val taskStart = System.currentTimeMillis()
                        var r: Int
                        while (s.read(buf).also { r = it } != -1) {
                            dlBytes.addAndGet(r.toLong())
                            if (System.currentTimeMillis() - taskStart >= 5000) break
                        }
                    }
                    conn.disconnect()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {}
            }
        }.awaitAll()
    }
    monitorDl.cancel()
    val dlSec = (System.currentTimeMillis() - dlStart) / 1000.0
    if (dlBytes.get() > 0 && dlSec > 0) {
        res = res.copy(downloadMbps = dlBytes.get() * 8 / 1_000_000.0 / dlSec)
    }
    withContext(Dispatchers.Main) { onResult(res); onProgress(1f, res.downloadMbps) }

    // 3. Upload (4 s)
    withContext(Dispatchers.Main) { onPhase(SpeedPhase.UPLOAD, "Mbps ↑") }
    val ulBytes = AtomicLong(0)
    val monitorUl = launch { monitorThroughput(ulBytes, 4000, onProgress) }
    val ulStart = System.currentTimeMillis()
    withContext(Dispatchers.IO) {
        try {
            val payload = ByteArray(32768)
            val conn = URL("https://speed.cloudflare.com/__up").openConnection() as HttpURLConnection
            conn.doOutput = true
            conn.requestMethod = "POST"
            conn.setRequestProperty("User-Agent", "Mozilla/5.0")
            conn.setRequestProperty("Content-Type", "application/octet-stream")
            conn.setChunkedStreamingMode(32768)
            conn.connectTimeout = 4000
            conn.readTimeout = 6000
            conn.outputStream.use { os ->
                val t0 = System.currentTimeMillis()
                while (System.currentTimeMillis() - t0 < 4000) {
                    os.write(payload)
                    ulBytes.addAndGet(payload.size.toLong())
                }
                os.flush()
            }
            conn.disconnect()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {}
    }
    monitorUl.cancel()
    val ulSec = (System.currentTimeMillis() - ulStart) / 1000.0
    if (ulBytes.get() > 0 && ulSec > 0) {
        res = res.copy(uploadMbps = ulBytes.get() * 8 / 1_000_000.0 / ulSec)
    }
    withContext(Dispatchers.Main) { onResult(res); onProgress(1f, res.uploadMbps) }
}