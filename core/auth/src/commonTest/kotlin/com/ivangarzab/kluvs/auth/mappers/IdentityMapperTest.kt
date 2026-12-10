package com.ivangarzab.kluvs.auth.mappers

import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.LinkedIdentity
import io.github.jan.supabase.auth.user.Identity
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IdentityMapperTest {

    private fun identity(provider: String, vararg data: Pair<String, String>, identityId: String? = "identity-1") =
        Identity(
            id = "provider-user-1",
            identityData = buildJsonObject { data.forEach { (key, value) -> put(key, JsonPrimitive(value)) } },
            identityId = identityId,
            provider = provider,
            userId = "user-1"
        )

    @Test
    fun `email and OAuth identities carry their email address`() {
        assertEquals(
            LinkedIdentity("identity-1", AuthProvider.EMAIL, "a@example.com"),
            identity("email", "email" to "a@example.com").toDomain()
        )
        assertEquals(
            LinkedIdentity("identity-1", AuthProvider.GOOGLE, "a@gmail.com"),
            identity("google", "email" to "a@gmail.com", "full_name" to "Alice").toDomain()
        )
        assertEquals(
            LinkedIdentity("identity-1", AuthProvider.APPLE, "x@privaterelay.appleid.com"),
            identity("apple", "email" to "x@privaterelay.appleid.com").toDomain()
        )
    }

    @Test
    fun `a Discord identity carries its username`() {
        assertEquals(
            LinkedIdentity("identity-1", AuthProvider.DISCORD, "alice"),
            identity("discord", "email" to "a@example.com", "full_name" to "alice", "name" to "alice#0").toDomain()
        )
    }

    @Test
    fun `a missing or blank detail maps to null`() {
        assertNull(identity("google").toDomain()?.detail)
        assertNull(identity("google", "email" to " ").toDomain()?.detail)
    }

    @Test
    fun `an identity without identity_id falls back to its id`() {
        assertEquals("provider-user-1", identity("email", identityId = null).toDomain()?.identityId)
    }

    @Test
    fun `an unknown provider is skipped`() {
        assertNull(identity("github").toDomain())
    }
}
