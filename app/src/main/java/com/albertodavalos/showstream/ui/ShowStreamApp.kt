package com.albertodavalos.showstream.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.albertodavalos.showstream.BrandScreen
import com.albertodavalos.showstream.R
import com.albertodavalos.showstream.ui.theme.ShowStreamTheme

@Composable
fun ShowStreamApp(model: AuthViewModel = viewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val messages = remember { SnackbarHostState() }
    val message = state.message?.let { stringResource(it) }
    LaunchedEffect(message) {
        if (message != null) {
            messages.showSnackbar(message)
            model.dismiss()
        }
    }
    LaunchedEffect(state.signedIn) {
        val active = state.signedIn ?: return@LaunchedEffect
        nav.navigate(if (active) "shows" else "login") {
            popUpTo(nav.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }
    Scaffold(snackbarHost = { SnackbarHost(messages) }) { padding ->
        NavHost(nav, startDestination = "splash", modifier = Modifier.padding(padding)) {
            composable("splash") { BrandScreen() }
            composable("login") {
                AccessForm(state, false, { email, password, _ -> model.login(email, password) }) {
                    model.resetForm()
                    nav.navigate("register") { launchSingleTop = true }
                }
            }
            composable("register") {
                val back: () -> Unit = {
                    if (!state.busy) {
                        model.resetForm()
                        nav.popBackStack("login", inclusive = false)
                    }
                }
                BackHandler { back() }
                LaunchedEffect(state.registered) { if (state.registered) back() }
                AccessForm(state, true, model::register, back)
            }
            composable("shows") {
                if (state.signedIn == true) {
                    val shows: ShowsViewModel = viewModel()
                    val catalogue by shows.state.collectAsStateWithLifecycle()
                    CatalogueScreen(catalogue, state.busy, shows::refresh, { model.logout(shows::clear) }) { id ->
                        nav.navigate("detail/$id") { launchSingleTop = true }
                    }
                }
            }
            composable(
                "detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) {
                if (state.signedIn == true) DetailScreen { nav.popBackStack() }
            }
        }
    }
}

@Composable
private fun AccessForm(
    state: AuthState, registering: Boolean,
    submit: (String, String, String) -> Unit, switch: () -> Unit
) {
    var confirmation by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Icon(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(108.dp),
            tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge)
        val width = Modifier.widthIn(max = 440.dp).fillMaxWidth()
        OutlinedTextField(
            email, { email = it }, width, enabled = !state.busy, singleLine = true,
            label = { Text(stringResource(R.string.email)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            isError = state.invalidEmail,
            supportingText = if (state.invalidEmail) {{ FieldError(R.string.invalid_email) }} else null
        )
        OutlinedTextField(
            password, { password = it }, width, enabled = !state.busy, singleLine = true,
            label = { Text(stringResource(R.string.password)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                TextButton(onClick = { visible = !visible }) {
                    Text(stringResource(if (visible) R.string.hide_password else R.string.show_password))
                }
            },
            isError = state.missingPassword || state.shortPassword,
            supportingText = when {
                state.shortPassword -> ({ FieldError(R.string.short_password) })
                state.missingPassword -> ({ FieldError(R.string.missing_password) })
                else -> null
            }
        )
        if (registering) {
            OutlinedTextField(
                confirmation, { confirmation = it }, width, enabled = !state.busy, singleLine = true,
                label = { Text(stringResource(R.string.confirm)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation(),
                isError = state.mismatch,
                supportingText = if (state.mismatch) {{ FieldError(R.string.mismatch) }} else null
            )
        }
        Button(
            onClick = { submit(email, password, confirmation) }, enabled = !state.busy,
            modifier = width.heightIn(min = 52.dp), shape = MaterialTheme.shapes.medium
        ) {
            if (state.busy) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
            }
            Text(stringResource(when {
                state.busy && registering -> R.string.registering
                state.busy -> R.string.connecting
                registering -> R.string.register
                else -> R.string.login
            }))
        }
        TextButton(onClick = switch, enabled = !state.busy) {
            Text(stringResource(if (registering) R.string.return_login else R.string.register))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginPreview() {
    ShowStreamTheme { AccessForm(AuthState(false), false, { _, _, _ -> }, {}) }
}

@Composable
internal fun FieldError(message: Int) {
    Text(stringResource(message), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Preview(showBackground = true)
@Composable
private fun RegistrationPreview() {
    ShowStreamTheme { AccessForm(AuthState(false), true, { _, _, _ -> }, {}) }
}
