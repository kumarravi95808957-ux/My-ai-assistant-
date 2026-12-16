package com.myassistant.ai

import android.content.Context
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

object DesktopGmailSender {

    fun forwardToDesktopGmail(context: Context, source: String, sender: String, message: String) {
        val prefs = context.getSharedPreferences("AssistantPrefs", Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean("sync_enabled", false)
        val targetEmail = prefs.getString("desktop_email", "") ?: ""
        val webhookUrl = prefs.getString("webhook_url", "") ?: ""

        if (!isEnabled || targetEmail.isEmpty() || webhookUrl.isEmpty()) return

        thread {
            try {
                val url = URL(webhookUrl)
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                conn.doOutput = true
                conn.connectTimeout = 10000
                conn.readTimeout = 10000

                val timestamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
                val payload = JSONObject().apply {
                    put("toEmail", targetEmail)
                    put("source", source)
                    put("sender", sender)
                    put("message", message)
                    put("timestamp", timestamp)
                }

                OutputStreamWriter(conn.outputStream, "UTF-8").use { writer ->
                    writer.write(payload.toString())
                    writer.flush()
                }
                conn.responseCode
                conn.disconnect()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
