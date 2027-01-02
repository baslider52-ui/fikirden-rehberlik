package com.example.core

import java.util.ArrayDeque

/**
 * Thread-safe sliding-window client-side rate limiter to protect AI and sensitive actions
 * from rapid accidental taps or request bursts.
 */
class SlidingWindowRateLimiter(
    private val maxRequests: Int,
    private val windowMillis: Long,
    private val minIntervalMillis: Long = 0L,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val timestamps = ArrayDeque<Long>()

    @Synchronized
    fun tryAcquire(): RateLimitDecision {
        val now = clock()
        val cutoff = now - windowMillis
        while (timestamps.isNotEmpty() && timestamps.first() <= cutoff) {
            timestamps.removeFirst()
        }

        val last = timestamps.peekLast()
        if (minIntervalMillis > 0L && last != null && (now - last) < minIntervalMillis) {
            val waitMs = minIntervalMillis - (now - last)
            return RateLimitDecision.Rejected(waitMs)
        }

        if (timestamps.size >= maxRequests) {
            val waitMs = (timestamps.first() + windowMillis - now).coerceAtLeast(1000L)
            return RateLimitDecision.Rejected(waitMs)
        }

        timestamps.addLast(now)
        return RateLimitDecision.Allowed
    }

    @Synchronized
    fun reset() {
        timestamps.clear()
    }
}

sealed interface RateLimitDecision {
    data object Allowed : RateLimitDecision
    data class Rejected(val retryAfterMillis: Long) : RateLimitDecision {
        val retryAfterSeconds: Int
            get() = ((retryAfterMillis + 999L) / 1000L).toInt().coerceAtLeast(1)
    }
}

object AppRateLimiters {
    /** Max 6 AI requests per 60 seconds, with at least 2 seconds between consecutive calls. */
    val aiRequests = SlidingWindowRateLimiter(
        maxRequests = 6,
        windowMillis = 60_000L,
        minIntervalMillis = 2_000L
    )

    /** Max 3 KVKK personal data requests per 10 minutes per session. */
    val privacyRequests = SlidingWindowRateLimiter(
        maxRequests = 3,
        windowMillis = 10L * 60_000L,
        minIntervalMillis = 5_000L
    )

    /** Max 8 email/password auth or reset requests per minute with 1s spacing. */
    val authRequests = SlidingWindowRateLimiter(
        maxRequests = 8,
        windowMillis = 60_000L,
        minIntervalMillis = 1_000L
    )
}
