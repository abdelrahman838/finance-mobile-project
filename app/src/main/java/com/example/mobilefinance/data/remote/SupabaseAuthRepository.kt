package com.example.mobilefinance.data.remote

import com.example.mobilefinance.data.remote.dto.ProfileDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseAuthRepository(
    private val client: SupabaseClient = SupabaseClientProvider.client
) {

    suspend fun signIn(email: String, password: String): String {
        client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        return client.auth.currentUserOrNull()?.id
            ?: error("Signed in, but user session was not available.")
    }

    suspend fun signUp(fullName: String, email: String, password: String) {
        client.auth.signUpWith(Email) {
            this.email = email
            this.password = password
            this.data = buildJsonObject {
                put("name", fullName)
            }
        }
    }

    suspend fun signOut() {
        client.auth.signOut()
    }

    fun currentUserId(): String? = client.auth.currentUserOrNull()?.id

    suspend fun getCurrentProfile(): ProfileDto? {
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
