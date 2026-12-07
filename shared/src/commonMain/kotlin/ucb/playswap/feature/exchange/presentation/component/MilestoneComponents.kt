package ucb.playswap.feature.exchange.presentation.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import edu.ucb.ds.theme.PlaySwapDsTheme
import org.jetbrains.compose.resources.stringResource
import playswap.shared.generated.resources.Res
import playswap.shared.generated.resources.retry
import ucb.playswap.core.network.Failure
import ucb.playswap.core.theme.FailureText
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeState
import ucb.playswap.feature.game.presentation.component.GameCoverImage

@Composable
fun LoadStatus(busy: Boolean, error: Failure?, retry: () -> Unit) {
    if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    error?.let {
        FailureText(it, Modifier.testTag("proposal.error"))
        TextButton(onClick = retry) { Text(stringResource(Res.string.retry)) }
    }
}

@Composable
fun LoadStatus(state: ExchangeState, retry: () -> Unit) {
    LoadStatus(busy = state.busy, error = state.error, retry = retry)
}

@Composable
fun Cover(title: String, modifier: Modifier = Modifier.size(44.dp)) {
    GameCoverImage(
        title = title,
        pictureKey = null,
        modifier = modifier.clip(PlaySwapDsTheme.shapes.small)
    )
}
