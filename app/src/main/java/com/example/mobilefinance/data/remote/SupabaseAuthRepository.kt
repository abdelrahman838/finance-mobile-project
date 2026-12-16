package com.example.mobilefinance.data.remote

import com.example.mobilefinance.data.remote.dto.ProfileDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

open class SupabaseAuthRepository(
    clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client }
) {
    constructor(client: SupabaseClient) : this({ client })

    private val client: SupabaseClient by lazy(clientProvider)

    open suspend fun signIn(email: String, password: String): String {
        client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        return client.auth.currentUserOrNull()?.id
            ?: error("Signed in, but user session was not available.")
    }

    open suspend fun signUp(fullName: String, email: String, password: String) {
        client.auth.signUpWith(Email) {
            this.email = email
            this.password = password
            this.data = buildJsonObject {
                put("name", fullName)
            }
        }
    }

    open suspend fun signOut() {
        client.auth.signOut()
    }

    open fun currentUserId(): String? = client.auth.currentUserOrNull()?.id

    open suspend fun getCurrentProfile(): ProfileDto? {
        val uid = currentUserId() ?: return null
        return client.postgrest["profiles"]
            .select {
                filter { eq("id", uid) }
                limit(1)
            }
            .decodeList<ProfileDto>()
            .firstOrNull()
    }
}
