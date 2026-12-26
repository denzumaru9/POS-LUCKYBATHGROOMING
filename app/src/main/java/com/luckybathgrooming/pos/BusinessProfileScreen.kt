package com.luckybathgrooming.pos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luckybathgrooming.pos.data.repository.BusinessProfileRepository
import com.luckybathgrooming.pos.security.AuthenticatedUser
import com.luckybathgrooming.pos.security.StaffRole
import kotlinx.coroutines.launch

@Composable
fun BusinessProfileScreen(
    modifier: Modifier = Modifier,
    actor: AuthenticatedUser,
    repository: BusinessProfileRepository,
    onBack: () -> Unit
) {
    val profile by repository.observeProfile(actor).collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val manager = actor.role in setOf(StaffRole.ADMIN, StaffRole.CREATOR)
    var businessName by remember { mutableStateOf("Lucky Cat Care") }
    var address by remember { mutableStateOf("Jl. Situdarma No. 2, Kel. Cijagra, Kec. Lengkong") }
    var phone by remember { mutableStateOf("083820592907") }
    var email by remember { mutableStateOf("Luckybathgrooming@gmail.com") }
    var bankAccount by remember { mutableStateOf("") }
    var receiptFooter by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(profile) {
        profile?.let {
            businessName = it.businessName
            address = it.address
            phone = it.phone
            email = it.email
            bankAccount = it.bankAccount
            receiptFooter = it.receiptFooter
        }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton(onClick = onBack) { Text("Kembali") }
            Text("Profil Usaha", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Text("Informasi ini tampil pada faktur/struk dan laporan. Data disimpan lokal pada perangkat serta masuk ke workbook backup.")
        if (!manager) {
            Text("Hanya Admin/Creator yang dapat mengubah profil usaha.")
        } else {
            OutlinedTextField(businessName, { businessName = it }, label = { Text("Nama usaha *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(address, { address = it }, label = { Text("Alamat") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            OutlinedTextField(phone, { phone = it }, label = { Text("Telepon") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(bankAccount, { bankAccount = it }, label = { Text("Nomor rekening bank / detail pembayaran") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            OutlinedTextField(receiptFooter, { receiptFooter = it }, label = { Text("Catatan kaki struk") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            Button(
                enabled = !saving && businessName.isNotBlank(),
                onClick = {
                    scope.launch {
                        saving = true
                        try {
                            repository.save(
                                actor = actor,
                                businessName = businessName,
                                address = address,
                                phone = phone,
                                email = email,
                                bankAccount = bankAccount,
                                receiptFooter = receiptFooter,
                                nowEpochMillis = System.currentTimeMillis()
                            )
                            message = "Profil usaha berhasil disimpan."
                        } catch (error: Exception) {
                            message = error.message ?: "Profil usaha gagal disimpan."
                        } finally {
                            saving = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (saving) "Menyimpan..." else "Simpan profil usaha") }
        }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.primary)
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Selesai") }
    }
}
