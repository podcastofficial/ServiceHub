package com.rajat.servicehub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rajat.servicehub.ui.auth.LoginScreen
import com.rajat.servicehub.ui.auth.ProfileSetupScreen
import com.rajat.servicehub.ui.customer.CustomerApp
import com.rajat.servicehub.ui.provider.ProviderApp
import com.rajat.servicehub.ui.theme.ServiceHubTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ServiceHubTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Root()
                }
            }
        }
    }
}

@Composable
fun Root(vm: SessionViewModel = viewModel()) {
    val session by vm.session.collectAsState()
    Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        when (val s = session) {
            Session.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            Session.LoggedOut -> LoginScreen(vm)
            Session.NeedsProfile -> ProfileSetupScreen(vm)
            is Session.Error -> Column(Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(s.msg, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { vm.refresh() }) { Text("Dobara try karo") }
                TextButton(onClick = { vm.logout() }) { Text("Logout") }
            }
            is Session.Ready ->
                if (s.user.role == "PROVIDER") ProviderApp(s.user, vm::logout)
                else CustomerApp(s.user, vm::logout)
        }
    }
}
