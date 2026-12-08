package com.rajat.servicehub.ui.customer

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.*
import com.rajat.servicehub.data.AppUser

private data class Tab(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun CustomerApp(user: AppUser, onLogout: () -> Unit) {
    val nav = rememberNavController()
    val tabs = listOf(
        Tab("home", "Home", Icons.Default.Home),
        Tab("bookings", "Bookings", Icons.Default.Receipt),
        Tab("profile", "Profile", Icons.Default.Person)
    )
    val route = nav.currentBackStackEntryAsState().value?.destination?.route

    Scaffold(bottomBar = {
        if (route in tabs.map { it.route }) {
            NavigationBar {
                tabs.forEach { t ->
                    NavigationBarItem(
                        selected = route == t.route,
                        onClick = {
                            nav.navigate(t.route) {
                                popUpTo("home") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(t.icon, t.label) }, label = { Text(t.label) }
                    )
                }
            }
        }
    }) { pad ->
        NavHost(nav, "home", Modifier.padding(pad)) {
            composable("home") {
                HomeScreen(user,
                    onCategory = { id, name -> nav.navigate("category/$id/${Uri.encode(name)}") },
                    onProvider = { nav.navigate("provider/$it") })
            }
            composable("category/{id}/{name}") { e ->
                CategoryScreen(
                    e.arguments?.getString("id").orEmpty(), e.arguments?.getString("name").orEmpty(),
                    onBack = { nav.popBackStack() }, onProvider = { nav.navigate("provider/$it") })
            }
            composable("provider/{id}") { e ->
                ProviderDetailScreen(e.arguments?.getString("id").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onBook = { pid, sid -> nav.navigate("booking/$pid/$sid") })
            }
            composable("booking/{pid}/{sid}") { e ->
                BookingScreen(user, e.arguments?.getString("pid").orEmpty(), e.arguments?.getString("sid").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onDone = { id ->
                        nav.navigate("booking_detail/$id") { popUpTo("home") }
                    })
            }
            composable("booking_detail/{id}") { e ->
                BookingDetailScreen(user, e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
            }
            composable("bookings") {
                MyBookingsScreen(user, onOpen = { nav.navigate("booking_detail/$it") })
            }
            composable("profile") { CustomerProfileScreen(user, onLogout) }
        }
    }
}
