package com.ekaseptiawan.androidshield

import android.app.KeyguardManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var report by remember { mutableStateOf(runSecurityChecks(this)) }
            var protected by remember { mutableStateOf(false) }
            var unlocked by remember { mutableStateOf(false) }
            var biometricMessage by remember { mutableStateOf("Perlindungan biometrik mengunci fitur di dalam Android Shield.") }

            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF55D6BE),
                    secondary = Color(0xFF80CBC4),
                    background = Color(0xFF07131F),
                    surface = Color(0xFF102334)
                )
            ) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    LazyColumn(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Text("ANDROID SHIELD", color = Color(0xFF55D6BE),
                                style = MaterialTheme.typography.labelLarge)
                            Text("Pusat Keamanan", color = Color.White,
                                style = MaterialTheme.typography.headlineMedium)
                            Text("Perlindungan perangkat · Mode tanpa root",
                                color = Color.LightGray)
                        }
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF123A3A))
                            ) {
                                Column(Modifier.padding(18.dp)) {
                                    Text("RINGKASAN KEAMANAN", color = Color(0xFF9CEBDD))
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        if (report.any { it.status == CheckStatus.WARNING })
                                            "Perlu perhatian"
                                        else "Pemeriksaan selesai",
                                        color = Color.White,
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                    Text("Temuan: ${report.count { it.status == CheckStatus.WARNING }} · Informasi: ${report.count { it.status == CheckStatus.INFO }}",
                                        color = Color(0xFFD5E7E7))
                                }
                            }
                        }
                        item {
                            Button(onClick = { report = runSecurityChecks(this@MainActivity) },
                                modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Text("  Periksa keamanan sekarang")
                            }
                        }
                        item { SectionTitle("ANTI-MALWARE") }
                        item {
                            SecurityCard(
                                "Pemeriksaan aplikasi berisiko",
                                "Android Shield versi ini belum melakukan pemindaian antivirus penuh. Periksa aplikasi melalui Google Play Protect dan hapus aplikasi yang tidak dikenal.",
                                CheckStatus.INFO
                            )
                        }
                        item { SectionTitle("NETWORK SECURITY") }
                        items(report.filter { it.group == "network" }.size) { index ->
                            val item = report.filter { it.group == "network" }[index]
                            SecurityCard(item.title, item.detail, item.status)
                        }
                        item { SectionTitle("INTRUSION DETECTION") }
                        items(report.filter { it.group == "device" }.size) { index ->
                            val item = report.filter { it.group == "device" }[index]
                            SecurityCard(item.title, item.detail, item.status)
                        }
                        item { SectionTitle("APP LOCK · BIOMETRIK") }
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF102334))
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(if (protected) "Kunci fitur: AKTIF" else "Kunci fitur: NONAKTIF",
                                        color = Color.White, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(6.dp))
                                    Text(biometricMessage, color = Color.LightGray)
                                    Spacer(Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            val canAuth = BiometricManager.from(this@MainActivity)
                                                .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                                            if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
                                                biometricMessage = "Biometrik atau kunci layar perangkat belum siap. Atur di Setelan Android."
                                            } else {
                                                val prompt = BiometricPrompt(
                                                    this@MainActivity,
                                                    ContextCompat.getMainExecutor(this@MainActivity),
                                                    object : BiometricPrompt.AuthenticationCallback() {
                                                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                                            protected = !protected
                                                            unlocked = true
                                                            biometricMessage = if (protected)
                                                                "Fitur internal Android Shield sekarang memerlukan autentikasi."
                                                            else "Kunci fitur internal dinonaktifkan."
                                                        }
                                                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                                                            biometricMessage = "Autentikasi dibatalkan atau gagal: $errString"
                                                        }
                                                    }
                                                )
                                                val info = BiometricPrompt.PromptInfo.Builder()
                                                    .setTitle("Android Shield")
                                                    .setSubtitle("Verifikasi untuk mengubah App Lock")
                                                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                                                    .build()
                                                prompt.authenticate(info)
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Lock, contentDescription = null)
                                        Text("  Verifikasi & ubah App Lock")
                                    }
                                    if (protected) {
                                        Text(if (unlocked) "Sesi fitur internal terbuka setelah autentikasi." else "Fitur terkunci.",
                                            color = Color(0xFF9CEBDD))
                                    }
                                }
                            }
                        }
                        item { SectionTitle("SECURITY MONITOR & CLOUD") }
                        item {
                            SecurityCard(
                                "Security Monitor",
                                "Pemeriksaan lokal berjalan saat tombol pemeriksaan ditekan. Pemantauan latar belakang dan notifikasi terjadwal belum diaktifkan.",
                                CheckStatus.INFO
                            )
                        }
                        item {
                            SecurityCard(
                                "Cloud Integrity",
                                "Belum terhubung ke backend Play Integrity. Integrasi memerlukan server tepercaya untuk memverifikasi token; pemeriksaan dari aplikasi saja tidak cukup.",
                                CheckStatus.INFO
                            )
                        }
                        item {
                            Text(
                                "Catatan: Android membatasi akses aplikasi biasa. Aplikasi ini tidak dapat membaca data privat aplikasi lain, memblokir seluruh serangan, atau mengunci aplikasi lain. Tidak ada jaminan perangkat 100% bebas peretasan.",
                                color = Color.LightGray,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun SectionTitle(title: String) {
    Text(title, color = Color(0xFF55D6BE), style = MaterialTheme.typography.titleSmall)
}

@androidx.compose.runtime.Composable
private fun SecurityCard(title: String, detail: String, status: CheckStatus) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF102334))
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(detail, color = Color.LightGray)
            }
            Text(
                when (status) {
                    CheckStatus.OK -> "AMAN"
                    CheckStatus.WARNING -> "CEK"
                    CheckStatus.INFO -> "INFO"
                },
                color = when (status) {
                    CheckStatus.OK -> Color(0xFF55D6BE)
                    CheckStatus.WARNING -> Color(0xFFFFC857)
                    CheckStatus.INFO -> Color(0xFF90CAF9)
                },
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

private fun runSecurityChecks(context: Context): List<SecurityCheck> {
    val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
    val adb = runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
    }.getOrDefault(false)
    val devOptions = runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
    }.getOrDefault(false)

    val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = connectivity.activeNetwork
    val capabilities = network?.let { connectivity.getNetworkCapabilities(it) }
    val hasInternet = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    val validated = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    val vpn = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
    val transport = when {
        capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi"
        capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Data seluler"
        capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet"
        vpn -> "VPN"
        else -> "Tidak terhubung / jaringan tidak diketahui"
    }

    return listOf(
        SecurityCheck("Koneksi jaringan", transport,
            if (hasInternet && validated) CheckStatus.OK else CheckStatus.WARNING, "network"),
        SecurityCheck("Validasi koneksi internet",
            if (validated) "Android menandai koneksi tervalidasi. Ini tidak membuktikan situs atau jaringan bebas ancaman."
            else "Koneksi belum tervalidasi atau tidak tersedia.",
            if (validated) CheckStatus.OK else CheckStatus.WARNING, "network"),
        SecurityCheck("Status VPN",
            if (vpn) "Transport VPN terdeteksi. Periksa apakah VPN yang digunakan tepercaya."
            else "Tidak ada transport VPN yang terdeteksi. VPN tidak wajib untuk semua jaringan.",
            CheckStatus.INFO, "network"),
        SecurityCheck("Kunci layar",
            if (keyguard.isDeviceSecure) "PIN, pola, sandi, atau biometrik perangkat tersedia."
            else "Belum ada kunci layar aman. Atur kunci layar di Setelan.",
            if (keyguard.isDeviceSecure) CheckStatus.OK else CheckStatus.WARNING, "device"),
        SecurityCheck("USB debugging (ADB)",
            if (adb) "ADB aktif. Matikan jika tidak sedang digunakan."
            else "ADB tidak aktif.",
            if (adb) CheckStatus.WARNING else CheckStatus.OK, "device"),
        SecurityCheck("Opsi pengembang",
            if (devOptions) "Opsi pengembang aktif. Tinjau pengaturan debugging."
            else "Opsi pengembang tidak aktif.",
            if (devOptions) CheckStatus.INFO else CheckStatus.OK, "device"),
        SecurityCheck("Patch keamanan Android",
            "Level patch: ${Build.VERSION.SECURITY_PATCH.ifBlank { "Tidak tersedia" }}",
            CheckStatus.INFO, "device"),
        SecurityCheck("Versi Android",
            "Android ${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}",
            CheckStatus.INFO, "device")
    )
}

private data class SecurityCheck(
    val title: String,
    val detail: String,
    val status: CheckStatus,
    val group: String
)

private enum class CheckStatus { OK, WARNING, INFO }
