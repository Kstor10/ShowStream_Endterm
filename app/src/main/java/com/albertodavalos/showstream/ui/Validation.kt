package com.albertodavalos.showstream.ui

private val emailPattern = Regex("""[a-zA-Z0-9_+%-]+(?:[.][a-zA-Z0-9_+%-]+)*@[a-zA-Z0-9](?:[a-zA-Z0-9-]*[a-zA-Z0-9])?(?:[.][a-zA-Z0-9](?:[a-zA-Z0-9-]*[a-zA-Z0-9])?)+""")

internal fun validEmail(email: String) = emailPattern.matches(email.trim())

internal fun registrationErrors(email: String, password: String, confirmation: String) = AuthState(
    signedIn = false,
    invalidEmail = !validEmail(email),
    shortPassword = password.isBlank() || password.length < 8,
    mismatch = confirmation.isBlank() || confirmation != password
)
