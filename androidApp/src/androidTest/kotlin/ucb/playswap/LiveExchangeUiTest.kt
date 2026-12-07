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

    private fun openForm() {
        tag("nav.1").performClick()
        awaitNode(hasSetTextAction()).performTextInput("Elden")
        click("Elden Ring", "Elden Ring")
        click("Request exchange", "Solicitar intercambio")
        ui.waitUntil(15_000) {
            ui.onAllNodes(hasTestTag("proposal.submit") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun enterAccount(sofia: Boolean) {
        val email = if (sofia) "demo.sofia@example.test" else "demo.mateo@example.test"
        val start = awaitNode(hasTestTag("welcome.login") or hasTestTag("login.email") or hasTestTag("home.inbox"))
        when {
            hasTestTag("welcome.login").matches(start.fetchSemanticsNode()) -> {
                start.performClick()
                login(email)
            }
            hasTestTag("login.email").matches(start.fetchSemanticsNode()) -> login(email)
            else -> switchAccount(email)
        }
        awaitNode(hasText(if (sofia) "Sofía Valenzuela" else "Mateo Claros"))
    }

    private fun history(en: String, es: String) {
        click("History", "Historial")
        label(en, es).assertExists()
    }

    private fun preview(own: Boolean, sofia: Boolean) {
        tag("nav.5").performClick()
        val games = if (sofia) "Elden Ring ↔ God of War Ragnarok" else "God of War Ragnarok ↔ Elden Ring"
        awaitNode(hasText(games)).assertExists()
        label(if (own) "You: Hola Mateo" else "Hola Mateo", if (own) "Tú: Hola Mateo" else "Hola Mateo").assertExists()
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
            "visualSofia" -> {
                tag("nav.4").performClick()
                click("Settings", "Configuración")
                tag("language.es").performScrollTo().performClick()
                awaitNode(hasText("Configuración"))
                click("Dark", "Oscuro")
                tag("nav.3").performClick()
                history("Completed", "Completado")
                capture("bilateral-history-es")
                preview(own = true, sofia = true)
                awaitNode(hasText("Tú: Hola Mateo"))
                capture("bilateral-chats-es")
            }
            "visualAndBack" -> {
                tag("nav.3").performClick()
                history("Completed", "Completado")
                capture("bilateral-history")
                tag("nav.5").performClick()
                awaitNode(hasText("Hola Mateo"))
                capture("bilateral-chats")
                val display = ui.activity.resources.displayMetrics
                val y = display.heightPixels / 2
                val gesture = "input swipe 1 $y ${display.widthPixels / 2} $y 300"
                android.os.ParcelFileDescriptor.AutoCloseInputStream(
                    InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(gesture)
                ).use { it.readBytes() }
                label("History", "Historial").assertIsDisplayed()
            }
            "loginMateo", "loginSofia" -> enterAccount(step == "loginSofia")
            "newProposal" -> {
                openForm()
                tag("proposal.submit").performClick()
                tag("proposal.confirmation").assertIsDisplayed()
            }
            "reject" -> {
                tag("nav.3").performClick()
                click("Reject", "Rechazar")
                ui.waitUntil(10_000) { ui.onAllNodes(hasText("Reject") or hasText("Rechazar")).fetchSemanticsNodes().isEmpty() }
                history("Rejected", "Rechazada")
            }
            "checkRejected" -> {
                tag("nav.3").performClick()
                history("Rejected", "Rechazada")
            }
            "acceptPending" -> {
                tag("nav.3").performClick()
                click("Accept", "Aceptar")
                ui.waitUntil(10_000) { ui.onAllNodes(hasText("Accept") or hasText("Aceptar")).fetchSemanticsNodes().isEmpty() }
            }
            "staleForm" -> {
                openForm()
                val ready = ui.activity.filesDir.resolve("stale-form-ready")
                ready.createNewFile()
                try {
                    val repo = org.koin.core.context.GlobalContext.get()
                        .get<ucb.playswap.feature.exchange.domain.repository.ExchangeRepository>()
                    kotlinx.coroutines.runBlocking {
                        kotlinx.coroutines.withTimeout(90_000) {
                            while (repo.copies(false, "Elden Ring").isNotEmpty()) kotlinx.coroutines.delay(500)
                        }
                    }
                    tag("proposal.submit").performClick()
                    tag("proposal.error").assertIsDisplayed()
                    ui.onNodeWithTag("proposal.confirmation").assertDoesNotExist()
                } finally { ready.delete() }
            }
            "sendFromSofia" -> {
                active()
                click("Send message", "Enviar mensaje")
                tag("chat.draft").performTextInput("Hola Mateo")
                awaitNode(hasTestTag("chat.send") and isEnabled()).performClick()
                awaitNode(hasText("Hola Mateo") and hasAnyAncestor(hasTestTag("chat.messages"))).assertExists()
                preview(own = true, sofia = true)
            }
            "previewMateo" -> preview(own = false, sofia = false)
            "readBell" -> {
                val dot = hasTestTag("home.inbox.unread")
                ui.waitUntil(15_000) { ui.onAllNodes(dot, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
                tag("home.inbox").performClick()
                label("You have a new message.", "Tienes un mensaje nuevo.").assertExists()
                val read = hasText("Mark as read") or hasText("Marcar como leída")
                while (ui.onAllNodes(read).fetchSemanticsNodes().isNotEmpty()) {
                    val before = ui.onAllNodes(read).fetchSemanticsNodes().size
                    ui.onAllNodes(read).onFirst().performClick()
                    ui.waitUntil(10_000) { ui.onAllNodes(read).fetchSemanticsNodes().size < before }
                }
                ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
                tag("home.inbox")
                ui.waitUntil(10_000) { ui.onAllNodes(dot, useUnmergedTree = true).fetchSemanticsNodes().isEmpty() }
                ui.onNodeWithTag("home.inbox").assert(hasContentDescription("Notifications") or hasContentDescription("Notificaciones"))
            }
            "confirmFirst", "waiting", "confirmSecond" -> {
                active()
                if (step == "waiting") {
                    val repo = org.koin.core.context.GlobalContext.get()
                        .get<ucb.playswap.feature.exchange.domain.repository.ExchangeRepository>()
                    kotlinx.coroutines.runBlocking {
                        val before = repo.exchanges("active").single()
                        check(before.returnConfirmedByMe)
                        repo.confirmReturn(before.id)
                        check(repo.exchanges("active").single().returnConfirmedByMe)
                    }
                }
                if (step != "waiting") click("Confirm return", "Confirmar devolución")
                if (step == "confirmSecond") {
                    ui.waitUntil(10_000) { ui.onAllNodes(hasText("Accepted") or hasText("Aceptado")).fetchSemanticsNodes().isEmpty() }
                    history("Completed", "Completado")
                } else label("Waiting for the other person to confirm", "Esperando confirmación de la otra persona").assertExists()
            }
            "checkCompleted" -> {
                tag("nav.3").performClick()
                history("Completed", "Completado")
                tag("nav.1").performClick()
                val title = requireNotNull(args.getString("availableTitle"))
                awaitNode(hasText(title)).assertExists()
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
