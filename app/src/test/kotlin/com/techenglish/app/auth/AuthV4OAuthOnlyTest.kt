package com.techenglish.app.auth

import com.techenglish.app.core.security.OAuthCallbackHandler
import com.techenglish.app.feature.stage3.accountProviderLineRu
import com.techenglish.domain.model.AuthProvider
import com.techenglish.domain.model.AuthSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** fix(auth-v4): OAuth-only sign-in, auto-return and an account screen without technical jargon. */
class AuthV4OAuthOnlyTest {

    private fun appRoot(): File = listOf(
        File("src/main/kotlin/com/techenglish/app"),
        File("app/src/main/kotlin/com/techenglish/app")
    ).first { it.isDirectory }

    @Test
    fun `sign-in snackbar names the provider brand instead of the enum constant`() {
        assertEquals("Вход через Google выполнен (@neo)", OAuthCallbackHandler.signInSuccessMessageRu("GOOGLE", "neo"))
        assertEquals("Вход через GitHub выполнен (@neo)", OAuthCallbackHandler.signInSuccessMessageRu("github", "neo"))
    }

    @Test
    fun `provider line has no dangling bullet when the e-mail is empty`() {
        val noEmail = AuthSession(userId = "u1", username = "neo", email = "", provider = AuthProvider.GOOGLE)
        assertEquals("Вход через Google", accountProviderLineRu(noEmail))
        val withEmail = noEmail.copy(email = "neo@example.com", provider = AuthProvider.GITHUB)
        assertEquals("Вход через GitHub · neo@example.com", accountProviderLineRu(withEmail))
    }

    @Test
    fun `auth screen is OAuth-only and every sign-in button routes to it`() {
        val root = appRoot()
        val auth = File(root, "feature/auth/AuthScreen.kt").readText()
        assertTrue(auth.contains("TechMascotBadge"))
        assertTrue(auth.contains("Продолжить с Google"))
        assertTrue(auth.contains("Продолжить с GitHub"))
        listOf("OutlinedTextField", "Пароль", "OTA", "Backend API", "Адрес сервера", "Удалить аккаунт").forEach {
            assertFalse("AuthScreen must not contain «$it»", auth.contains(it))
        }

        val nav = File(root, "core/navigation/AppNavigation.kt").readText()
        assertFalse("No sign-in button may lead to the account settings", nav.contains("onOpenSignIn = { navigateSafe(Routes.CLOUD_ACCOUNT_SYNC) }"))
        assertTrue(Regex("""onOpenSignIn = \{ navigateSafe\(Routes\.AUTH\) \}""").findAll(nav).count() >= 5)
    }

    @Test
    fun `account settings screen hides jargon and manual guest linking`() {
        val src = File(appRoot(), "feature/stage3/CloudAccountSyncScreen.kt").readText()
        listOf(
            "ContentPackImporter", "SHA256", "Backend API", "Адрес сервера", "Привязать гостя",
            "OutlinedTextField", "Войти по Email", "labelRu} •"
        ).forEach { assertFalse("CloudAccountSyncScreen must not contain «$it»", src.contains(it)) }
        assertTrue(src.contains("Аккаунт и синхронизация"))
        assertTrue("Delete button is shown only to signed-in users", src.contains("if (!isGuest) {"))
    }
}
