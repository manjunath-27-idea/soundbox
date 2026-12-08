package com.soundbox.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentNotificationParserTest {

    @Test
    fun `parses Google Pay credit notification`() {
        val data = NotificationData(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Google Pay",
            text = "You have received ₹1,250.50 from Ramesh Kumar",
            bigText = "",
            flags = 0
        )
        val parsed = PaymentNotificationParser.parse(data)
        assertNotNull(parsed)
        assertEquals(1250.50, parsed!!.amount, 0.001)
        assertEquals("Ramesh Kumar", parsed.senderName)
        assertEquals("Google Pay", parsed.appName)
    }

    @Test
    fun `parses PhonePe credit notification`() {
        val data = NotificationData(
            packageName = "com.phonepe.app",
            title = "PhonePe",
            text = "₹500.00 credited to your account from Suresh",
            bigText = "",
            flags = 0
        )
        val parsed = PaymentNotificationParser.parse(data)
        assertNotNull(parsed)
        assertEquals(500.0, parsed!!.amount, 0.001)
        assertEquals("Suresh", parsed.senderName)
        assertEquals("PhonePe", parsed.appName)
    }

    @Test
    fun `parses Paytm credit notification`() {
        val data = NotificationData(
            packageName = "net.one97.paytm",
            title = "Paytm",
            text = "Money received! Rs. 99 from Anita",
            bigText = "",
            flags = 0
        )
        val parsed = PaymentNotificationParser.parse(data)
        assertNotNull(parsed)
        assertEquals(99.0, parsed!!.amount, 0.001)
        assertEquals("Paytm", parsed.appName)
    }

    @Test
    fun `parses BHIM credit notification`() {
        val data = NotificationData(
            packageName = "in.org.npci.upiapp",
            title = "BHIM UPI",
            text = "INR 2,000 received from Rahul",
            bigText = "",
            flags = 0
        )
        val parsed = PaymentNotificationParser.parse(data)
        assertNotNull(parsed)
        assertEquals(2000.0, parsed!!.amount, 0.001)
        assertEquals("BHIM UPI", parsed.appName)
    }

    @Test
    fun `rejects debit paid to`() {
        val data = NotificationData(
            packageName = "com.phonepe.app",
            title = "PhonePe",
            text = "You paid to Merchant ₹100.00",
            bigText = "",
            flags = 0
        )
        assertNull(PaymentNotificationParser.parse(data))
    }

    @Test
    fun `rejects debit sent to`() {
        val data = NotificationData(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Google Pay",
            text = "₹250 sent to a friend",
            bigText = "",
            flags = 0
        )
        assertNull(PaymentNotificationParser.parse(data))
    }

    @Test
    fun `rejects debited`() {
        val data = NotificationData(
            packageName = "net.one97.paytm",
            title = "Paytm",
            text = "Your account was debited ₹500",
            bigText = "",
            flags = 0
        )
        assertNull(PaymentNotificationParser.parse(data))
    }

    @Test
    fun `rejects requested collect failed declined pending cashback offer win voucher autopay mandate`() {
        val keywords = listOf("requested", "collect", "failed", "declined", "pending", "cashback", "offer", "win", "voucher", "autopay", "mandate")
        keywords.forEach { keyword ->
            val data = NotificationData(
                packageName = "com.phonepe.app",
                title = "PhonePe",
                text = "₹100 $keyword something",
                bigText = "",
                flags = 0
            )
            assertNull("Expected rejection for keyword '$keyword'", PaymentNotificationParser.parse(data))
        }
    }

    @Test
    fun `rejects when no credit indicator present`() {
        val data = NotificationData(
            packageName = "com.phonepe.app",
            title = "PhonePe",
            text = "Your current balance is ₹10,000",
            bigText = "",
            flags = 0
        )
        assertNull(PaymentNotificationParser.parse(data))
    }

    @Test
    fun `rejects non-whitelisted package`() {
        val data = NotificationData(
            packageName = "com.some.other.app",
            title = "Some App",
            text = "You received ₹100",
            bigText = "",
            flags = 0
        )
        assertNull(PaymentNotificationParser.parse(data))
    }

    @Test
    fun `rejects group summary flag`() {
        // Notification.FLAG_GROUP_SUMMARY = 0x200
        val data = NotificationData(
            packageName = "com.phonepe.app",
            title = "PhonePe",
            text = "You received ₹100",
            bigText = "",
            flags = 0x200
        )
        assertNull(PaymentNotificationParser.parse(data))
    }

    @Test
    fun `rejects ongoing flag`() {
        // Notification.FLAG_ONGOING_EVENT = 0x2
        val data = NotificationData(
            packageName = "com.phonepe.app",
            title = "PhonePe",
            text = "You received ₹100",
            bigText = "",
            flags = 0x2
        )
        assertNull(PaymentNotificationParser.parse(data))
    }

    @Test
    fun `extracts amounts with commas and decimals`() {
        assertEquals(1250.50, amountOf("₹1,250.50"), 0.001)
        assertEquals(500.0, amountOf("Rs. 500"), 0.001)
        assertEquals(99.0, amountOf("INR 99"), 0.001)
        assertEquals(75.25, amountOf("₹75.25"), 0.001)
    }

    @Test
    fun `dedup cache blocks duplicates within TTL`() {
        NotificationDedupCache.evict("k1")
        assertTrue(NotificationDedupCache.shouldProcess("k1"))
        assertFalse(NotificationDedupCache.shouldProcess("k1")) // duplicate
        NotificationDedupCache.evict("k1")
        assertTrue(NotificationDedupCache.shouldProcess("k1")) // after eviction
    }

    @Test
    fun `appNameFor returns known names`() {
        assertEquals("GPay Business", PaymentNotificationParser.appNameFor("com.google.android.apps.nbu.paisa.merchant"))
        assertEquals("PhonePe Business", PaymentNotificationParser.appNameFor("com.phonepe.app.business"))
        assertEquals("Paytm Business", PaymentNotificationParser.appNameFor("com.paytm.business"))
        assertEquals("Super.money", PaymentNotificationParser.appNameFor("money.super.payments"))
        assertEquals("com.unknown.app", PaymentNotificationParser.appNameFor("com.unknown.app"))
    }

    private fun amountOf(text: String): Double {
        val data = NotificationData("com.phonepe.app", "t", "Received $text", "", 0)
        return PaymentNotificationParser.parse(data)!!.amount
    }
}
