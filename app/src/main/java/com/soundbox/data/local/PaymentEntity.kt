package com.soundbox.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "payments")
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val appName: String,
    val packageName: String,
    val senderName: String?,
    val rawNotificationText: String,
    val timestamp: Long,
    val isSimulated: Boolean = false
)
