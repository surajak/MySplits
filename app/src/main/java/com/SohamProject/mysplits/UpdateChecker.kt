package com.SohamProject.mysplits

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.Keep
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.io.File
import java.util.concurrent.TimeUnit

@Keep
data class AppVersion(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String?,
    val isForceUpdate: Boolean = false,
    val notes: String? = null
)

@Composable
fun UpdateChecker(
    currentVersionCode: Int,
    currentVersionName: String,
    onUpdateAvailable: (AppVersion) -> Unit
) {
    val checked by remember { mutableStateOf(false) }

    if (!checked) {
        androidx.compose.runtime.LaunchedEffect(Unit) {
            try {
                val db = FirebaseDatabase.getInstance()
                    .getReference("app_version")

                db.addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        if (snapshot.exists()) {
                            val data = snapshot.getValue(Map::class.java) ?: return
                            val remoteCode = data["versionCode"]?.toString()?.toIntOrNull() ?: 0
                            val remoteName = data["versionName"]?.toString() ?: ""
                            val apkUrl = data["apkUrl"]?.toString()
                            val force = data["isForceUpdate"]?.toString()?.toBoolean() ?: false
                            val notes = data["notes"]?.toString()

                            if (remoteCode > currentVersionCode) {
                                val newVersion = AppVersion(
                                    versionCode = remoteCode,
                                    versionName = remoteName,
                                    apkUrl = apkUrl,
                                    isForceUpdate = force,
                                    notes = notes
                                )
                                onUpdateAvailable(newVersion)
                            }
                        }
                    }

                    override fun onCancelled(error: DatabaseError) {
                        // Silently fail
                    }
                })
            } catch (e: Exception) {
                // Silently fail
            }
        }
    }
}

fun installApk(context: Context, apkFile: File) {
    val apkUri = androidx.core.content.FileProvider.getUriForFile(
        context,
        "${context.packageName}.provider",
        apkFile
    )

    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(apkUri, "application/vnd.android.package-archive")
        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    context.startActivity(intent)
}