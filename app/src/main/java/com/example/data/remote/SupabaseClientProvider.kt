package com.example.data.remote

import com.example.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.okhttp.OkHttp

/**
 * Provides two isolated Supabase client instances so Google Sign-In / user sessions
 * and the Voice/Twin Realtime database never collide:
 * - [authClient]: `SUPABASE_AUTH_URL` (Google OAuth + session + user profile)
 * - [voiceClient]: `SUPABASE_VOICE_URL` (`twin_rooms` & `twin_members` Postgrest + Realtime)
 */
object SupabaseClientProvider {
    val authCallbackUrl: String = BuildConfig.SUPABASE_AUTH_CALLBACK_URL
    const val OAUTH_APP_REDIRECT_URL: String = "nocty://auth"

    val authClient: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_AUTH_URL,
            supabaseKey = BuildConfig.SUPABASE_AUTH_ANON_KEY
        ) {
            httpEngine = OkHttp.create()
            install(Auth) {
                scheme = "nocty"
                host = "auth"
            }
            install(Postgrest)
            install(Storage)
        }
    }

    val voiceClient: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_VOICE_URL,
            supabaseKey = BuildConfig.SUPABASE_VOICE_ANON_KEY
        ) {
            httpEngine = OkHttp.create()
            install(Postgrest)
            install(Realtime)
        }
    }

    @Deprecated("Use authClient or voiceClient explicitly", ReplaceWith("authClient"))
    val client: SupabaseClient
        get() = authClient
}
