package com.albertodavalos.showstream.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.albertodavalos.showstream.BuildConfig
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

private val Context.session by preferencesDataStore("session")
private val signedIn = booleanPreferencesKey("signed_in")

private class Credentials(val email: String, val password: String)
private class AuthResponse(val ok: Boolean)

private interface AuthApi {
    @POST("register")
    suspend fun register(@Header("X-Api-Key") key: String, @Body user: Credentials): Response<AuthResponse>

    @POST("login")
    suspend fun login(@Header("X-Api-Key") key: String, @Body user: Credentials): Response<AuthResponse>
}

class AuthRepository(private val context: Context) {
    private val api = Retrofit.Builder()
        .baseUrl("https://authfunction-vqjksimkta-ew.a.run.app/")
        .client(OkHttpClient.Builder().followRedirects(false).build())
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(AuthApi::class.java)

    suspend fun hasSession() = context.session.data.first()[signedIn] == true

    suspend fun login(email: String, password: String): Boolean {
        check(BuildConfig.AUTH_API_KEY.isNotBlank())
        val response = api.login(BuildConfig.AUTH_API_KEY, Credentials(email.trim(), password))
        if (response.code() == 401) return false
        check(response.code() == 200 && response.body()?.ok == true)
        context.session.edit { it[signedIn] = true }
        return true
    }

    suspend fun register(email: String, password: String): Int {
        check(BuildConfig.AUTH_API_KEY.isNotBlank())
        val response = api.register(BuildConfig.AUTH_API_KEY, Credentials(email.trim(), password))
        if (response.code() == 201) check(response.body()?.ok == true)
        return response.code()
    }

    suspend fun logout() {
        context.session.edit { it.clear() }
    }
}
