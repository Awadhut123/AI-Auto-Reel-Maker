
package com.autoreel.ai

import android.content.Context
import java.util.UUID

object ReelCreditManager {

    private const val PREFS_NAME = "autoreel_monetization"
    private const val KEY_USER_ID = "anonymous_user_id"
    private const val KEY_FREE_USED = "free_reels_used"
    private const val KEY_CREDITS = "reel_credits"

    private const val FREE_REEL_LIMIT = 3

    private val lock = Any()

    private fun preferences(context: Context) =
        context.applicationContext.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    fun getAnonymousUserId(context: Context): String {
        synchronized(lock) {
            val prefs = preferences(context)

            val existingId = prefs.getString(KEY_USER_ID, null)

            if (!existingId.isNullOrBlank()) {
                return existingId
            }

            val newId = UUID.randomUUID().toString()

            prefs.edit()
                .putString(KEY_USER_ID, newId)
                .commit()

            return newId
        }
    }

    fun getFreeReelsUsed(context: Context): Int {
        return preferences(context)
            .getInt(KEY_FREE_USED, 0)
            .coerceIn(0, FREE_REEL_LIMIT)
    }

    fun getRemainingFreeReels(context: Context): Int {
        return (FREE_REEL_LIMIT - getFreeReelsUsed(context))
            .coerceAtLeast(0)
    }

    fun getCredits(context: Context): Int {
        return preferences(context)
            .getInt(KEY_CREDITS, 0)
            .coerceAtLeast(0)
    }

    fun canExport(context: Context): Boolean {
        synchronized(lock) {
            val prefs = preferences(context)

            val freeUsed = prefs.getInt(KEY_FREE_USED, 0)
            val credits = prefs.getInt(KEY_CREDITS, 0)

            return freeUsed < FREE_REEL_LIMIT || credits > 0
        }
    }

    /**
     * Call only after export AND Gallery save succeed.
     *
     * Returns false if no free usage or credit is available.
     */
    fun recordSuccessfulExport(context: Context): Boolean {
        synchronized(lock) {
            val prefs = preferences(context)

            val freeUsed = prefs.getInt(KEY_FREE_USED, 0)
            val credits = prefs.getInt(KEY_CREDITS, 0)

            return when {
                freeUsed < FREE_REEL_LIMIT -> {
                    prefs.edit()
                        .putInt(KEY_FREE_USED, freeUsed + 1)
                        .commit()
                }

                credits > 0 -> {
                    prefs.edit()
                        .putInt(KEY_CREDITS, credits - 1)
                        .commit()
                }

                else -> false
            }
        }
    }

    /**
     * Reserved for a future verified purchase flow.
     * Do not call this from a normal UI button.
     */
    internal fun addVerifiedCredits(
        context: Context,
        creditsToAdd: Int
    ): Boolean {
        if (creditsToAdd <= 0) return false

        synchronized(lock) {
            val prefs = preferences(context)
            val currentCredits = prefs.getInt(KEY_CREDITS, 0)

            if (currentCredits > Int.MAX_VALUE - creditsToAdd) {
                return false
            }

            return prefs.edit()
                .putInt(KEY_CREDITS, currentCredits + creditsToAdd)
                .commit()
        }
    }
}
