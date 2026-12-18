package com.albertodavalos.showstream

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import java.io.File

class ShowStreamTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun exists(matcher: SemanticsMatcher) =
        compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()

    private fun awaitNode(matcher: SemanticsMatcher) {
        compose.waitUntil(timeoutMillis = 45_000) { exists(matcher) }
    }

    private fun signIn() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val fixture = File(context.cacheDir, "login-test.txt")
        check(fixture.isFile) { "Faltan los datos docentes locales de prueba" }
        val lines = fixture.readLines()
        val inputs = compose.onAllNodes(hasSetTextAction())
        inputs[0].performTextInput(lines[0])
        inputs[1].performTextInput(lines[1])
        compose.onNodeWithText("Iniciar sesión").performScrollTo().performClick()
        awaitNode(hasText("Catálogo de series"))
    }

    private fun awaitStart() {
        compose.waitUntil(timeoutMillis = 30_000) {
            exists(hasText("Iniciar sesión")) || exists(hasText("Cerrar sesión"))
        }
    }

    @Test fun loginValidoAbreCatalogo() {
        awaitStart()
        if (exists(hasText("Cerrar sesión"))) {
            compose.onNodeWithText("Cerrar sesión").performClick()
            awaitNode(hasText("Iniciar sesión"))
        }
        signIn()
        compose.onNodeWithText("Catálogo de series").assertIsDisplayed()
        compose.onNodeWithText("Iniciar sesión").assertDoesNotExist()
    }

    @Test fun pulsarSerieAbreSuDetalle() {
        awaitStart()
        if (exists(hasText("Iniciar sesión"))) signIn()
        val posters = hasContentDescription("Póster de la serie ", substring = true) and hasClickAction()
        awaitNode(posters)
        val first = compose.onAllNodes(posters)[0]
        val title = first.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription]
            .first().removePrefix("Póster de la serie ")
        first.performClick()
        awaitNode(hasText("Sinopsis"))
        compose.onNodeWithText(title).assertIsDisplayed()
        compose.onNodeWithText("Volver al catálogo").assertIsDisplayed()
    }
}
