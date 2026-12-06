package ucb.playswap

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

/** Opt in only on a fresh development seed. Run each step in a new app process. */
class LiveExchangeUiTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val args get() = InstrumentationRegistry.getArguments()

    private fun capture(name: String) {
        if (args.getString("captureDemo") != "true") return
        val image = ui.onRoot().captureToImage().asAndroidBitmap()
        ui.activity.filesDir.resolve("demo-$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun awaitNode(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        ui.waitUntil(15_000) { ui.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        return ui.onAllNodes(matcher).onFirst()
    }

    private fun tag(value: String) = awaitNode(hasTestTag(value))
    private fun label(en: String, es: String) = awaitNode(hasText(en) or hasText(es))
    private fun click(en: String, es: String) {
        val node = label(en, es)
        if (hasAnyAncestor(hasScrollAction()).matches(node.fetchSemanticsNode())) node.performScrollTo()
        node.performClick()
    }

    private fun login(email: String) {
        tag("login.email")
        capture("login")
        tag("login.email").performTextInput(email)
        tag("login.password").performTextInput(requireNotNull(args.getString("demoPassword")))
        tag("login.submit").performScrollTo().performClick()
        tag("home.inbox")
    }

    private fun switchAccount(email: String) {
        tag("nav.4").performClick()
        click("Settings", "Configuración")
        click("Sign out", "Cerrar sesión")
        login(email)
    }

    private fun checkInbox(english: String, spanish: String) {
        tag("home.inbox").performClick()
        label(english, spanish).assertExists()
        capture(if (english.startsWith("You received")) "inbox-proposed" else "inbox-accepted")
        click("Mark as read", "Marcar como leída")
        val unread = hasText("Mark as read") or hasText("Marcar como leída")
        ui.waitUntil(10_000) { ui.onAllNodes(unread).fetchSemanticsNodes().isEmpty() }
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
        tag("home.inbox").performClick()
        label(english, spanish).assertExists()
        ui.onAllNodes(unread).assertCountEquals(0)
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
    }

    private fun active() {
        tag("nav.3").performClick()
        click("Active", "Activos")
        label("Accepted", "Aceptado").assertExists()
        label("Elden Ring", "Elden Ring").assertExists()
        label("God of War Ragnarok", "God of War Ragnarok").assertExists()
        capture("active")
    }

    @Test fun runDemoStep() {
        val step = args.getString("demoStep")
        assumeTrue(step != null)
        when (step) {
            "propose" -> {
                val start = awaitNode(hasTestTag("welcome.login") or hasTestTag("login.email") or hasText("Mateo Claros") or hasText("Sofía Valenzuela"))
                when {
                    hasTestTag("welcome.login").matches(start.fetchSemanticsNode()) -> {
                        start.performClick()
                        login("demo.mateo@example.test")
                    }
                    hasTestTag("login.email").matches(start.fetchSemanticsNode()) -> login("demo.mateo@example.test")
                    else -> switchAccount("demo.mateo@example.test")
                }
                label("Mateo Claros", "Mateo Claros")
                capture("home")
                tag("nav.1").performClick()
                awaitNode(hasSetTextAction()).performTextInput("Elden")
                label("Elden Ring", "Elden Ring")
                capture("search")
                click("Elden Ring", "Elden Ring")
                label("Sofía Valenzuela", "Sofía Valenzuela")
                capture("detail")
                click("Request exchange", "Solicitar intercambio")
                args.getString("remoteChip")?.let { tag("duration.$it").assertIsDisplayed() }
                capture("form")
                tag("proposal.submit").performClick()
                tag("proposal.confirmation").assertIsDisplayed()
                capture("sent")
            }
            "accept" -> {
                switchAccount("demo.sofia@example.test")
                checkInbox("You received an exchange proposal", "Recibiste una propuesta de intercambio")
                tag("nav.3").performClick()
                click("Accept", "Aceptar")
                ui.waitUntil(15_000) { ui.onAllNodes(hasText("Accept") or hasText("Aceptar")).fetchSemanticsNodes().isEmpty() }
                click("Active", "Activos")
                label("Accepted", "Aceptado").assertExists()
            }
            "checkReceiver" -> active()
            "readAcceptance" -> {
                switchAccount("demo.mateo@example.test")
                checkInbox("Your exchange was accepted", "Aceptaron tu intercambio")
                tag("nav.4").performClick()
                click("Settings", "Configuración")
                tag("language.es").performScrollTo().performClick()
                awaitNode(hasText("Configuración"))
                click("Dark", "Oscuro")
                label("Dark", "Oscuro").assertIsSelected()
                capture("settings")
                tag("nav.0").performClick()
                tag("home.inbox").performClick()
                awaitNode(hasText("Aceptaron tu intercambio"))
                ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
                active()
            }
            "checkProposer" -> {
                awaitNode(hasText("Juegos disponibles"))
                active()
            }
            else -> error("Unknown demo step")
        }
    }
}
