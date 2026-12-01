package lopez.villanueva.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    required: Boolean = false,
    showErrors: Boolean = false,
    isPassword: Boolean = false,
    inputType: AppTextInputType = AppTextInputType.Text,
    minLines: Int = 1,
    maxLines: Int = if (minLines > 1) minLines else 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    var passwordVisible by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    var hasLostFocus by remember { mutableStateOf(false) }
    val keyboardType = when (inputType) {
        AppTextInputType.Email -> KeyboardType.Email
        AppTextInputType.Password -> KeyboardType.Password
        AppTextInputType.Number -> KeyboardType.Number
        AppTextInputType.Phone -> KeyboardType.Phone
        AppTextInputType.Decimal -> KeyboardType.Decimal
        AppTextInputType.Uri -> KeyboardType.Uri
        AppTextInputType.Text -> KeyboardType.Text
    }
    val effectiveVisualTransformation = if (isPassword && !passwordVisible) {
        PasswordVisualTransformation()
    } else {
        visualTransformation
    }
    val showRequiredError = required && value.isBlank() && (showErrors || hasLostFocus)

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(if (required) "$label *" else label) },
        leadingIcon = leadingIcon,
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña",
                    )
                }
            }
        } else {
            trailingIcon
        },
        supportingText = if (showRequiredError) {
            { Text("Este campo es obligatorio") }
        } else {
            null
        },
        isError = showRequiredError,
        visualTransformation = effectiveVisualTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        keyboardActions = keyboardActions,
        singleLine = minLines == 1 && maxLines == 1,
        minLines = minLines,
        maxLines = maxLines,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .onFocusChanged { focusState ->
                if (focusState.isFocused) {
                    wasFocused = true
                } else if (wasFocused) {
                    hasLostFocus = true
                }
            }
            .fillMaxWidth(),
    )
}

enum class AppTextInputType {
    Text,
    Email,
    Password,
    Number,
    Phone,
    Decimal,
    Uri,
}
