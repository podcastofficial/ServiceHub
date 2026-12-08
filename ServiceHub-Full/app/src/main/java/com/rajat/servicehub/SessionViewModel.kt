package com.rajat.servicehub

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseException
import com.google.firebase.auth.*
import com.rajat.servicehub.data.AppUser
import com.rajat.servicehub.data.Repo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

sealed interface Session {
    data object Loading : Session
    data object LoggedOut : Session
    data object NeedsProfile : Session
    data class Error(val msg: String) : Session
    data class Ready(val user: AppUser) : Session
}

class SessionViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()

    private val _session = MutableStateFlow<Session>(Session.Loading)
    val session: StateFlow<Session> = _session
    val busy = MutableStateFlow(false)
    val codeSent = MutableStateFlow(false)
    val authError = MutableStateFlow<String?>(null)

    private var verificationId: String? = null
    private val listener = FirebaseAuth.AuthStateListener { refresh() }

    init { auth.addAuthStateListener(listener) }

    override fun onCleared() { auth.removeAuthStateListener(listener) }

    fun refresh() {
        viewModelScope.launch {
            val u = auth.currentUser
            if (u == null) { _session.value = Session.LoggedOut; return@launch }
            try {
                val user = Repo.getUser(u.uid)
                _session.value = if (user == null) Session.NeedsProfile else Session.Ready(user)
            } catch (e: Exception) {
                _session.value = Session.Error(e.localizedMessage ?: "Network error")
            }
        }
    }

    fun sendOtp(activity: Activity, phone: String) {
        val digits = phone.filter { it.isDigit() }.takeLast(10)
        if (digits.length != 10) { authError.value = "10 digit ka mobile number daalo"; return }
        busy.value = true
        authError.value = null
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(c: PhoneAuthCredential) { signIn(c) }
            override fun onVerificationFailed(e: FirebaseException) {
                busy.value = false
                authError.value = e.localizedMessage
            }
            override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                verificationId = id
                codeSent.value = true
                busy.value = false
            }
        }
        val opts = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(Config.COUNTRY_CODE + digits)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
            .build()
        PhoneAuthProvider.verifyPhoneNumber(opts)
    }

    fun verifyOtp(code: String) {
        val id = verificationId
        if (id == null || code.length < 6) { authError.value = "6 digit OTP daalo"; return }
        signIn(PhoneAuthProvider.getCredential(id, code))
    }

    private fun signIn(c: AuthCredential) {
        viewModelScope.launch {
            busy.value = true
            authError.value = null
            try {
                auth.signInWithCredential(c).await()
            } catch (e: Exception) {
                authError.value = e.localizedMessage
            }
            busy.value = false
        }
    }

    fun createProfile(name: String, role: String) {
        val u = auth.currentUser ?: return
        viewModelScope.launch {
            busy.value = true
            try {
                Repo.createUser(u.uid, name.trim(), u.phoneNumber.orEmpty(), role)
                refresh()
            } catch (e: Exception) {
                authError.value = e.localizedMessage
            }
            busy.value = false
        }
    }

    fun logout() {
        auth.signOut()
        codeSent.value = false
        verificationId = null
    }
}
