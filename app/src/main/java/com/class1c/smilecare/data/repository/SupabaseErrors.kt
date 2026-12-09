package com.class1c.smilecare.data.repository

import com.class1c.smilecare.domain.model.OfflineException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException

// wraps a supabase call so errors become short messages for the user.
// the raw error isn't shown because it has the request url and headers in it
internal suspend fun <T> withFriendlyErrors(block: suspend () -> T): T {
    try {
        return block()
    } catch (e: PostgrestRestException) {
        throw IllegalStateException(friendlyMessage(e), e)
    } catch (e: HttpRequestException) {
        // its own type, so screens can fall back to the copy saved on the phone
        throw OfflineException("Could not reach the server. Check your internet connection and try again.")
    }
}

private fun friendlyMessage(e: PostgrestRestException): String = when (e.code) {
    // a message raised by our own db functions / triggers
    "P0001" -> e.error
    // blocked by Row Level Security or missing table rights
    "42501" -> "This action is not allowed."
    // unique rule, e.g. the slot was booked by someone else a moment ago
    "23505" -> if (e.error.contains("slot")) {
        "This time slot was just taken. Please pick another slot."
    } else {
        "This already exists. Please refresh and try again."
    }
    // the function does not exist yet: it hasn't been set up in Supabase yet
    "PGRST202", "42883", "42P01" -> "This feature needs the latest database update. Please try again later."
    else -> e.error
}
