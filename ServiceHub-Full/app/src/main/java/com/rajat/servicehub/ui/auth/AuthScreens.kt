package com.rajat.servicehub.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajat.servicehub.Config
import com.rajat.servicehub.SessionViewModel
import com.rajat.servicehub.ui.PrimaryButton

private fun Context.findActivity(): Activity {
    var c = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    error("Activity nahi mili")
}

@Composable
fun LoginScreen(vm: SessionViewModel) {
    val activity = LocalContext.current.findActivity()
    val busy by vm.busy.collectAsState()
    val codeSent by vm.codeSent.collectAsState()
    val error by vm.authError.collectAsState()
    var phone by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text("ServiceHub", fontSize = 30.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
        Text("Ghar baithe har service", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(32.dp))

        OutlinedTextField(
            value = phone, onValueChange = { phone = it.filter(Char::isDigit).take(10) },
            label = { Text("Mobile number") }, prefix = { Text(Config.COUNTRY_CODE + " ") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true, enabled = !codeSent, modifier = Modifier.fillMaxWidth()
        )
        if (codeSent) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = otp, onValueChange = { otp = it.filter(Char::isDigit).take(6) },
                label = { Text("OTP") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
        }
        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
        }
        Spacer(Modifier.height(20.dp))
        if (busy) CircularProgressIndicator()
        else if (!codeSent) PrimaryButton("OTP bhejo") { vm.sendOtp(activity, phone) }
        else PrimaryButton("Verify karo") { vm.verifyOtp(otp) }
    }
}

@Composable
fun ProfileSetupScreen(vm: SessionViewModel) {
    val busy by vm.busy.collectAsState()
    val error by vm.authError.collectAsState()
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("CUSTOMER") }

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Profile banao", fontSize = 24.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Naam / Business ka naam") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        Text("Tum kya ho?", fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = role == "CUSTOMER", onClick = { role = "CUSTOMER" }, label = { Text("Customer") })
            FilterChip(selected = role == "PROVIDER", onClick = { role = "PROVIDER" }, label = { Text("Service provider") })
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
        Spacer(Modifier.height(24.dp))
        if (busy) CircularProgressIndicator()
        else PrimaryButton("Aage badho", enabled = name.isNotBlank()) { vm.createProfile(name, role) }
    }
}
