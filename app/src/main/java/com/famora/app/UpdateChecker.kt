package com.famora.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val RELEASE_API =
    "https://api.github.com/repos/crislorencenenez7-byte/FAMORA/releases/latest"

@Composable
fun FAMORAUpdateCard(activity: Activity) {
    var latestVersion by remember { mutableStateOf<String?>(null) }
    var apkUrl by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("Checking for updates...") }
    var retry by remember { mutableIntStateOf(0) }

    val currentVersion = remember(activity) {
        activity.packageManager
            .getPackageInfo(activity.packageName, 0)
            .versionName ?: "1.1.0"
    }

    LaunchedEffect(retry) {
        status = "Checking for updates..."
        latestVersion = null
        apkUrl = null

        try {
            val result = withContext(Dispatchers.IO) {
                val connection =
                    URL(RELEASE_API).openConnection() as HttpURLConnection

                try {
                    connection.requestMethod = "GET"
                    connection.connectTimeout = 10000
                    connection.readTimeout = 10000
                    connection.setRequestProperty(
                        "Accept",
                        "application/vnd.github+json"
                    )
                    connection.setRequestProperty(
                        "User-Agent",
                        "FAMORA-Android-App"
                    )

                    if (connection.responseCode != 200) {
                        throw Exception("GitHub returned ${connection.responseCode}")
                    }

                    val json = JSONObject(
                        connection.inputStream.bufferedReader().use {
                            it.readText()
                        }
                    )

                    val version = json.optString("tag_name")
                        .removePrefix("v")

                    val assets = json.optJSONArray("assets")
                    var downloadUrl: String? = null

                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val asset = assets.getJSONObject(i)
                            if (asset.optString("name") == "FAMORA.apk") {
                                downloadUrl =
                                    asset.optString("browser_download_url")
                                break
                            }
                        }
                    }

                    Pair(version, downloadUrl)
                } finally {
                    connection.disconnect()
                }
            }

            latestVersion = result.first
            apkUrl = result.second

            status = when {
                result.second.isNullOrBlank() ->
                    "Release found, but APK is not available yet."

                compareVersions(result.first, currentVersion) > 0 ->
                    "A new FAMORA version is available!"

                else ->
                    "FAMORA is up to date."
            }
        } catch (_: Exception) {
            status = "Unable to check updates. Check your internet connection."
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = NavyCard
        )
    ) {
        Column(
            modifier = Modifier.padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                "FAMORA SOFTWARE UPDATE",
                color = Gold,
                fontSize = 12.sp
            )

            Text(
                "Installed version: $currentVersion",
                color = Muted,
                fontSize = 11.sp
            )

            latestVersion?.let {
                Text(
                    "Latest version: $it",
                    color = SoftWhite,
                    fontSize = 13.sp
                )
            }

            Text(
                status,
                color = SoftWhite,
                fontSize = 13.sp
            )

            if (
                apkUrl != null &&
                latestVersion != null &&
                compareVersions(latestVersion!!, currentVersion) > 0
            ) {
                Button(
                    onClick = {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse(apkUrl)
                        )
                        activity.startActivity(intent)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold,
                        contentColor = Navy
                    )
                ) {
                    Text("DOWNLOAD UPDATE")
                }
            }

            if (status.startsWith("Unable") ||
                status.startsWith("Release found")) {
                Button(
                    onClick = { retry++ },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold,
                        contentColor = Navy
                    )
                ) {
                    Text("CHECK AGAIN")
                }
            }
        }
    }
}

private fun compareVersions(first: String, second: String): Int {
    val a = first.split(".").map { it.toIntOrNull() ?: 0 }
    val b = second.split(".").map { it.toIntOrNull() ?: 0 }
    val length = maxOf(a.size, b.size)

    for (i in 0 until length) {
        val left = a.getOrElse(i) { 0 }
        val right = b.getOrElse(i) { 0 }

        if (left != right) return left.compareTo(right)
    }

    return 0
}
