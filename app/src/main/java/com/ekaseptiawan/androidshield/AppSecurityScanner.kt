package com.ekaseptiawan.androidshield

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build

/** Pemeriksaan indikator yang terlihat oleh Android; bukan pemindai malware. */
internal data class AppScanResult(
    val packageName: String,
    val label: String,
    val installer: String?,
    val permissions: List<SensitivePermission>
) {
    val needsReview: Boolean get() = installer == null || permissions.any { it.granted }
}

internal data class SensitivePermission(
    val permission: String,
    val label: String,
    val category: String,
    val granted: Boolean
)

private data class PermissionLabel(val label: String, val category: String)

private val sensitivePermissionLabels = mapOf(
    "android.permission.CAMERA" to PermissionLabel("Kamera", "Kamera"),
    "android.permission.RECORD_AUDIO" to PermissionLabel("Mikrofon", "Mikrofon"),
    "android.permission.ACCESS_FINE_LOCATION" to PermissionLabel("Lokasi presisi", "Lokasi"),
    "android.permission.ACCESS_COARSE_LOCATION" to PermissionLabel("Lokasi perkiraan", "Lokasi"),
    "android.permission.READ_CONTACTS" to PermissionLabel("Membaca kontak", "Kontak"),
    "android.permission.WRITE_CONTACTS" to PermissionLabel("Mengubah kontak", "Kontak"),
    "android.permission.READ_CALL_LOG" to PermissionLabel("Membaca riwayat panggilan", "Telepon"),
    "android.permission.READ_PHONE_STATE" to PermissionLabel("Status perangkat/telepon", "Telepon"),
    "android.permission.READ_SMS" to PermissionLabel("Membaca SMS", "SMS"),
    "android.permission.SEND_SMS" to PermissionLabel("Mengirim SMS", "SMS"),
    "android.permission.READ_MEDIA_IMAGES" to PermissionLabel("Membaca foto", "Media"),
    "android.permission.READ_MEDIA_VIDEO" to PermissionLabel("Membaca video", "Media"),
    "android.permission.READ_MEDIA_AUDIO" to PermissionLabel("Membaca audio", "Media"),
    "android.permission.READ_EXTERNAL_STORAGE" to PermissionLabel("Membaca penyimpanan bersama", "Penyimpanan"),
    "android.permission.WRITE_EXTERNAL_STORAGE" to PermissionLabel("Menulis penyimpanan bersama", "Penyimpanan"),
    "android.permission.POST_NOTIFICATIONS" to PermissionLabel("Mengirim notifikasi", "Notifikasi"),
    "android.permission.BODY_SENSORS" to PermissionLabel("Sensor tubuh", "Sensor")
)

internal fun scanVisibleApps(context: Context): List<AppScanResult> {
    val pm = context.packageManager
    return runCatching {
        pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .asSequence()
            .filter { it.packageName != context.packageName }
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .map { info ->
                val label = runCatching { pm.getApplicationLabel(info).toString() }
                    .getOrDefault(info.packageName)
                val installer = runCatching {
                    @Suppress("DEPRECATION")
                    if (Build.VERSION.SDK_INT >= 30) {
                        pm.getInstallSourceInfo(info.packageName).installingPackageName
                    } else {
                        pm.getInstallerPackageName(info.packageName)
                    }
                }.getOrNull()
                val requested = getRequestedPermissions(pm, info.packageName)
                val permissions = requested.mapNotNull { permission ->
                    val descriptor = sensitivePermissionLabels[permission] ?: return@mapNotNull null
                    SensitivePermission(
                        permission,
                        descriptor.label,
                        descriptor.category,
                        pm.checkPermission(permission, info.packageName) == PackageManager.PERMISSION_GRANTED
                    )
                }.sortedWith(compareBy<SensitivePermission> { it.category }.thenBy { it.label })
                AppScanResult(info.packageName, label, installer, permissions)
            }
            .sortedWith(compareByDescending<AppScanResult> { it.needsReview }.thenBy { it.label.lowercase() })
            .toList()
    }.getOrDefault(emptyList())
}

@Suppress("DEPRECATION")
private fun getRequestedPermissions(pm: PackageManager, packageName: String): List<String> {
    val info = if (Build.VERSION.SDK_INT >= 33) {
        pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
    } else {
        pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
    }
    return info.requestedPermissions?.toList().orEmpty()
}
