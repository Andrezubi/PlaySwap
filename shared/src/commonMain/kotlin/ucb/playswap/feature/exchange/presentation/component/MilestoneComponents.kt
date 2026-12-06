package ucb.playswap.feature.exchange.presentation.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.*
import playswap.shared.generated.resources.*
import ucb.playswap.core.network.Failure
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeState

@Composable
fun FailureText(failure: Failure) {
    val resource = when (failure) {
        Failure.Validation -> Res.string.error_validation
        Failure.Unauthorized -> Res.string.error_login
        Failure.Forbidden -> Res.string.error_forbidden
        Failure.Missing -> Res.string.error_missing
        Failure.Conflict -> Res.string.error_conflict
        Failure.RateLimited -> Res.string.error_rate
        Failure.Network -> Res.string.error_network
        Failure.Server -> Res.string.error_server
    }
    Text(stringResource(resource), modifier = Modifier.testTag("proposal.error"), color = MaterialTheme.colorScheme.error)
}

@Composable
fun LoadStatus(state: ExchangeState, retry: () -> Unit) {
    if (state.busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    state.error?.let {
        FailureText(it)
        TextButton(onClick = retry) { Text(stringResource(Res.string.retry)) }
    }
}

@Composable
fun Cover(title: String, modifier: Modifier = Modifier.size(44.dp)) {
    val art = when (title.lowercase()) {
        "elden ring" -> Res.drawable.elden_ring
        "god of war ragnarok" -> Res.drawable.god_of_war
        "hogwarts legacy" -> Res.drawable.hogwarts_legacy
        else -> null
    }
    if (art == null) Box(modifier) { ucb.playswap.core.theme.GamePadIcon(modifier = Modifier.size(28.dp)) }
    else Image(painterResource(art), title, modifier.clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
}
