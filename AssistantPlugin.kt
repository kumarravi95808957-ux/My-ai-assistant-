package com.myassistant.ai

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import android.telephony.SmsManager
import androidx.core.app.ActivityCompat
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin
import java.net.URLEncoder

@CapacitorPlugin(name = "AssistantPlugin")
class AssistantPlugin : Plugin() {

    @PluginMethod
    fun openAccessibilitySettings(call: PluginCall) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        call.resolve()
    }

    @PluginMethod
    fun openNotificationListenerSettings(call: PluginCall) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        call.resolve()
    }

    @PluginMethod
    fun configureDesktopSync(call: PluginCall) {
        val enabled = call.getBoolean("enabled") ?: false
        val email = call.getString("email") ?: ""
        val webhookUrl = call.getString("webhookUrl") ?: ""

        val prefs = context.getSharedPreferences("AssistantPrefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("sync_enabled", enabled)
            .putString("desktop_email", email)
            .putString("webhook_url", webhookUrl)
            .apply()

        call.resolve()
    }

    @PluginMethod
    fun executeCommand(call: PluginCall) {
        val action = call.getString("action") ?: ""

        when (action) {
            "call" -> {
                var number = call.getString("number") ?: ""
                val contact = call.getString("contact") ?: ""
                if (number.isEmpty() && contact.isNotEmpty()) {
                    number = lookupPhoneNumber(contact)
                }
                if (number.isNotEmpty() && ActivityCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                    val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$number")).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                }
            }

            "whatsapp" -> {
                var phone = call.getString("phone") ?: ""
                val contact = call.getString("contact") ?: ""
                val message = call.getString("message") ?: ""
                if (phone.isEmpty() && contact.isNotEmpty()) {
                    phone = lookupPhoneNumber(contact).replace("+", "")
                    if (phone.length == 10) phone = "91$phone"
                }
                if (phone.isNotEmpty()) {
                    MyAccessibilityService.pendingWhatsAppAutoSend = true
                    val encoded = URLEncoder.encode(message, "UTF-8")
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=$phone&text=$encoded")).apply {
                        setPackage("com.whatsapp")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                }
            }

            "sms" -> {
                var phone = call.getString("phone") ?: ""
                val contact = call.getString("contact") ?: ""
                val message = call.getString("message") ?: ""
                if (phone.isEmpty() && contact.isNotEmpty()) {
                    phone = lookupPhoneNumber(contact)
                }
                if (phone.isNotEmpty() && ActivityCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED) {
                    val smsManager = context.getSystemService(SmsManager::class.java)
                    smsManager.sendTextMessage(phone, null, message, null, null)
                }
            }

            "gmail" -> {
                val to = call.getString("to") ?: ""
                val subject = call.getString("subject") ?: ""
                val body = call.getString("body") ?: ""
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:")
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(to))
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, body)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            }

            "open_app" -> {
                val appName = (call.getString("app_name") ?: "").lowercase()
                val pkgMap = mapOf(
                    "whatsapp" to "com.whatsapp",
                    "instagram" to "com.instagram.android",
                    "youtube" to "com.google.android.youtube",
                    "chrome" to "com.android.chrome",
                    "maps" to "com.google.android.apps.maps",
                    "gmail" to "com.google.android.gm",
                    "spotify" to "com.spotify.music",
                    "settings" to "com.android.settings"
                )
                val pkg = pkgMap[appName] ?: appName
                val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launchIntent != null) {
                    launchIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    context.startActivity(launchIntent)
                }
            }

            "click_text" -> {
                val text = call.getString("text") ?: ""
                MyAccessibilityService.instance?.clickNodeByText(text)
            }

            "type_text" -> {
                val text = call.getString("text") ?: ""
                MyAccessibilityService.instance?.typeText(text)
            }

            "scroll" -> {
                val dir = call.getString("direction") ?: "down"
                MyAccessibilityService.instance?.scrollScreen(dir)
            }

            "global_action" -> {
                val type = call.getString("type") ?: "back"
                MyAccessibilityService.instance?.triggerGlobal(type)
            }

            "flashlight" -> {
                val state = call.getString("state") == "on"
                try {
                    val camManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                    val cameraId = camManager.cameraIdList[0]
                    camManager.setTorchMode(cameraId, state)
                } catch (_: Exception) {}
            }
        }
        call.resolve()
    }

    private fun lookupPhoneNumber(name: String): String {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return ""
        }
        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
            arrayOf("%$name%"),
            null
        )
        cursor?.use {
            if (it.moveToFirst()) {
                return it.getString(0).replace(" ", "").replace("-", "")
            }
        }
        return ""
    }
}
