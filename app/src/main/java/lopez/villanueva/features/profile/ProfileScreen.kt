package lopez.villanueva.features.profile

import android.graphics.Bitmap
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.volley.toolbox.ImageRequest
import com.android.volley.toolbox.Volley
import lopez.villanueva.components.AppScreenLayout
import lopez.villanueva.components.AppSecondaryButton
import lopez.villanueva.data.api.ApiConfigStore
import lopez.villanueva.data.api.ZammadRoutes
import lopez.villanueva.data.api.ZammadUser

@Composable
fun ProfileScreen(currentUser: ZammadUser?, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val apiBaseUrl = remember(context) { ApiConfigStore(context).getApiBaseUrl() }
    val imageUrl = remember(apiBaseUrl, currentUser?.image) {
        val imageHash = currentUser?.image?.takeIf(String::isNotBlank)
        if (imageHash == null || apiBaseUrl == null) {
            null
        } else {
            "${apiBaseUrl.trimEnd('/')}/${ZammadRoutes.userImage(imageHash)}"
        }
    }
    val imageQueue = remember(context) { Volley.newRequestQueue(context.applicationContext) }
    val avatar = remember(imageUrl) { mutableStateOf<Bitmap?>(null) }
    val fullName = listOfNotNull(
        currentUser?.firstname?.trim()?.takeIf(String::isNotEmpty),
        currentUser?.lastname?.trim()?.takeIf(String::isNotEmpty),
    ).joinToString(" ").ifBlank {
        currentUser?.login?.takeIf(String::isNotBlank)
            ?: currentUser?.email?.takeIf(String::isNotBlank)
            ?: "Usuario"
    }
    val emailOrLogin = currentUser?.email?.takeIf(String::isNotBlank)
        ?: currentUser?.login?.takeIf(String::isNotBlank)

    DisposableEffect(imageUrl, imageQueue) {
        if (imageUrl == null) {
            onDispose { }
        } else {
            val request = ImageRequest(
                imageUrl,
                { avatar.value = it },
                0,
                0,
                ImageView.ScaleType.CENTER_CROP,
                Bitmap.Config.ARGB_8888,
                { avatar.value = null },
            )
            imageQueue.add(request)
            onDispose { request.cancel() }
        }
    }

    AppScreenLayout(title = "Perfil") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                val bitmap = avatar.value
                if (bitmap == null) {
                    val initials = fullName
                        .split(Regex("\\s+"))
                        .filter(String::isNotBlank)
                        .take(2)
                        .mapNotNull { it.firstOrNull()?.uppercaseChar()?.toString() }
                        .joinToString("")
                        .ifBlank { "?" }
                    Text(
                        initials,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Foto de perfil",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
            Text(
                fullName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            emailOrLogin?.let {
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            val details = listOfNotNull(
                currentUser?.department?.takeIf(String::isNotBlank)?.let { "Departamento" to it },
                currentUser?.phone?.takeIf(String::isNotBlank)?.let { "Teléfono" to it },
                currentUser?.mobile?.takeIf(String::isNotBlank)?.let { "Móvil" to it },
            )
            if (details.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        details.forEach { (label, value) ->
                            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(value, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            AppSecondaryButton(text = "Configuración", onClick = onOpenSettings)
        }
    }
}
