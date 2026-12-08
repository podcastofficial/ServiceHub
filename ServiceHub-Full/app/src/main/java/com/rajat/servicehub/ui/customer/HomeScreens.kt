package com.rajat.servicehub.ui.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajat.servicehub.data.AppUser
import com.rajat.servicehub.data.Category
import com.rajat.servicehub.data.Provider
import com.rajat.servicehub.data.Repo
import com.rajat.servicehub.ui.*
import kotlinx.coroutines.launch

private fun iconFor(key: String): ImageVector = when (key) {
    "plumber" -> Icons.Default.WaterDrop
    "electrician" -> Icons.Default.ElectricBolt
    "ac" -> Icons.Default.AcUnit
    "salon" -> Icons.Default.ContentCut
    "tutor" -> Icons.Default.MenuBook
    "cleaning" -> Icons.Default.CleaningServices
    else -> Icons.Default.Build
}

@Composable
fun ProviderRow(p: Provider, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable { onClick() }) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Avatar(p.businessName)
            Column(Modifier.weight(1f)) {
                Text(p.businessName, fontWeight = FontWeight.Medium)
                Text(
                    if (p.ratingCount == 0) "Naya provider" else "★ ${String.format("%.1f", p.ratingAvg)} (${p.ratingCount})",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (p.online) Text("Online", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
            VerifiedBadge()
        }
    }
}

@Composable
fun HomeScreen(user: AppUser, onCategory: (String, String) -> Unit, onProvider: (String) -> Unit) {
    var reload by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val cats by rememberLoad(reload) { Repo.getCategories() }
    val providers by rememberLoad(reload) { Repo.getApprovedProviders() }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Namaste, ${user.name.ifBlank { "bhai" }}", fontSize = 20.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, null) },
                placeholder = { Text("Service ya provider search karo") },
                shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()
            )
        }
        item { SectionTitle("Categories") }
        item {
            LoadView(cats) { list ->
                val shown = list.filter { it.name.contains(query, true) }
                if (list.isEmpty()) {
                    Column {
                        Text("Abhi koi category nahi hai.")
                        Button(onClick = { scope.launch { runCatching { Repo.seedCategories() }; reload++ } }) {
                            Text("Sample categories add karo")
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        shown.chunked(3).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { c -> CategoryTile(c, Modifier.weight(1f)) { onCategory(c.id, c.name) } }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
        item { SectionTitle("Top providers") }
        item {
            LoadView(providers) { list ->
                val shown = list.filter { it.businessName.contains(query, true) }
                if (shown.isEmpty()) Text("Abhi koi provider nahi mila.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    shown.take(10).forEach { ProviderRow(it) { onProvider(it.uid) } }
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(c: Category, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() }.padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(iconFor(c.icon), null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(4.dp))
        Text(c.name, fontSize = 12.sp)
    }
}

@Composable
fun CategoryScreen(id: String, name: String, onBack: () -> Unit, onProvider: (String) -> Unit) {
    val providers by rememberLoad(id) { Repo.getProvidersByCategory(id) }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(name, onBack)
        LoadView(providers) { list ->
            if (list.isEmpty()) {
                Text("Is category me abhi koi provider nahi hai.", Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(list) { p -> ProviderRow(p) { onProvider(p.uid) } }
            }
        }
    }
}
