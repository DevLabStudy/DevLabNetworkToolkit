package ovh.devlabstudy.devlabnetworktoolkit.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

data class HttpInspection(
    val status: String,
    val elapsed: String,
    val headers: List<String>,
)

@Composable
fun HttpInspectorScreen() {
    var address by remember { mutableStateOf("https://devlabstudy.ovh") }
    var result by remember { mutableStateOf<HttpInspection?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val (recentTargets, rememberTarget) = rememberRecentTargets("http_targets")

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("HTTP Inspector", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Sprawdź kod odpowiedzi, czas i nagłówki serwera.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Adres URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        RecentTargetChips(recentTargets, onSelect = { address = it })
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                isLoading = true
                result = null
                error = null
                rememberTarget(address)
                haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                scope.launch {
                    runCatching { inspectHttp(address) }
                        .onSuccess { result = it }
                        .onFailure { error = networkErrorMessage(it, "sprawdzanie adresu HTTP") }
                    isLoading = false
                }
            },
            enabled = !isLoading && address.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLoading) "Sprawdzanie..." else "Sprawdź adres")
        }
        Spacer(Modifier.height(16.dp))
        if (isLoading) {
            DiagnosticLoadingIndicator("Oczekiwanie na odpowiedź serwera…")
            Spacer(Modifier.height(12.dp))
        }
        error?.let {
            DiagnosticResultRow(it)
        }
        result?.let { inspection ->
            ResultActions(
                report = "HTTP Inspector: $address\n${inspection.status}\n${inspection.elapsed}\nNagłówki:\n${inspection.headers.joinToString("\n")}",
                enabled = true
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { DiagnosticResultRow(inspection.status) }
                item { DiagnosticResultRow(inspection.elapsed) }
                item { Text("Nagłówki", style = MaterialTheme.typography.titleMedium) }
                items(inspection.headers) { header -> DiagnosticResultRow(header) }
            }
        }
    }
}

private suspend fun inspectHttp(address: String): HttpInspection = withContext(Dispatchers.IO) {
    val normalized = if (address.startsWith("http://") || address.startsWith("https://")) {
        address
    } else {
        "https://$address"
    }
    val connection = URL(normalized).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "GET"
        connection.instanceFollowRedirects = true
        connection.connectTimeout = 8000
        connection.readTimeout = 8000
        val startedAt = System.nanoTime()
        val statusCode = connection.responseCode
        val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000
        HttpInspection(
            status = "HTTP $statusCode ${connection.responseMessage.orEmpty()}",
            elapsed = "Czas odpowiedzi: ${elapsedMs} ms",
            headers = connection.headerFields
                .filterKeys { it != null }
                .flatMap { (key, values) -> values.map { "$key: $it" } }
                .sorted(),
        )
    } finally {
        connection.disconnect()
    }
}

@Composable
fun PublicIpScreen() {
    var publicIp by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Publiczne IP", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Adres IPv4 widoczny dla zewnętrznych usług.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                isLoading = true
                error = null
                publicIp = null
                haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                scope.launch {
                    runCatching { fetchPublicIp() }
                        .onSuccess { publicIp = it }
                        .onFailure { error = networkErrorMessage(it, "pobieranie publicznego adresu IP") }
                    isLoading = false
                }
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLoading) "Pobieranie..." else "Sprawdź moje IP")
        }
        Spacer(Modifier.height(20.dp))
        if (isLoading) DiagnosticLoadingIndicator("Pobieranie publicznego adresu IP…")
        publicIp?.let {
            DiagnosticResultRow("✅ Publiczne IP: $it")
            Spacer(Modifier.height(12.dp))
            ResultActions("Publiczne IP: $it", enabled = true)
        }
        error?.let { DiagnosticResultRow(it) }
    }
}

private suspend fun fetchPublicIp(): String = withContext(Dispatchers.IO) {
    val connection = URL("https://api.ipify.org").openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 8000
        connection.readTimeout = 8000
        if (connection.responseCode !in 200..299) {
            throw HttpStatusException(connection.responseCode)
        }
        connection.inputStream.bufferedReader().use { reader ->
            reader.readText().trim().ifBlank { error("Pusta odpowiedź serwera.") }
        }
    } finally {
        connection.disconnect()
    }
}
