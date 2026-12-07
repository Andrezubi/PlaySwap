package ucb.playswap

import ucb.playswap.core.config.data.ValidatedRemoteConfig
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test
import ucb.playswap.core.network.ApiFailure
import ucb.playswap.core.network.Failure
import ucb.playswap.core.theme.PlaySwapTheme
import ucb.playswap.feature.exchange.domain.model.*
import ucb.playswap.feature.exchange.domain.repository.ExchangeRepository
import ucb.playswap.feature.exchange.presentation.screen.*
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeViewModel

class ProposalUiTest {
    @get:Rule val compose = createComposeRule()

    private fun showForm(conflict: Boolean, remote: Boolean = false) {
        val repository = object : ExchangeRepository {
            override suspend fun copies(mine: Boolean, query: String, console: String?) = listOf(Copy(11, 1, "A", "Game A", "PS5"))
            override suspend fun comparison(id: Long) = Comparison(Copy(id, 2, "B", "Game B", "PS5"), emptyList(), emptyList(), 0)
            override suspend fun currentName() = "A"
            override suspend fun exchanges(tab: String, counterpartId: Long?) = emptyList<ExchangeRow>()
            override suspend fun reject(id: Long) = Unit
            override suspend fun confirmReturn(id: Long) = Unit
            override suspend fun accept(id: Long) = Unit
            override suspend fun propose(proposal: Proposal) {
                check(proposal == Proposal(2, listOf(11), listOf(22), if (remote) 21 else 14))
                if (conflict) throw ApiFailure(Failure.Conflict)
            }
        }
        val config = ValidatedRemoteConfig {
            if (!remote) throw java.io.IOException("Offline test")
            mapOf("exchange_duration_options_days" to "[3,21]", "exchange_duration_default_days" to "21")
        }
        val vm = ExchangeViewModel(repository, config)
        compose.setContent {
            PlaySwapTheme {
                var sent by remember { mutableStateOf(false) }
                if (sent) RequestSentScreen({})
                else RequestFormScreen("22", {}, { sent = true }, vm)
            }
        }
        if (remote) {
            compose.onNodeWithTag("duration.21").assertIsSelected()
            compose.onNodeWithTag("duration.14").assertDoesNotExist()
        } else {
            compose.onNodeWithTag("duration.7").assertExists()
            compose.onNodeWithTag("duration.30").assertExists()
            compose.onNodeWithTag("duration.14").assertIsSelected()
        }
        compose.onNodeWithTag("proposal.submit").assertIsEnabled().performClick()
    }

    @Test fun successfulSubmissionOpensConfirmation() {
        showForm(false)
        compose.onNodeWithTag("proposal.confirmation").assertIsDisplayed()
        compose.onNodeWithTag("proposal.submit").assertDoesNotExist()
    }

    @Test fun activatedOptionsChangeTheChipsAndSubmittedDuration() {
        showForm(conflict = false, remote = true)
        compose.onNodeWithTag("proposal.confirmation").assertIsDisplayed()
    }

    @Test fun failedSubmissionShowsErrorAndPreservesForm() {
        showForm(true)
        compose.onNodeWithTag("proposal.error").assertIsDisplayed()
        compose.onNodeWithTag("proposal.submit").assertIsDisplayed().assertIsEnabled()
        compose.onNodeWithText("Game A").assertExists()
        compose.onNodeWithTag("proposal.confirmation").assertDoesNotExist()
    }
}
