package com.luckybathgrooming.pos.security

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun AuthGateScreen(
    loading: Boolean,
    hasUsers: Boolean,
    authRepository: AuthRepository,
    onAuthenticated: (AuthenticatedUser) -> Unit
) {
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("LuckyPet POS", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(if (hasUsers) "Masuk ke akun petugas" else "Penyiapan awal • Buat akun Admin")
        Spacer(Modifier.height(20.dp))
        if (loading || busy) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Memproses autentikasi…")
            }
        }
        else {
            if (!hasUsers) {
                OutlinedTextField(displayName, { displayName = it }, label = { Text("Nama Admin") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(8.dp))
            }
            OutlinedTextField(username, { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(password, { password = it }, label = { Text("Kata sandi") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = true)
            if (!hasUsers) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(confirmPassword, { confirmPassword = it }, label = { Text("Ulangi kata sandi") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                message = ""
                busy = true
                scope.launch {
                    try {
                        if (!hasUsers) {
                            require(password == confirmPassword) { "Konfirmasi kata sandi tidak sama." }
                            val now = System.currentTimeMillis()
                            authRepository.createFirstAdmin(displayName, username, password.toCharArray(), now)
                            // First-admin setup must also establish the same trusted in-memory session
                            // as an ordinary login; never manufacture an AuthenticatedUser in the UI.
                            when (val result = authRepository.login(username, password.toCharArray(), now)) {
                                is LoginResult.Success -> onAuthenticated(result.user)
                                is LoginResult.Rejected -> throw IllegalStateException(result.message)
                                is LoginResult.Locked -> throw IllegalStateException("Akun terkunci setelah penyiapan awal.")
                            }
                        } else {
                            when (val result = authRepository.login(username, password.toCharArray(), System.currentTimeMillis())) {
                                is LoginResult.Success -> onAuthenticated(result.user)
                                is LoginResult.Rejected -> message = result.message
                                is LoginResult.Locked -> message = "Terlalu banyak percobaan. Coba lagi setelah " + java.text.DateFormat.getTimeInstance().format(java.util.Date(result.untilEpochMillis)) + "."
                            }
                        }
                        password = ""
                        confirmPassword = ""
                    } catch (error: Exception) {
                        message = error.message ?: "Autentikasi gagal."
                    } finally {
                        // Avoid retaining entered credentials in Compose state after any attempt.
                        password = ""
                        confirmPassword = ""
                        busy = false
                    }
                }
            }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Text(if (hasUsers) "Masuk" else "Buat Admin dan Masuk")
            }
            if (message.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(message, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(18.dp))
            Text("Data akun disimpan lokal di perangkat. Tidak ada akun atau kata sandi bawaan.")
            if (!hasUsers) Text("Gunakan kata sandi minimal 10 karakter, berisi huruf dan angka.")
        }
    }
}
