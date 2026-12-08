package com.rajat.servicehub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Timestamp
import com.rajat.servicehub.data.Status
import kotlinx.coroutines.CancellationException
import java.text.SimpleDateFormat
import java.util.Locale

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ok<T>(val v: T) : Load<T>
    data class Err(val msg: String) : Load<Nothing>
}

@Composable
fun <T> rememberLoad(key: Any?, block: suspend () -> T): State<Load<T>> =
    produceState<Load<T>>(Load.Loading, key) {
        value = Load.Loading
        value = try {
            Load.Ok(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Load.Err(e.localizedMessage ?: "Kuch gadbad hui")
        }
    }

@Composable
fun <T> LoadView(state: Load<T>, content: @Composable (T) -> Unit) {
    when (state) {
        Load.Loading -> Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() }
        is Load.Err -> Text(state.msg, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
        is Load.Ok -> content(state.v)
    }
}

fun money(d: Double): String =
    "₹" + if (d % 1.0 == 0.0) d.toInt().toString() else String.format(Locale.US, "%.2f", d)

fun fmt(ts: Timestamp): String =
    SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(ts.toDate())

fun initials(name: String): String =
    name.trim().split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }.ifBlank { "U" }

fun statusLabel(s: String): String = when (s) {
    Status.REQUESTED -> "Request bheji"
    Status.ACCEPTED -> "Accepted"
    Status.ON_THE_WAY -> "Raaste me"
    Status.STARTED -> "Kaam shuru"
    Status.COMPLETED -> "Complete"
    Status.CANCELLED -> "Cancelled"
    Status.REJECTED -> "Rejected"
    else -> s
}

@Composable
fun Avatar(name: String, size: Int = 40) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(initials(name), fontWeight = FontWeight.Medium, fontSize = (size / 3).sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
fun VerifiedBadge() {
    Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
        Text("Verified", Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
fun StatusChip(status: String) {
    val bad = status == Status.CANCELLED || status == Status.REJECTED
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (bad) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(statusLabel(status), Modifier.padding(horizontal = 8.dp, vertical = 3.dp), fontSize = 11.sp,
            color = if (bad) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, fontWeight = FontWeight.Medium, fontSize = 16.sp, modifier = Modifier.padding(vertical = 4.dp))
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(10.dp)) { Text(text) }
}

@Composable
fun ScreenHeader(title: String, onBack: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        } else Spacer(Modifier.width(8.dp))
        Text(title, fontWeight = FontWeight.Medium, fontSize = 18.sp)
    }
}

@Composable
fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(14.dp).fillMaxWidth()) {
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Medium)
        }
    }
}
