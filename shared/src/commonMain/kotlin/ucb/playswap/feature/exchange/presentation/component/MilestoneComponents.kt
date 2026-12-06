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
import ucb.playswap.core.theme.FailureText
import ucb.playswap.feature.exchange.presentation.viewmodel.ExchangeState

@Composable
fun LoadStatus(state: ExchangeState, retry: () -> Unit) {
    if (state.busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    state.error?.let {
        FailureText(it, Modifier.testTag("proposal.error"))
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
