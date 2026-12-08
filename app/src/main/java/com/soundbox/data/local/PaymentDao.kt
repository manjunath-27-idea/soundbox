package com.soundbox.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: PaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<PaymentEntity>)

    @Query("DELETE FROM payments WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM payments WHERE isSimulated = 1")
    suspend fun clearSimulated()

    @Query("DELETE FROM payments")
    suspend fun clearAll()

    /**
     * All payments within [startTimeInclusive]..[endTimeInclusive] (epoch millis), newest first.
     */
    @Query("""
        SELECT * FROM payments
        WHERE timestamp >= :startTimeInclusive AND timestamp <= :endTimeInclusive
        ORDER BY timestamp DESC
    """)
    fun getPaymentsInRange(
        startTimeInclusive: Long,
        endTimeInclusive: Long
    ): Flow<List<PaymentEntity>>

    /**
     * Total collected amount within a time range.
     */
    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM payments
        WHERE timestamp >= :startTimeInclusive AND timestamp <= :endTimeInclusive
    """)
    fun getTotalAmountInRange(
        startTimeInclusive: Long,
        endTimeInclusive: Long
    ): Flow<Double>

    /**
     * Transaction count within a time range.
     */
    @Query("""
        SELECT COUNT(*) FROM payments
        WHERE timestamp >= :startTimeInclusive AND timestamp <= :endTimeInclusive
    """)
    fun getCountInRange(
        startTimeInclusive: Long,
        endTimeInclusive: Long
    ): Flow<Int>

    /**
     * Full chronological list, optionally filtered by package and/or a search term.
     */
    @Query("""
        SELECT * FROM payments
        WHERE (:packageName IS NULL OR packageName = :packageName)
          AND (:search IS NULL OR lower(senderName) LIKE lower('%' || :search || '%')
               OR lower(appName) LIKE lower('%' || :search || '%')
               OR CAST(amount AS TEXT) LIKE '%' || :search || '%')
        ORDER BY timestamp DESC
    """)
    fun getAllPaymentsFiltered(
        packageName: String?,
        search: String?
    ): Flow<List<PaymentEntity>>
}
