package ucb.playswap.core.theme

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import edu.ucb.ds.theme.PlaySwapDsTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import playswap.shared.generated.resources.*
import ucb.playswap.core.network.Failure

fun Failure.textRes(): StringResource = when (this) {
    Failure.Validation -> Res.string.error_validation
    Failure.Unauthorized -> Res.string.error_login
    Failure.Forbidden -> Res.string.error_forbidden
    Failure.Missing -> Res.string.error_missing
    Failure.Conflict -> Res.string.error_conflict
    Failure.RateLimited -> Res.string.error_rate
    Failure.Network -> Res.string.error_network
    Failure.Server -> Res.string.error_server
}

@Composable
fun FailureText(failure: Failure, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(failure.textRes()),
        modifier = modifier,
        color = PlaySwapDsTheme.colors.error
    )
}
