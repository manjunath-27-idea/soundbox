package com.soundbox.data.local

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class PaymentRepository(private val dao: PaymentDao) {
    suspend fun insert(payment: PaymentEntity): Long = dao.insert(payment)
    suspend fun insertAll(payments: List<PaymentEntity>) = dao.insertAll(payments)
    suspend fun delete(id: Long) = dao.delete(id)
    suspend fun clearSimulated() = dao.clearSimulated()
    suspend fun clearAll() = dao.clearAll()

    fun paymentsInRange(startTimeInclusive: Long, endTimeInclusive: Long): Flow<List<PaymentEntity>> =
        dao.getPaymentsInRange(startTimeInclusive, endTimeInclusive)

    fun totalAmountInRange(startTimeInclusive: Long, endTimeInclusive: Long): Flow<Double> =
        dao.getTotalAmountInRange(startTimeInclusive, endTimeInclusive)

    fun countInRange(startTimeInclusive: Long, endTimeInclusive: Long): Flow<Int> =
        dao.getCountInRange(startTimeInclusive, endTimeInclusive)

    fun allPaymentsFiltered(packageName: String?, search: String?): Flow<List<PaymentEntity>> =
        dao.getAllPaymentsFiltered(packageName, search)
}
