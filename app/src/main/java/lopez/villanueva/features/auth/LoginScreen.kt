package lopez.villanueva.features.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import lopez.villanueva.components.AppCheckbox
import lopez.villanueva.components.AppPrimaryButton
import lopez.villanueva.components.AppTextField
import lopez.villanueva.components.AppTextInputType

@Composable
fun LoginScreen(
    onLogin: (username: String, password: String, rememberForNotifications: Boolean) -> Unit,
    isLoading: Boolean = false,
    onCreateUser: () -> Unit = {},
    onLostPassword: () -> Unit = {},
) {
    var email by rememberSaveable { mutableStateOf("haloleyendee@gmail.com") }
    var password by remember { mutableStateOf("AA123456aa") }
    var formSubmitted by rememberSaveable { mutableStateOf(false) }
    var rememberForNotifications by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "T",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Text(
                text = "Bienvenido",
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Inicia sesión para gestionar tus tickets",
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    AppTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = "Usuario / Correo electrónico",
                        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                        inputType = AppTextInputType.Text,
                        required = true,
                        showErrors = formSubmitted,
                    )
                    AppTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = "Contraseña",
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        trailingIcon = null,
                        isPassword = true,
                        inputType = AppTextInputType.Password,
                        required = true,
                        showErrors = formSubmitted,
                    )
                    Row(modifier = Modifier.fillMaxWidth()) {
                        AppCheckbox(
                            label = "Recordarme",
                            checked = rememberForNotifications,
                            onCheckedChange = { rememberForNotifications = it },
                        )
                    }
                    AppPrimaryButton(
                        text = if (isLoading) "Conectando…" else "Iniciar sesión",
                        enabled = !isLoading,
                        onClick = {
                            formSubmitted = true
                            if (email.isNotBlank() && password.isNotBlank()) {
                                onLogin(email.trim(), password, rememberForNotifications)
                            }
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        TextButton(onClick = onLostPassword) {
                            Text("¿Olvidaste tu contraseña?")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            TextButton(onClick = onCreateUser) {
                Text("¿No tienes cuenta? Crear una")
            }
        }
    }
}
