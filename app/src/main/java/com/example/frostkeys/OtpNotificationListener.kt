package com.example.frostkeys

import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class OtpNotificationListener : NotificationListenerService() {

    companion object {
        const val ACTION_OTP_RECEIVED = "com.example.frostkeys.ACTION_OTP_RECEIVED"
        const val EXTRA_OTP_CODE = "otp_code"

        private val otpKeywords = listOf(
            "otp", "one-time", "one time", "verification", "verify", "code",
            "passcode", "pin", "login", "sign in", "signin", "security", "auth",
            "confirm", "2fa", "mfa", "password", "g-", "whatsapp", "bank", "upi"
        )

        private val explicitCodeRegex = Regex(
            "(?i)(?:otp|code|pin|passcode|verification|g-)[\\s:\\-is#]*([0-9]{4,8})"
        )
        private val genericDigitsRegex = Regex("\\b([0-9]{4,8})\\b")

        fun extractOtp(text: String): String? {
            if (text.isBlank()) return null
            val lower = text.lowercase()
            val hasKeyword = otpKeywords.any { lower.contains(it) }

            explicitCodeRegex.find(text)?.groupValues?.getOrNull(1)?.let { code ->
                if (!looksLikeYear(code)) return code
            }

            if (hasKeyword) {
                genericDigitsRegex.findAll(text).forEach { match ->
                    val candidate = match.groupValues[1]
                    if (!looksLikeYear(candidate)) return candidate
                }
            }
            return null
        }

        private fun looksLikeYear(code: String): Boolean {
            return code.length == 4 && (code.startsWith("19") || code.startsWith("20"))
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || !FrostPrefs.isOtpEnabled(this)) return
        if (sbn.packageName == packageName) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: ""
        val combined = "$title $bigText $text".trim()

        val code = extractOtp(combined) ?: return
        FrostPrefs.saveIncomingOtp(this, code)

        val broadcast = Intent(ACTION_OTP_RECEIVED).apply {
            setPackage(packageName)
            putExtra(EXTRA_OTP_CODE, code)
        }
        sendBroadcast(broadcast)
    }
}
