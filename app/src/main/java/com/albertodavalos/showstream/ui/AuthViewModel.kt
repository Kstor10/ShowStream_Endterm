package com.albertodavalos.showstream.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.albertodavalos.showstream.R
import com.albertodavalos.showstream.data.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthState(
    val signedIn: Boolean? = null,
    val busy: Boolean = false,
    val invalidEmail: Boolean = false,
    val missingPassword: Boolean = false,
    val shortPassword: Boolean = false,
    val mismatch: Boolean = false,
    val registered: Boolean = false,
    val message: Int? = null
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val auth = AuthRepository(application)
    private val current = MutableStateFlow(AuthState())
    val state = current.asStateFlow()

    init {
        viewModelScope.launch {
            delay(2000)
            try {
                current.value = AuthState(signedIn = auth.hasSession())
            } catch (e: java.io.IOException) {
                current.value = AuthState(signedIn = false, message = R.string.session_error)
            }
        }
    }

    fun login(email: String, password: String) {
        if (current.value.busy) return
        val badEmail = !validEmail(email)
        if (badEmail || password.isBlank()) {
            current.value = AuthState(false, invalidEmail = badEmail, missingPassword = password.isBlank())
            return
        }
        submit { auth.login(email, password) }
    }

    fun resetForm() {
        if (!current.value.busy) current.value = AuthState(false)
    }

    fun register(email: String, password: String, confirmation: String) {
        if (current.value.busy) return
        val errors = registrationErrors(email, password, confirmation)
        if (errors.invalidEmail || errors.shortPassword || errors.mismatch) {
            current.value = errors
            return
        }
        current.value = AuthState(false, busy = true)
        viewModelScope.launch {
            current.value = try {
                when (auth.register(email, password)) {
                    201 -> AuthState(false, registered = true)
                    400 -> AuthState(false, message = R.string.bad_registration)
                    409 -> AuthState(false, message = R.string.exists)
                    else -> AuthState(false, message = R.string.registration_error)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AuthState(false, message = R.string.registration_error)
            }
        }
    }

    fun logout(clear: suspend () -> Unit) = submit {
        clear()
        auth.logout()
        false
    }

    fun dismiss() { current.value = current.value.copy(message = null) }

    private fun submit(action: suspend () -> Boolean) {
        val previous = current.value.signedIn
        if (current.value.busy) return
        current.value = AuthState(previous, busy = true)
        viewModelScope.launch {
            current.value = try {
                val active = action()
                val denied = previous == false && !active
                AuthState(active, message = if (denied) R.string.denied else null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AuthState(previous, message = if (previous == true) R.string.session_error else R.string.network_error)
            }
        }
    }
}
