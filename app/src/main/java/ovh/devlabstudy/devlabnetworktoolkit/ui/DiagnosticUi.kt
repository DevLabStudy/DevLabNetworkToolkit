package ovh.devlabstudy.devlabnetworktoolkit.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@Composable
fun RecentTargetChips(
    targets: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (targets.isEmpty()) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        targets.forEach { target ->
            AssistChip(
                onClick = { onSelect(target) },
                label = { Text(target, maxLines = 1) }
            )
        }
    }
}

@Composable
fun rememberRecentTargets(preferencesKey: String): Pair<List<String>, (String) -> Unit> {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("diagnostic_history", Context.MODE_PRIVATE)
    }
    var targets by remember(preferences, preferencesKey) {
        mutableStateOf(readRecentTargets(preferences.getString(preferencesKey, null)))
    }
    val rememberTarget: (String) -> Unit = { target ->
        val updated = (listOf(target.trim()) + targets)
            .filter(String::isNotBlank)
            .distinctBy(String::lowercase)
            .take(5)
        targets = updated
        preferences.edit().putString(preferencesKey, JSONArray(updated).toString()).apply()
    }
    return targets to rememberTarget
}

private fun readRecentTargets(serialized: String?): List<String> {
    if (serialized.isNullOrBlank()) return emptyList()
    return runCatching {
        val json = JSONArray(serialized)
        (0 until json.length())
            .mapNotNull { json.optString(it).takeIf(String::isNotBlank) }
            .take(5)
    }.getOrElse { emptyList() }
}

@Composable
fun DiagnosticResultRow(text: String, modifier: Modifier = Modifier) {
    val normalized = text.lowercase()
    val (icon, tint, container) = when {
        listOf(
            "🔴", "❌", "błąd", "error", "nie znaleziono", "brak internetu",
            "nie można połączyć", "odrzucił połączenie", "http 4", "http 5"
        )
            .any(normalized::contains) ->
            Triple(Icons.Default.Error, MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.errorContainer)
        listOf("🟡", "⚠", "timeout", "limit czasu", "ostrzeż", "brak połączenia")
            .any(normalized::contains) ->
            Triple(Icons.Default.Warning, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.tertiaryContainer)
        listOf("🟢", "✅", "odpowiedź", "otwarty", "osiągnięty", "http 2")
            .any(normalized::contains) ->
            Triple(Icons.Default.CheckCircle, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
        else ->
            Triple(Icons.Default.Info, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surface)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun DiagnosticLoadingIndicator(label: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun ResultActions(report: String, enabled: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Raport diagnostyczny", report))
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                Toast.makeText(context, "Raport skopiowany", Toast.LENGTH_SHORT).show()
            },
            enabled = enabled,
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Kopiuj raport")
        }
        Button(
            onClick = {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, report)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Udostępnij wynik"))
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            enabled = enabled,
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Udostępnij")
        }
    }
}

fun networkErrorMessage(error: Throwable, operation: String): String = when (error) {
    is UnknownHostException ->
        "Brak internetu albo nie można odnaleźć hosta podczas: $operation. Sprawdź połączenie i adres."
    is SocketTimeoutException ->
        "Upłynął limit czasu odpowiedzi serwera podczas: $operation. Spróbuj ponownie."
    is ConnectException ->
        "Nie można połączyć się z serwerem podczas: $operation. Serwer odrzucił połączenie lub jest niedostępny."
    is HttpStatusException ->
        "Serwer odpowiedział błędem HTTP ${error.statusCode} podczas: $operation."
    is IOException ->
        "Błąd komunikacji sieciowej podczas: $operation. ${error.localizedMessage ?: "Brak szczegółów."}"
    else ->
        "Nie udało się wykonać operacji „$operation”. ${error.localizedMessage ?: "Brak szczegółów."}"
}

class HttpStatusException(val statusCode: Int) : IOException("HTTP $statusCode")
