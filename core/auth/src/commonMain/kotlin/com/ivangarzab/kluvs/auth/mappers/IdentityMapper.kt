package com.ivangarzab.kluvs.auth.mappers

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.LinkedIdentity
import io.github.jan.supabase.auth.user.Identity
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Maps a Supabase [Identity] to a [LinkedIdentity], or null for a provider the app doesn't offer.
 *
 * The detail is the identity's email address; for Discord, its username.
 */
fun Identity.toDomain(): LinkedIdentity? {
    val provider = when (provider.lowercase()) {
        "email" -> AuthProvider.EMAIL
        "google" -> AuthProvider.GOOGLE
        "discord" -> AuthProvider.DISCORD
        "apple" -> AuthProvider.APPLE
        else -> {
            Bark.w("Skipping linked identity with an unknown provider ($provider)")
            return null
        }
    }
    val detail = when (provider) {
        AuthProvider.DISCORD -> data("full_name") ?: data("name")
        else -> data("email")
    }
    return LinkedIdentity(
        // identity_id is the ID the unlink endpoint takes; id is the provider's own user ID
        identityId = identityId ?: id,
        provider = provider,
        detail = detail
    )
}

private fun Identity.data(key: String): String? =
    identityData[key]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
