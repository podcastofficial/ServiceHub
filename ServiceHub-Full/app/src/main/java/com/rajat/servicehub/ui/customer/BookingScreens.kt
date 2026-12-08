package com.rajat.servicehub.ui.customer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Timestamp
import com.rajat.servicehub.Config
import com.rajat.servicehub.data.*
import com.rajat.servicehub.ui.*
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProviderDetailScreen(id: String, onBack: () -> Unit, onBook: (String, String) -> Unit) {
    val data by rememberLoad(id) { Triple(Repo.getProvider(id), Repo.getServices(id), Repo.getReviews(id)) }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Provider profile", onBack)
        LoadView(data) { (p, services, reviews) ->
            if (p == null) { Text("Provider nahi mila", Modifier.padding(16.dp)); return@LoadView }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Avatar(p.businessName, 56)
                        Column {
                            Text(p.businessName, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                            val avg = if (reviews.isEmpty()) "Naya provider"
                            else "★ ${String.format("%.1f", reviews.map { it.rating }.average())} · ${reviews.size} reviews"
                            Text(avg, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            VerifiedBadge()
                        }
                    }
                    if (p.bio.isNotBlank()) { Spacer(Modifier.height(8.dp)); Text(p.bio) }
                }
                item { SectionTitle("Services") }
                if (services.isEmpty()) item { Text("Abhi koi service add nahi hui.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(services) { s ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(s.title, fontWeight = FontWeight.Medium)
                                if (s.description.isNotBlank()) Text(s.description, fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(money(s.price), fontWeight = FontWeight.Medium)
                            }
                            Button(onClick = { onBook(p.uid, s.id) }) { Text("Book") }
                        }
                    }
                }
                item { SectionTitle("Reviews") }
                if (reviews.isEmpty()) item { Text("Abhi koi review nahi.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(reviews.take(5)) { r ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text("★".repeat(r.rating) + "  " + r.customerName, fontSize = 13.sp)
                            if (r.comment.isNotBlank()) Text(r.comment, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun scheduledAt(dayOffset: Int, hour: Int): Timestamp {
    val c = Calendar.getInstance()
    c.add(Calendar.DAY_OF_YEAR, dayOffset)
    c.set(Calendar.HOUR_OF_DAY, hour); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
    return Timestamp(c.time)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookingScreen(user: AppUser, providerId: String, serviceId: String, onBack: () -> Unit, onDone: (String) -> Unit) {
    val data by rememberLoad(serviceId) { Pair(Repo.getService(serviceId), Repo.getProvider(providerId)) }
    val scope = rememberCoroutineScope()
    var day by remember { mutableIntStateOf(0) }
    var hour by remember { mutableIntStateOf(12) }
    var address by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var pay by remember { mutableStateOf("COD") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Booking", onBack)
        LoadView(data) { (service, provider) ->
            if (service == null || provider == null) { Text("Service nahi mili", Modifier.padding(16.dp)); return@LoadView }
            val commission = service.price * Config.COMMISSION_PERCENT / 100.0
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column { Text(service.title, fontWeight = FontWeight.Medium); Text(provider.businessName, fontSize = 12.sp) }
                        Text(money(service.price), fontWeight = FontWeight.Medium)
                    }
                }
                SectionTitle("Date")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Aaj", "Kal", "Parso").forEachIndexed { i, l ->
                        FilterChip(selected = day == i, onClick = { day = i }, label = { Text(l) })
                    }
                }
                SectionTitle("Time slot")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 12, 14, 16, 18).forEach { h ->
                        FilterChip(selected = hour == h, onClick = { hour = h }, label = { Text("%02d:00".format(h)) })
                    }
                }
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Poora address") },
                    modifier = Modifier.fillMaxWidth(), minLines = 2)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth())
                SectionTitle("Payment")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = pay == "COD", onClick = { pay = "COD" }, label = { Text("Cash (kaam ke baad)") })
                    FilterChip(selected = pay == "UPI", onClick = { pay = "UPI" }, label = { Text("UPI (kaam ke baad)") })
                }
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", fontWeight = FontWeight.Medium)
                        Text(money(service.price), fontWeight = FontWeight.Medium)
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                if (busy) CircularProgressIndicator()
                else PrimaryButton("Booking confirm karo") {
                    val ts = scheduledAt(day, hour)
                    when {
                        address.isBlank() -> error = "Address daalo"
                        ts.toDate().before(java.util.Date()) -> error = "Ye slot nikal chuka, doosra chuno"
                        else -> {
                            error = null; busy = true
                            scope.launch {
                                try {
                                    val id = Repo.createBooking(Booking(
                                        customerId = user.uid, customerName = user.name, customerPhone = user.phone,
                                        providerId = provider.uid, providerName = provider.businessName,
                                        serviceId = service.id, serviceTitle = service.title,
                                        address = Address(line1 = address.trim()),
                                        scheduledAt = ts, price = service.price, commission = commission,
                                        paymentMode = pay, notes = notes.trim()
                                    ))
                                    onDone(id)
                                } catch (e: Exception) {
                                    error = e.localizedMessage; busy = false
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MyBookingsScreen(user: AppUser, onOpen: (String) -> Unit) {
    val list by remember(user.uid) { Repo.customerBookings(user.uid) }.collectAsState(initial = null)
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Meri bookings")
        val l = list
        when {
            l == null -> Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() }
            l.isEmpty() -> Text("Abhi koi booking nahi hai.", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(l) { b ->
                    Card(Modifier.fillMaxWidth().clickable { onOpen(b.id) }) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(b.serviceTitle, fontWeight = FontWeight.Medium)
                                Text("${b.providerName} · ${fmt(b.scheduledAt)}", fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(money(b.price), fontWeight = FontWeight.Medium)
                                StatusChip(b.status)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookingDetailScreen(user: AppUser, id: String, onBack: () -> Unit) {
    val booking by remember(id) { Repo.bookingFlow(id) }.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Booking details", onBack)
        val b = booking
        if (b == null) {
            Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val bad = b.status == Status.CANCELLED || b.status == Status.REJECTED
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                containerColor = if (bad) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(12.dp)) {
                    Text(statusLabel(b.status), fontWeight = FontWeight.Medium)
                    b.cancelReason?.let { Text(it, fontSize = 12.sp) }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(b.serviceTitle, fontWeight = FontWeight.Medium)
                    Text("Provider: ${b.providerName}", fontSize = 13.sp)
                    Text("Time: ${fmt(b.scheduledAt)}", fontSize = 13.sp)
                    Text("Address: ${b.address.line1}", fontSize = 13.sp)
                    Text("Payment: ${b.paymentMode} · ${money(b.price)}", fontSize = 13.sp)
                }
            }
            if (!bad) {
                SectionTitle("Status")
                val current = Status.flow.indexOf(b.status)
                Status.flow.forEachIndexed { i, s ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            if (i <= current) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked, null,
                            tint = if (i <= current) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                        )
                        Text(statusLabel(s), fontWeight = if (i == current) FontWeight.Medium else null)
                    }
                }
            }
            if (b.status == Status.REQUESTED || b.status == Status.ACCEPTED) {
                OutlinedButton(onClick = { scope.launch { runCatching { Repo.cancelBooking(b.id, "Customer ne cancel kiya") } } },
                    modifier = Modifier.fillMaxWidth()) { Text("Booking cancel karo") }
            }
            if (b.status == Status.COMPLETED && !b.reviewed) {
                SectionTitle("Review do")
                Row {
                    (1..5).forEach { i ->
                        IconButton(onClick = { rating = i }) {
                            Icon(if (i <= rating) Icons.Default.Star else Icons.Default.StarBorder, "$i star",
                                tint = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
                OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text("Comment (optional)") },
                    modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                if (busy) CircularProgressIndicator()
                else PrimaryButton("Review submit karo") {
                    busy = true
                    scope.launch {
                        try {
                            Repo.addReview(Review(bookingId = b.id, customerId = user.uid, customerName = user.name,
                                providerId = b.providerId, rating = rating, comment = comment.trim()))
                        } catch (e: Exception) { error = e.localizedMessage }
                        busy = false
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerProfileScreen(user: AppUser, onLogout: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Profile")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Avatar(user.name, 56)
                Column { Text(user.name, fontWeight = FontWeight.Medium, fontSize = 18.sp); Text(user.phone, fontSize = 13.sp) }
            }
            OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Logout") }
        }
    }
}
