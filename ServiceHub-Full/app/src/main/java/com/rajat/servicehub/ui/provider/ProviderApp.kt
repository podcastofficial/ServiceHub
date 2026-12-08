package com.rajat.servicehub.ui.provider

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajat.servicehub.data.*
import com.rajat.servicehub.ui.*
import kotlinx.coroutines.launch

@Composable
fun ProviderApp(user: AppUser, onLogout: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val labels = listOf("Dashboard", "Jobs", "Services", "Profile")
    val icons = listOf(Icons.Default.Dashboard, Icons.Default.Work, Icons.Default.Build, Icons.Default.Person)

    Scaffold(bottomBar = {
        NavigationBar {
            labels.forEachIndexed { i, l ->
                NavigationBarItem(selected = tab == i, onClick = { tab = i },
                    icon = { Icon(icons[i], l) }, label = { Text(l) })
            }
        }
    }) { pad ->
        Box(Modifier.padding(pad)) {
            when (tab) {
                0 -> DashboardScreen(user)
                1 -> JobsScreen(user)
                2 -> ServicesScreen(user)
                else -> ProviderProfileScreen(user, onLogout)
            }
        }
    }
}

@Composable
fun DashboardScreen(user: AppUser) {
    val provider by remember(user.uid) { Repo.providerFlow(user.uid) }.collectAsState(initial = null)
    val jobs by remember(user.uid) { Repo.providerBookings(user.uid) }.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val pending = jobs.count { it.status == Status.REQUESTED }
    val active = jobs.count { it.status in listOf(Status.ACCEPTED, Status.ON_THE_WAY, Status.STARTED) }
    val done = jobs.filter { it.status == Status.COMPLETED }
    val earnings = done.sumOf { it.price - it.commission }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Dashboard")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            provider?.let { p ->
                if (p.kycStatus != "APPROVED") {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                        Text("KYC status: ${p.kycStatus}. Approve hone tak customers ko tum nahi dikhoge.",
                            Modifier.padding(12.dp), fontSize = 13.sp)
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (p.online) "Tum Online ho" else "Tum Offline ho", fontWeight = FontWeight.Medium)
                            Text("Online hone par customers ko 'Online' dikhta hai", fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = p.online, onCheckedChange = { v ->
                            scope.launch { runCatching { Repo.setOnline(user.uid, v) } }
                        })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("Naye requests", "$pending", Modifier.weight(1f))
                MetricCard("Chal rahe jobs", "$active", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("Complete jobs", "${done.size}", Modifier.weight(1f))
                MetricCard("Kamai", money(earnings), Modifier.weight(1f))
            }
            provider?.let { MetricCard("Wallet balance", money(it.walletBalance), Modifier.fillMaxWidth()) }
        }
    }
}

@Composable
fun JobsScreen(user: AppUser) {
    val jobs by remember(user.uid) { Repo.providerBookings(user.uid) }.collectAsState(initial = null)
    val scope = rememberCoroutineScope()

    fun move(b: Booking, s: String) = scope.launch { runCatching { Repo.updateStatus(b, s) } }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Jobs")
        val list = jobs
        when {
            list == null -> Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() }
            list.isEmpty() -> Text("Abhi koi job request nahi aayi.", Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(list) { b ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(b.serviceTitle, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                StatusChip(b.status)
                            }
                            Text("${b.customerName} · ${b.customerPhone}", fontSize = 13.sp)
                            Text(fmt(b.scheduledAt), fontSize = 13.sp)
                            Text(b.address.line1, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (b.notes.isNotBlank()) Text("Note: ${b.notes}", fontSize = 12.sp)
                            Text("${money(b.price)} · ${b.paymentMode} · commission ${money(b.commission)}", fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                when (b.status) {
                                    Status.REQUESTED -> {
                                        Button(onClick = { move(b, Status.ACCEPTED) }) { Text("Accept") }
                                        OutlinedButton(onClick = { move(b, Status.REJECTED) }) { Text("Reject") }
                                    }
                                    Status.ACCEPTED -> Button(onClick = { move(b, Status.ON_THE_WAY) }) { Text("Raaste me hu") }
                                    Status.ON_THE_WAY -> Button(onClick = { move(b, Status.STARTED) }) { Text("Kaam shuru") }
                                    Status.STARTED -> Button(onClick = { move(b, Status.COMPLETED) }) { Text("Kaam complete") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServicesScreen(user: AppUser) {
    val services by remember(user.uid) { Repo.ownServicesFlow(user.uid) }.collectAsState(initial = emptyList())
    val cats by rememberLoad(Unit) { Repo.getCategories() }
    val scope = rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Meri services")
            if (services.isEmpty()) {
                Text("Abhi koi service nahi hai. + dabake add karo.", Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(services) { s ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(s.title, fontWeight = FontWeight.Medium)
                                Text(money(s.price))
                            }
                            IconButton(onClick = { scope.launch { runCatching { Repo.deleteService(s.id) } } }) {
                                Icon(Icons.Default.Delete, "Delete")
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(onClick = { showAdd = true }, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
            Icon(Icons.Default.Add, "Service add karo")
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("") }
        var catId by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Nayi service") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Service ka naam") }, singleLine = true)
                    OutlinedTextField(desc, { desc = it }, label = { Text("Description (optional)") })
                    OutlinedTextField(price, { price = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Price (₹)") }, singleLine = true)
                    Text("Category", fontSize = 13.sp)
                    (cats as? Load.Ok)?.v?.let { list ->
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            list.forEach { c ->
                                FilterChip(selected = catId == c.id, onClick = { catId = c.id }, label = { Text(c.name) })
                            }
                        }
                        if (list.isEmpty()) Text("Pehle customer home se sample categories add karo.", fontSize = 12.sp)
                    }
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val p = price.toDoubleOrNull()
                    if (title.isBlank() || p == null || catId.isBlank()) { error = "Naam, price aur category zaroori hai"; return@TextButton }
                    scope.launch {
                        try {
                            Repo.addService(Service(providerId = user.uid, providerName = user.name, categoryId = catId,
                                title = title.trim(), description = desc.trim(), price = p))
                            showAdd = false
                        } catch (e: Exception) { error = e.localizedMessage }
                    }
                }) { Text("Add karo") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ProviderProfileScreen(user: AppUser, onLogout: () -> Unit) {
    val data by rememberLoad(user.uid) { Repo.getProvider(user.uid) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Profile")
        LoadView(data) { p ->
            var name by remember { mutableStateOf(p?.businessName ?: user.name) }
            var bio by remember { mutableStateOf(p?.bio.orEmpty()) }
            var city by remember { mutableStateOf(p?.city.orEmpty()) }
            var msg by remember { mutableStateOf<String?>(null) }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${user.phone} · KYC: ${p?.kycStatus ?: "-"}", fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(name, { name = it }, label = { Text("Business ka naam") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(bio, { bio = it }, label = { Text("Apne baare me") }, minLines = 2,
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(city, { city = it }, label = { Text("City") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth())
                msg?.let { Text(it, fontSize = 13.sp) }
                PrimaryButton("Save karo", enabled = name.isNotBlank()) {
                    scope.launch {
                        msg = try { Repo.updateProviderProfile(user.uid, name.trim(), bio.trim(), city.trim()); "Save ho gaya" }
                        catch (e: Exception) { e.localizedMessage }
                    }
                }
                OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Logout") }
            }
        }
    }
}
