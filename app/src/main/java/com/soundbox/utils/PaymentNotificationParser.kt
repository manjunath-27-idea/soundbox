package com.soundbox.utils

import android.app.Notification
import android.service.notification.StatusBarNotification

/**
 * Raw notification payload extracted from a [StatusBarNotification].
 * Kept as a plain data class so the parser logic is 100% unit-testable without
 * any Android framework classes.
 */
data class NotificationData(
    val packageName: String,
    val title: String,
    val text: String,
    val bigText: String,
    val flags: Int
)

/**
 * Result of a successful credit-payment parse.
 */
data class ParsedPayment(
    val amount: Double,
    val senderName: String?,
    val rawText: String,
    val appName: String?
)

/**
 * Strict credit-only parser for UPI payment notifications.
 *
 * Rules:
 * 1. Package must be on the whitelist.
 * 2. Reject GROUP_SUMMARY and ONGOING notifications.
 * 3. Reject if any debit/non-credit keyword is present (case-insensitive).
 * 4. Accept only if a credit indicator is present.
 * 5. Extract INR amount via regex (handles ₹1,250.50, Rs. 500, INR 99).
 * 6. Optionally extract sender name following "from ".
 */
object PaymentNotificationParser {

    // ---------- UPI app whitelist (all enabled by default) ----------
    val DEFAULT_WHITELIST: Set<String> = setOf(
        // Google Pay
        "com.google.android.apps.nbu.paisa.user",
        "com.google.android.apps.nbu.paisa.merchant",
        // PhonePe
        "com.phonepe.app",
        "com.phonepe.app.business",
        // Paytm
        "net.one97.paytm",
        "com.paytm.business",
        // BHIM
        "in.org.npci.upiapp",
        // Amazon Pay
        "in.amazon.mShop.android.shopping",
        // Navi
        "com.naviapp",
        // WhatsApp
        "com.whatsapp",
        // CRED & Super.money
        "com.dreamplug.androidapp",
        "money.super.payments"
    )

    // ---------- Display names ----------
    private val APP_NAMES: Map<String, String> = mapOf(
        "com.google.android.apps.nbu.paisa.user" to "Google Pay",
        "com.google.android.apps.nbu.paisa.merchant" to "GPay Business",
        "com.phonepe.app" to "PhonePe",
        "com.phonepe.app.business" to "PhonePe Business",
        "net.one97.paytm" to "Paytm",
        "com.paytm.business" to "Paytm Business",
        "in.org.npci.upiapp" to "BHIM UPI",
        "in.amazon.mShop.android.shopping" to "Amazon Pay",
        "com.naviapp" to "Navi",
        "com.whatsapp" to "WhatsApp",
        "com.dreamplug.androidapp" to "CRED",
        "money.super.payments" to "Super.money"
    )

    // Debit / non-credit keywords — instant rejection.
    private val DEBIT_KEYWORDS = listOf(
        "paid to", "sent to", "debited", "requested", "collect", "failed",
        "declined", "pending", "cashback", "offer", "win", "voucher",
        "autopay", "mandate"
    )

    // Incoming credit indicators — required for acceptance.
    private val CREDIT_KEYWORDS = listOf(
        "received", "credited", "paid you", "sent you", "money received"
    )

    // Matches ₹1,250.50 / Rs. 500 / INR 99 / Rupees 250.00 etc.
    private val AMOUNT_REGEX = Regex(
        """(?:₹|Rs\.?|INR|Rupees?|RUPEES?)\s*([\d,]+(?:\.\d{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    // Matches "from <Sender>" up to punctuation / newline.
    private val SENDER_REGEX = Regex("""from\s+([^.,\n:;–—-]+)""", RegexOption.IGNORE_CASE)

    fun appNameFor(packageName: String): String =
        APP_NAMES[packageName] ?: packageName

    /**
     * Convert a [StatusBarNotification] into a [NotificationData] for parsing.
     */
    fun fromSbn(sbn: StatusBarNotification): NotificationData {
        val extras = sbn.notification.extras
        val title = extras?.getString(Notification.EXTRA_TITLE) ?: ""
        val text = extras?.getString(Notification.EXTRA_TEXT) ?: ""
        val bigText = extras?.getString(Notification.EXTRA_BIG_TEXT) ?: ""
        return NotificationData(
            packageName = sbn.packageName,
            title = title,
            text = text,
            bigText = bigText,
            flags = sbn.notification.flags
        )
    }

    /**
     * Parse a notification. Returns [ParsedPayment] if it is a genuine incoming credit,
     * otherwise null.
     */
    fun parse(data: NotificationData, whitelist: Set<String> = DEFAULT_WHITELIST): ParsedPayment? {
        // 1. Whitelist check
        if (!whitelist.contains(data.packageName)) {
            return null
        }

        // 2. Ignore group summaries and ongoing notifications
        if ((data.flags and Notification.FLAG_GROUP_SUMMARY) != 0) {
            return null
        }
        if ((data.flags and Notification.FLAG_ONGOING_EVENT) != 0) {
            return null
        }

        val fullText = listOf(data.title, data.text, data.bigText)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val lower = fullText.lowercase()

        // 3. Reject debit / non-credit keywords
        if (DEBIT_KEYWORDS.any { lower.contains(it) }) {
            return null
        }

        // 4. Require a credit indicator
        if (!CREDIT_KEYWORDS.any { lower.contains(it) }) {
            return null
        }

        // 5. Extract amount
        val amountMatch = AMOUNT_REGEX.find(fullText) ?: return null
        val amountString = amountMatch.groupValues[1].replace(",", "")
        val amount = amountString.toDoubleOrNull() ?: return null

        // 6. Optionally extract sender name
        val senderMatch = SENDER_REGEX.find(fullText)
        val senderName = senderMatch?.groupValues?.get(1)?.trim()?.takeIf { it.isNotBlank() }

        return ParsedPayment(
            amount = amount,
            senderName = senderName,
            rawText = fullText,
            appName = appNameFor(data.packageName)
        )
    }
}
