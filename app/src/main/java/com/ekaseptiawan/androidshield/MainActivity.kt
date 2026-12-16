package com.ekaseptiawan.androidshield

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scheduleSecurityMonitor(this)

        setContent {
            var report by remember { mutableStateOf(runSecurityChecks(this)) }
            var apps by remember { mutableStateOf(scanVisibleApps(this)) }
            val historyDatabase = remember { SecurityHistoryDatabase.getInstance(applicationContext) }
            var history by remember { mutableStateOf(emptyList<SecurityScanHistory>()) }
            var showClearHistoryDialog by remember { mutableStateOf(false) }
            val coroutineScope = rememberCoroutineScope()
            LaunchedEffect(Unit) {
                history = historyDatabase.historyDao().getLatest()
            }
            var protectedPageOpen by remember { mutableStateOf(false) }
            var biometricMessage by remember { mutableStateOf("Halaman terlindungi hanya terbuka setelah autentikasi berhasil.") }
            var monitorMessage by remember { mutableStateOf("Aktifkan izin agar Android Shield dapat menampilkan notifikasi.") }

            val notificationPermission = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                monitorMessage = if (granted) "Izin notifikasi diberikan." else "Notifikasi belum diizinkan. Pemantauan tetap berjalan, tetapi pemberitahuan tidak dapat ditampilkan."
            }

            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF55D6BE),
                    secondary = Color(0xFF80CBC4),
                    background = Color(0xFF07131F),
                    surface = Color(0xFF102334)
                )
            ) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (showClearHistoryDialog) {
                        AlertDialog(
                            onDismissRequest = { showClearHistoryDialog = false },
                            title = { Text("Hapus semua riwayat?") },
                            text = { Text("Seluruh catatan Security History yang tersimpan di perangkat ini akan dihapus. Tindakan ini tidak dapat dibatalkan.") },
                            confirmButton = {
                                TextButton(onClick = {
                                    coroutineScope.launch {
                                        historyDatabase.historyDao().clear()
                                        history = emptyList()
                                        showClearHistoryDialog = false
                                    }
                                }) { Text("Hapus", color = Color(0xFFFF8A80)) }
                            },
                            dismissButton = {
                                TextButton(onClick = { showClearHistoryDialog = false }) { Text("Batal") }
                            }
                        )
                    }
                    LazyColumn(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Text("ANDROID SHIELD 2.1.0", color = Color(0xFF55D6BE),
                                style = MaterialTheme.typography.labelLarge)
                            Text("Pusat Keamanan", color = Color.White,
                                style = MaterialTheme.typography.headlineMedium)
                            Text("Perlindungan perangkat · Mode tanpa root", color = Color.LightGray)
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
                                        if (report.any { it.status == CheckStatus.WARNING }) "Perlu perhatian" else "Pemeriksaan selesai",
                                        color = Color.White,
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                    Text("Temuan: ${report.count { it.status == CheckStatus.WARNING }} · Aplikasi terlihat: ${apps.size}",
                                        color = Color(0xFFD5E7E7))
                                }
                            }
                        }
                        item {
                            Button(onClick = {
                                report = runSecurityChecks(this@MainActivity)
                                apps = scanVisibleApps(this@MainActivity)
                                val snapshotApps = apps
                                val snapshotReport = report
                                coroutineScope.launch {
                                    historyDatabase.historyDao().insert(
                                        SecurityScanHistory(
                                            scannedAt = System.currentTimeMillis(),
                                            visibleApps = snapshotApps.size,
                                            appsNeedingReview = snapshotApps.count { it.needsReview },
                                            sensitivePermissions = snapshotApps.sumOf { it.permissions.size },
                                            grantedSensitivePermissions = snapshotApps.sumOf { app -> app.permissions.count { it.granted } },
                                            warningChecks = snapshotReport.count { it.status == CheckStatus.WARNING }
                                        )
                                    )
                                    history = historyDatabase.historyDao().getLatest()
                                }
                            }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Text("  Periksa ulang perangkat & aplikasi")
                            }
                        }
                        item { SectionTitle("PEMINDAIAN APLIKASI") }
                        item {
                            SecurityCard(
                                "Inventaris aplikasi",
                                "Menampilkan aplikasi non-sistem yang terlihat oleh Android. Label 'perlu ditinjau' hanya indikator sumber pemasangan yang tidak diketahui, bukan bukti malware.",
                                CheckStatus.INFO
                            )
                        }
                        items(apps, key = { it.packageName }) { app ->
                            SecurityCard(
                                app.label,
                                buildString {
                                    append(app.packageName)
                                    append("\nSumber pemasangan: ")
                                    append(app.installer ?: "Tidak diketahui — tinjau manual")
                                    append("\nIndikator: ")
                                    append(
                                        when {
                                            app.installer == null && app.permissions.any { it.granted } -> "Sumber pemasangan tidak diketahui dan ada izin sensitif aktif."
                                            app.installer == null -> "Sumber pemasangan tidak diketahui."
                                            app.permissions.any { it.granted } -> "Ada izin sensitif yang saat ini diizinkan."
                                            else -> "Tidak ada indikator tinjauan dari pemeriksaan ini."
                                        }
                                    )
                                },
                                if (app.needsReview) CheckStatus.WARNING else CheckStatus.OK
                            )
                        }
                        item { SectionTitle("PERMISSION ANALYZER") }
                        item {
                            val grantedCount = apps.sumOf { app -> app.permissions.count { it.granted } }
                            SecurityCard(
                                "Ringkasan izin sensitif",
                                "Izin sensitif terdeteksi: ${apps.sumOf { it.permissions.size }} · Saat ini diizinkan: $grantedCount. Izin yang diminta tidak otomatis berarti disalahgunakan.",
                                CheckStatus.INFO
                            )
                        }
                        items(apps.filter { it.permissions.isNotEmpty() }, key = { "permission-${it.packageName}" }) { app ->
                            SecurityCard(
                                app.label,
                                app.permissions.joinToString("\n") { permission ->
                                    "${permission.category}: ${permission.label} — " +
                                        if (permission.granted) "DIIZINKAN" else "BELUM DIIZINKAN"
                                },
                                if (app.permissions.any { it.granted }) CheckStatus.WARNING else CheckStatus.INFO
                            )
                        }
                        item {
                            Text("Hanya aplikasi yang terlihat oleh Android Shield yang dapat diperiksa. Daftar izin dibatasi pada kategori sensitif terpilih; ini bukan audit seluruh izin atau bukti malware.",
                                color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                        }
                        item {
                            Text("Catatan: Android membatasi visibilitas paket. Daftar ini tidak selalu mencakup semua aplikasi; Android Shield tidak membaca data privat aplikasi lain.",
                                color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                        }
                        item { SectionTitle("SECURITY HISTORY") }
                        item {
                            SecurityCard(
                                "Riwayat pemeriksaan tersimpan",
                                "Menampilkan maksimal 50 hasil pemeriksaan terbaru di penyimpanan lokal perangkat. Data tidak dikirim ke server.",
                                CheckStatus.INFO
                            )
                        }
                        items(history, key = { "history-${it.id}" }) { record ->
                            val dateText = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                                .format(Date(record.scannedAt))
                            SecurityCard(
                                dateText,
                                "Aplikasi terlihat: ${record.visibleApps} · Perlu ditinjau: ${record.appsNeedingReview}\nIzin sensitif: ${record.sensitivePermissions} · Diizinkan: ${record.grantedSensitivePermissions}\nPemeriksaan perangkat berstatus perhatian: ${record.warningChecks}",
                                if (record.appsNeedingReview > 0 || record.warningChecks > 0) CheckStatus.WARNING else CheckStatus.OK
                            )
                        }
                        item {
                            if (history.isEmpty()) {
                                Text("Belum ada riwayat. Tekan tombol Periksa ulang untuk menyimpan hasil pertama.",
                                    color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                            } else {
                                Button(
                                    onClick = { showClearHistoryDialog = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null)
                                    Text("  Hapus semua riwayat")
                                }
                            }
                        }
                        item { SectionTitle("NETWORK SECURITY") }
                        items(report.filter { it.group == "network" }) { check ->
                            SecurityCard(check.title, check.detail, check.status)
                        }
                        item { SectionTitle("KONDISI KEAMANAN PERANGKAT") }
                        items(report.filter { it.group == "device" }) { check ->
                            SecurityCard(check.title, check.detail, check.status)
                        }
                        item { SectionTitle("APP LOCK · HALAMAN INTERNAL") }
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF102334))
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(
                                        if (protectedPageOpen) "Halaman terlindungi: TERBUKA" else "Halaman terlindungi: TERKUNCI",
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(biometricMessage, color = Color.LightGray)
                                    Spacer(Modifier.height(12.dp))
                                    if (!protectedPageOpen) {
                                        Button(onClick = {
                                            authenticateForProtectedPage(
                                                activity = this@MainActivity,
                                                onSuccess = {
                                                    protectedPageOpen = true
                                                    biometricMessage = "Autentikasi berhasil. Halaman internal sekarang terbuka."
                                                },
                                                onError = { biometricMessage = it }
                                            )
                                        }) {
                                            Icon(Icons.Default.Lock, contentDescription = null)
                                            Text("  Autentikasi untuk membuka halaman")
                                        }
                                    } else {
                                        Text("KONTEN INTERNAL", color = Color(0xFF55D6BE))
                                        Text("Halaman contoh ini hanya dirender setelah autentikasi berhasil.",
                                            color = Color.White)
                                        Spacer(Modifier.height(8.dp))
                                        Button(onClick = {
                                            protectedPageOpen = false
                                            biometricMessage = "Halaman dikunci kembali."
                                        }) { Text("Kunci halaman") }
                                    }
                                }
                            }
                        }
                        item { SectionTitle("SECURITY MONITOR OTOMATIS") }
                        item {
                            SecurityCard(
                                "WorkManager aktif",
                                "Pemeriksaan berkala dijadwalkan setiap 12 jam. Jika kunci layar aman tidak aktif atau ADB aktif, aplikasi akan mencoba mengirim notifikasi. Jadwal aktual dapat ditunda Android untuk menghemat baterai.",
                                CheckStatus.INFO
                            )
                        }
                        item {
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= 33 &&
                                        ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        monitorMessage = "Izin notifikasi sudah tersedia atau tidak diperlukan pada versi Android ini."
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Izinkan notifikasi keamanan") }
                            Text(monitorMessage, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                        }
                        item { SectionTitle("CLOUD SECURITY · PLAY INTEGRITY") }
                        item {
                            SecurityCard(
                                "Backend belum dikonfigurasi",
                                "Play Integrity memerlukan konfigurasi proyek Google Cloud/Play Console dan backend HTTPS untuk memverifikasi token. Jangan menaruh kredensial server di APK. Integrasi verifikasi belum aktif pada versi ini.",
                                CheckStatus.INFO
                            )
                        }
                        item {
                            Text(
                                "Batasan: fitur ini bukan antivirus penuh, bukan inspeksi paket jaringan, dan tidak dapat mengunci aplikasi lain. Temuan bersifat indikator awal, bukan kepastian adanya serangan.",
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

private fun authenticateForProtectedPage(activity: MainActivity, onSuccess: () -> Unit, onError: (String) -> Unit) {
    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
    if (BiometricManager.from(activity).canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
        onError("Atur biometrik atau kunci layar perangkat terlebih dahulu.")
        return
    }
    val prompt = BiometricPrompt(
        activity,
        ContextCompat.getMainExecutor(activity),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = onError("Autentikasi gagal/dibatalkan: $errString")
        }
    )
    val info = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Android Shield")
        .setSubtitle("Verifikasi untuk membuka halaman internal")
        .setAllowedAuthenticators(authenticators)
        .build()
    prompt.authenticate(info)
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
                    CheckStatus.OK -> "OK"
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

private fun scheduleSecurityMonitor(context: Context) {
    val request = PeriodicWorkRequestBuilder<SecurityMonitorWorker>(12, TimeUnit.HOURS).build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        "android_shield_periodic_security_check",
        ExistingPeriodicWorkPolicy.KEEP,
        request
    )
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
    val capabilities = connectivity.activeNetwork?.let { connectivity.getNetworkCapabilities(it) }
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
            if (validated) "Android menandai koneksi tervalidasi; ini bukan jaminan jaringan bebas ancaman."
            else "Koneksi belum tervalidasi atau tidak tersedia.",
            if (validated) CheckStatus.OK else CheckStatus.WARNING, "network"),
        SecurityCheck("Status VPN",
            if (vpn) "Transport VPN terdeteksi." else "Tidak ada transport VPN terdeteksi; VPN tidak wajib untuk semua jaringan.",
            CheckStatus.INFO, "network"),
        SecurityCheck("Kunci layar",
            if (keyguard.isDeviceSecure) "Kunci layar aman tersedia." else "Kunci layar aman belum diatur.",
            if (keyguard.isDeviceSecure) CheckStatus.OK else CheckStatus.WARNING, "device"),
        SecurityCheck("USB debugging (ADB)",
            if (adb) "ADB aktif. Matikan jika tidak sedang digunakan." else "ADB tidak aktif.",
            if (adb) CheckStatus.WARNING else CheckStatus.OK, "device"),
        SecurityCheck("Opsi pengembang",
            if (devOptions) "Opsi pengembang aktif; tinjau pengaturan debugging." else "Opsi pengembang tidak aktif.",
            if (devOptions) CheckStatus.INFO else CheckStatus.OK, "device"),
        SecurityCheck("Patch keamanan Android", "Level patch: ${Build.VERSION.SECURITY_PATCH.ifBlank { "Tidak tersedia" }}", CheckStatus.INFO, "device"),
        SecurityCheck("Versi Android", "Android ${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}", CheckStatus.INFO, "device")
    )
}

private data class SecurityCheck(
    val title: String,
    val detail: String,
    val status: CheckStatus,
    val group: String
)

private enum class CheckStatus { OK, WARNING, INFO }
