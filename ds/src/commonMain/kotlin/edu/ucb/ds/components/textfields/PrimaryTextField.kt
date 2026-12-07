package edu.ucb.ds.components.textfields

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.input.VisualTransformation
import edu.ucb.ds.theme.PlaySwapDsTheme

@Composable
fun PrimaryTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: (@Composable () -> Unit)? = null,
    label: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    shape: Shape = PlaySwapDsTheme.shapes.input,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = PlaySwapDsTheme.colors.secondary,
        unfocusedBorderColor = PlaySwapDsTheme.colors.outlineVariant,
        focusedContainerColor = PlaySwapDsTheme.colors.surface,
        unfocusedContainerColor = PlaySwapDsTheme.colors.surface
    )
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = placeholder,
        label = label,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        maxLines = maxLines,
        visualTransformation = visualTransformation,
        shape = shape,
        colors = colors
    )
}
