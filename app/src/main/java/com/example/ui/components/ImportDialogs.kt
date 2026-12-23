package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CountryCatalog
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.GarnetSurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SmokedBurgundy
import com.example.ui.theme.WarmIvory

@Composable
fun PasteConfigDialog(
    onDismiss: () -> Unit,
    onImport: (rawText: String, name: String, countryCode: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var rawConfig by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf(CountryCatalog.infoFor("DE")) }
    var showCountryMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GarnetSurface,
        title = {
            Text(
                text = "افزودن کانفیگ WireGuard",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام دلخواه سرور (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = "${selectedCountry.flag}  ${selectedCountry.persianName} (${selectedCountry.code})",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("کشور") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { showCountryMenu = true }
                    )
                    DropdownMenu(
                        expanded = showCountryMenu,
                        onDismissRequest = { showCountryMenu = false },
                        modifier = Modifier.background(SmokedBurgundy)
                    ) {
                        CountryCatalog.selectableCountries.forEach { country ->
                            DropdownMenuItem(
                                text = { Text("${country.flag}  ${country.persianName}") },
                                onClick = {
                                    selectedCountry = country
                                    showCountryMenu = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = rawConfig,
                    onValueChange = { rawConfig = it },
                    label = { Text("متن فایل .conf") },
                    placeholder = {
                        Text(
                            text = "[Interface]\nPrivateKey = ...\nAddress = 10.64.0.2/32\n\n[Peer]\nPublicKey = ...\nEndpoint = host:51820",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp
                        )
                    },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paste_config_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onImport(rawConfig, name, selectedCountry.code)
                    onDismiss()
                },
                enabled = rawConfig.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonGlow, contentColor = WarmIvory),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("confirm_paste_config_button")
            ) {
                Text("افزودن و تست پینگ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@Composable
fun ManualServerDialog(
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        countryCode: String,
        endpoint: String,
        clientAddress: String,
        privateKey: String,
        serverPublicKey: String,
        dns: String,
        presharedKey: String
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf(CountryCatalog.infoFor("DE")) }
    var showCountryMenu by remember { mutableStateOf(false) }
    var endpoint by remember { mutableStateOf("") }
    var clientAddress by remember { mutableStateOf("10.64.0.2/32") }
    var privateKey by remember { mutableStateOf("") }
    var serverPublicKey by remember { mutableStateOf("") }
    var dns by remember { mutableStateOf("1.1.1.1") }
    var presharedKey by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GarnetSurface,
        title = {
            Text(
                text = "ثبت دستی سرور WireGuard",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام سرور") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = "${selectedCountry.flag}  ${selectedCountry.persianName}",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("کشور") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { showCountryMenu = true }
                    )
                    DropdownMenu(
                        expanded = showCountryMenu,
                        onDismissRequest = { showCountryMenu = false },
                        modifier = Modifier.background(SmokedBurgundy)
                    ) {
                        CountryCatalog.selectableCountries.forEach { country ->
                            DropdownMenuItem(
                                text = { Text("${country.flag}  ${country.persianName}") },
                                onClick = {
                                    selectedCountry = country
                                    showCountryMenu = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = { Text("Endpoint (host:port)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = clientAddress,
                    onValueChange = { clientAddress = it },
                    label = { Text("آدرس IP کلاینت") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = privateKey,
                    onValueChange = { privateKey = it },
                    label = { Text("PrivateKey") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = serverPublicKey,
                    onValueChange = { serverPublicKey = it },
                    label = { Text("Server PublicKey") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dns,
                        onValueChange = { dns = it },
                        label = { Text("DNS") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = presharedKey,
                        onValueChange = { presharedKey = it },
                        label = { Text("PSK (اختیاری)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        selectedCountry.code,
                        endpoint,
                        clientAddress,
                        privateKey,
                        serverPublicKey,
                        dns,
                        presharedKey
                    )
                    onDismiss()
                },
                enabled = endpoint.isNotBlank() && privateKey.isNotBlank() && serverPublicKey.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonGlow, contentColor = WarmIvory),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("ذخیره سرور")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
