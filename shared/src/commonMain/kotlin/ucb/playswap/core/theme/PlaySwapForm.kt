package ucb.playswap.core.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import edu.ucb.ds.components.buttons.PrimaryButton

object PlaySwapSpacing {

    val ExtraSmall = 4.dp

    val Small = 8.dp

    val Medium = 12.dp

    val Large = 16.dp

    val ExtraLarge = 24.dp

    val Section = 32.dp
}

@Composable
fun PlaySwapFormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String,
    enabled: Boolean = true,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isError: Boolean = false
) {

    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(
            PlaySwapSpacing.Small
        )
    ) {

        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            enabled = enabled,
            singleLine = singleLine,
            minLines = minLines,
            isError = isError,
            shape = MaterialTheme.shapes.medium,
            textStyle = MaterialTheme.typography.bodyMedium,
            visualTransformation =
                if (isPassword) {

                    PasswordVisualTransformation()

                } else {

                    VisualTransformation.None
                },
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.onSurface,
                unfocusedTextColor = colors.onSurface,
                focusedBorderColor = colors.secondary,
                unfocusedBorderColor = colors.outlineVariant,
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                cursorColor = colors.secondary
            )
        )
    }

    Spacer(
        modifier = Modifier.height(
            PlaySwapSpacing.Large
        )
    )
}

@Composable
fun PlaySwapProgress(
    progress: Float,
    modifier: Modifier = Modifier
) {

    val colors = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(PlaySwapSpacing.ExtraSmall)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(colors.surfaceVariant)
    ) {

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(
                    progress.coerceIn(0f, 1f)
                )
                .background(colors.secondary)
        )
    }
}

@Composable
fun PlaySwapLoadingAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false
) {

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {

        PrimaryButton(
            label = if (loading) "" else label,
            onClick = onClick,
            enabled = enabled && !loading
        )

        if (loading) {

            CircularProgressIndicator(
                modifier = Modifier.size(
                    PlaySwapSpacing.ExtraLarge
                ),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )
        }
    }
}