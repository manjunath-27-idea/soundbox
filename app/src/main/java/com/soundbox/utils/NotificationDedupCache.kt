package com.soundbox.utils

import java.util.concurrent.ConcurrentHashMap

/**
 * Thread-safe rolling dedup cache with a 30-second TTL.
 * Keyed by (packageName + normalizedAmount + senderName) so duplicate/updated
 * notifications for the same transaction are never spoken twice.
 */
object NotificationDedupCache {
    private const val TTL_MS: Long = 30_000L

    private val cache = ConcurrentHashMap<String, Long>()

    /**
     * Returns true if this key should be processed (i.e. it's a new transaction),
     * false if it was seen within the TTL window.
     */
    fun shouldProcess(key: String): Boolean {
        val now = System.currentTimeMillis()
        val previous = cache.putIfAbsent(key, now)
        if (previous == null) {
            return true
        }
        if (now - previous > TTL_MS) {
            // TTL expired — allow re-announcement and refresh the timestamp.
            cache.replace(key, previous, now)
            return true
        }
        return false
    }

    fun evict(key: String) {
        cache.remove(key)
    }

    fun cleanup() {
        val now = System.currentTimeMillis()
        cache.keys.forEach { key ->
            val ts = cache[key] ?: return@forEach
            if (now - ts > TTL_MS) {
                cache.remove(key)
            }
        }
    }

    fun size(): Int = cache.size
}
