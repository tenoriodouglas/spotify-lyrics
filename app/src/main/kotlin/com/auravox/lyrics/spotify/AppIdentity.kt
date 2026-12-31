package com.auravox.lyrics.spotify

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

/** What Spotify checks against its dashboard: the package name and the SHA-1 of the installed signature. */
data class AppIdentity(val packageName: String, val fingerprints: List<String>) {
    companion object {
        /** More than one fingerprint means the signing key was rotated; Spotify may look at either. */
        @Suppress("DEPRECATION", "PackageManagerGetSignatures") // reports the original key after a rotation; only displayed
        fun of(context: Context): AppIdentity {
            val name = context.packageName
            val manager = context.packageManager
            val original = manager.getPackageInfo(name, PackageManager.GET_SIGNATURES).signatures?.toList().orEmpty()
            val current = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                manager.getPackageInfo(name, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo?.apkContentsSigners?.toList().orEmpty()
            } else {
                emptyList()
            }
            return AppIdentity(name, (original + current).map { sha1(it.toByteArray()) }.distinct())
        }

        internal fun sha1(certificate: ByteArray): String =
            MessageDigest.getInstance("SHA-1").digest(certificate).joinToString(":") { "%02X".format(it) }
    }
}
