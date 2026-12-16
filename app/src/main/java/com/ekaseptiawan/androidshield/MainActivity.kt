package com.ekaseptiawan.androidshield

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var report by remember { mutableStateOf(runSecurityChecks()) }
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF55D6BE),
                    secondary = Color(0xFF80CBC4),
                    background = Color(0xFF07131F),
                    surface = Color(0xFF102334)
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    LazyColumn(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Text("ANDROID SHIELD", style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF55D6BE))
                            Text("Pusat Keamanan", style = MaterialTheme.typography.headlineMedium,
                                color = Color.White)
                            Text("Pemeriksaan keamanan dasar perangkat",
                                color = Color.LightGray)
                        }
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF123A3A)),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(18.dp)) {
                                    Text("STATUS PEMERIKSAAN", color = Color(0xFF9CEBDD))
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        if (report.any { it.status == CheckStatus.WARNING })
                                            "Perlu perhatian"
                                        else "Pemeriksaan selesai",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White
                                    )
                                    Text(
                                        "Ini pemeriksaan indikator, bukan jaminan bebas peretasan.",
                                        color = Color(0xFFD5E7E7)
                                    )
                                }
                            }
                        }
                        item {
                            Button(
                                onClick = { report = runSecurityChecks() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Text("  Periksa ulang")
                            }
                        }
                        items(report.size) { index ->
                            val item = report[index]
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF102334)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(item.title, color = Color.White,
                                            style = MaterialTheme.typography.titleMedium)
                                        Spacer(Modifier.height(4.dp))
                                        Text(item.detail, color = Color.LightGray)
                                    }
                                    Text(
                                        when (item.status) {
                                            CheckStatus.OK -> "AMAN"
                                            CheckStatus.WARNING -> "CEK"
                                            CheckStatus.INFO -> "INFO"
                                        },
                                        color = when (item.status) {
                                            CheckStatus.OK -> Color(0xFF55D6BE)
                                            CheckStatus.WARNING -> Color(0xFFFFC857)
                                            CheckStatus.INFO -> Color(0xFF90CAF9)
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                        item {
                            Text(
                                "Batasan: aplikasi biasa tidak memiliki hak untuk memblokir semua serangan, " +
                                    "memindai data privat aplikasi lain, atau mengubah proteksi inti Android. " +
                                    "Gunakan pembaruan sistem dan Google Play Protect.",
                                color = Color.LightGray,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }

    private fun runSecurityChecks(): List<SecurityCheck> {
        val keyguard = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
        val adbEnabled = runCatching {
            Settings.Global.getInt(contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
        }.getOrDefault(false)
        val developerOptions = runCatching {
            Settings.Global.getInt(contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        }.getOrDefault(false)

        return listOf(
            SecurityCheck(
                "Kunci layar",
                if (keyguard.isDeviceSecure) "Kunci layar aman telah disetel."
                else "Belum terdeteksi PIN, pola, atau sandi layar.",
                if (keyguard.isDeviceSecure) CheckStatus.OK else CheckStatus.WARNING
            ),
            SecurityCheck(
                "Patch keamanan Android",
                "Level patch: ${Build.VERSION.SECURITY_PATCH.ifBlank { "Tidak tersedia" }}. Pastikan perangkat menerima pembaruan terbaru.",
                CheckStatus.INFO
            ),
            SecurityCheck(
                "USB debugging (ADB)",
                if (adbEnabled) "ADB aktif. Matikan jika tidak sedang diperlukan."
                else "ADB tidak aktif.",
                if (adbEnabled) CheckStatus.WARNING else CheckStatus.OK
            ),
            SecurityCheck(
                "Opsi pengembang",
                if (developerOptions) "Opsi pengembang aktif; tinjau pengaturan debugging."
                else "Opsi pengembang tidak aktif.",
                if (developerOptions) CheckStatus.INFO else CheckStatus.OK
            ),
            SecurityCheck(
                "Versi Android",
                "Android API ${Build.VERSION.SDK_INT} · ${Build.VERSION.RELEASE}",
                CheckStatus.INFO
            )
        )
    }
}

private data class SecurityCheck(
    val title: String,
    val detail: String,
    val status: CheckStatus
)

private enum class CheckStatus { OK, WARNING, INFO }
