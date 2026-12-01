# My Application

Aplicación Android nativa con Kotlin y Jetpack Compose. Este documento resume los patrones que se usan con frecuencia y cómo extender el proyecto sin mezclar UI, navegación y acceso a datos.

## Requisitos y ejecución

- Android Studio con el Android SDK del proyecto (`compileSdk 37`, `minSdk 26`).
- La app se compila con `app:assembleDebug`.
- Las dependencias y sus versiones se declaran en `gradle/libs.versions.toml`; los módulos las referencian desde `app/build.gradle.kts`.

La app ya incluye Compose Material 3, Material Icons Extended, Volley y Kotlin Serialization. El permiso `INTERNET` está declarado en el manifest.

## Estructura actual

Código principal: `app/src/main/java/lopez/villanueva/`.

```text
MainActivity.kt
components/
  AppButtons.kt
  AppPreferenceControls.kt
  AppSelectionControls.kt
  AppTextFields.kt
  AppTopBar.kt
features/
  auth/LoginScreen.kt
  dashboard/DashboardScreen.kt
  profile/ProfileScreen.kt
  settings/SettingsScreen.kt
  tickets/TicketsScreen.kt
  tickets/CreateTicketScreen.kt
navigation/
  AppRoute.kt
  AppRouter.kt
  AppRouterHost.kt
data/
  api/ApiClient.kt
  api/ApiResult.kt
  serialization/AppJson.kt
  session/EncryptedJsonCache.kt
  session/EncryptedSessionStore.kt
  session/SessionTokens.kt
ui/theme/
  Color.kt
  Theme.kt
  Type.kt
```

| Paquete | Responsabilidad |
| --- | --- |
| `features` | Pantallas organizadas por flujo o funcionalidad. La UI presenta estado y emite acciones. |
| `components` | Controles reutilizables de Compose, agrupados por familia. |
| `navigation` | Rutas tipadas, pila de navegación, back y asociación de rutas con pantallas. |
| `ui.theme` | Tema Material 3, colores y tipografía. El tema dinámico se activa desde `MainActivity`. |
| `data.api` | Solicitudes HTTP con Volley, autenticación Bearer y resultado/error tipados. |
| `data.serialization` | Configuración compartida de Kotlin Serialization y JSON. |
| `data.session` | Modelo de tokens, almacenamiento de sesión y caché JSON cifrada. |

## Navegación

Las rutas se declaran como objetos en `AppRoute`; agrega una ruta ahí y conecta su pantalla en `AppRouterHost`. `AppRouter` conserva la pila y expone `navigate`, `replace`, `navigateToTopLevel` y `popBackStack`.

```kotlin
// Desde el host o una acción de pantalla conectada por el host:
router.navigate(AppRoute.Tickets)

// Volver a la pantalla previa:
router.popBackStack()

// Reemplazar el flujo, por ejemplo tras iniciar/cerrar sesión:
router.replace(AppRoute.Dashboard)
```

Las pantallas reciben lambdas (`onBack`, `onCreateTicket`, etc.) en vez de depender directamente del router. Mantén ese patrón: el host decide qué ruta corresponde a cada acción.

## Componentes Compose

Importa el componente de su familia en `components` y úsalo en la pantalla que lo necesita:

```kotlin
AppPrimaryButton(text = "Guardar", onClick = onSave)

AppTextField(
    value = email,
    onValueChange = { email = it },
    label = "Correo electrónico",
    inputType = AppTextInputType.Email,
    required = true,
    showErrors = formSubmitted,
)
```

- `AppButtons.kt`: acciones primarias y secundarias.
- `AppTextFields.kt`: campos de texto, tipo de teclado, iconos, contraseña y errores de requerido.
- `AppSelectionControls.kt`: chips de filtro y selección segmentada.
- `AppPreferenceControls.kt`: switches y tarjetas expandibles.
- `AppTopBar.kt`: barra superior compartida.

Para un campo requerido, `AppTextField` muestra el error luego de perder el foco o cuando `showErrors` vale `true`. En formularios, activa `showErrors` al intentar enviar y valida los valores antes de continuar. Usa roles de `MaterialTheme.colorScheme` en controles y pantallas; no introduzcas colores fijos para texto o superficies.

## Modelos JSON

Los DTO que viajan por la API deben ser serializables. Usa `@SerialName` cuando el nombre JSON del servidor no siga el nombre Kotlin. Mantén los DTO cerca de la fuente remota; no reutilices una entidad de UI como contrato de red.

```kotlin
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CreateTicketRequest(
    @SerialName("subject") val title: String,
    val description: String,
)

@Serializable
data class TicketDto(
    val id: String,
    @SerialName("subject") val title: String,
)
```

`AppJson.format` configura el JSON compartido (`ignoreUnknownKeys = true`, `explicitNulls = false`). Usa `serializer()` generado por el plugin Kotlin Serialization para pasar modelos a la capa de red o a la caché.

## Solicitudes a la API

Crea `ApiClient` una vez en un ámbito de aplicación o de inyección de dependencias, no dentro de cada recomposición o pantalla. Configura una URL base HTTPS y un proveedor de token de acceso actual. El proveedor se consulta en el hilo de red de Volley, así que debe ser rápido y seguro entre hilos; normalmente devuelve un token que ya está en memoria.

```kotlin
val apiClient = ApiClient(
    context = applicationContext,
    baseUrl = "https://api.example.com",
    accessTokenProvider = { tokenRepository.currentAccessToken },
)
```

Los endpoints son relativos a la URL base. Para enviar un objeto y recibir una respuesta tipada:

```kotlin
val request = CreateTicketRequest(
    title = "No puedo iniciar sesión",
    description = "La aplicación muestra un error al autenticarme.",
)
val requestTag = Any() // Conserva el mismo tag para poder cancelar esta solicitud.

apiClient.post(
    endpoint = "tickets",
    body = request,
    bodySerializer = CreateTicketRequest.serializer(),
    responseSerializer = TicketDto.serializer(),
    tag = requestTag,
) { result ->
    when (result) {
        is ApiResult.Success -> renderTicket(result.data)
        is ApiResult.Failure -> showError(
            message = result.error.message,
            statusCode = result.error.statusCode,
        )
    }
}
```

También están disponibles `get`, `put`, `delete` y `cancelAll(tag)`. Los callbacks de Volley se entregan en el hilo principal; actualiza el estado de UI desde ahí, pero mueve trabajo de disco o CPU a `Dispatchers.IO` o `Dispatchers.Default`. Los errores distinguen estado HTTP, fallo de red y fallo de serialización. La petición no usa la caché HTTP de Volley y el token se envía en `Authorization: Bearer ...` cuando el proveedor devuelve un valor.

No coloques tokens ni secretos dentro de URLs, logs o código fuente. El cliente rechaza bases que no sean HTTPS y endpoints absolutos.

## Sesión y caché cifrada

`EncryptedSessionStore` ofrece operaciones tipadas para `SessionTokens`:

```kotlin
val sessionStore = EncryptedSessionStore(applicationContext)

// Ejecutar siempre fuera del hilo principal:
withContext(Dispatchers.IO) {
    sessionStore.save(tokens)
    val restoredSession = sessionStore.load()
}

// Al cerrar sesión:
withContext(Dispatchers.IO) {
    sessionStore.clear()
}
```

`clear()` elimina solo la entrada de sesión. La clase delega el cifrado y almacenamiento en `EncryptedJsonCache`, que permite guardar otros modelos serializables por clave:

```kotlin
@Serializable
data class UserProfileDto(val id: String, val displayName: String)

val cache = EncryptedJsonCache(applicationContext)

withContext(Dispatchers.IO) {
    cache.put("user_profile", profile, UserProfileDto.serializer())
    val cachedProfile = cache.get("user_profile", UserProfileDto.serializer())
}
```

Para datos dinámicos que ya estén representados como JSON, usa `JsonElement` (`JsonObject`, `JsonArray`, `JsonPrimitive` o `JsonNull`):

```kotlin
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

withContext(Dispatchers.IO) {
    cache.putJson(
        key = "ticket_draft",
        value = buildJsonObject {
            put("title", JsonPrimitive("Solicitud nueva"))
            put("priority", JsonPrimitive(2))
        },
        expiresAtEpochMillis = System.currentTimeMillis() + 60 * 60 * 1000L,
    )

    val draft = cache.getJson("ticket_draft")
    cache.remove("ticket_draft")
}
```

`expiresAtEpochMillis` es una fecha absoluta en milisegundos desde epoch; omítela para no expirar el valor. `get`/`getJson` devuelven `null` ante un miss o una entrada expirada. Fallos de descifrado, archivo o serialización se propagan: no se convierten silenciosamente en misses. `clearAll()` borra las entradas genéricas y elimina la clave de Android Keystore.

El archivo está en almacenamiento privado, se cifra con AES-GCM y una clave no exportable de Android Keystore, y se escribe atómicamente. `EncryptedSessionStore` y `EncryptedJsonCache` tienen métodos anotados `@WorkerThread`: no los llames directamente desde una pantalla en el hilo principal. La carpeta `encrypted_data/` (y la carpeta `session/` heredada) está excluida de backup y transferencia de dispositivo.

Kotlin no serializa cualquier instancia arbitraria de `Any` automáticamente. Para modelos, agrega `@Serializable` y pasa su serializer; para estructuras flexibles tipo diccionario, usa `JsonObject`/`JsonArray`. Colecciones de modelos pueden usar los serializers de colecciones de `kotlinx.serialization`.

## Cómo crecer el proyecto

Las pantallas actuales son pequeñas y pueden usar datos de ejemplo. Cuando una funcionalidad necesite lógica de negocio y datos remotos/locales, evita llamar `ApiClient` directamente desde el Composable. Añade un `ViewModel` para estado/eventos y un repositorio como punto de entrada de datos. Una evolución posible:

```text
features/
  tickets/
    TicketsScreen.kt
    TicketsViewModel.kt
    TicketsUiState.kt
    components/

domain/
  model/Ticket.kt
  repository/TicketRepository.kt
  usecase/GetTickets.kt

data/
  remote/api/ApiClient.kt
  remote/dto/TicketDto.kt
  local/cache/EncryptedJsonCache.kt
  repository/TicketRepositoryImpl.kt
```

- `domain/model` contiene modelos de negocio sin anotaciones Android o de red.
- `data/remote/dto` contiene contratos JSON (`@Serializable`) específicos del servidor.
- `data/repository` coordina API y almacenamiento, y convierte DTO a modelos de dominio (`toDomain()`); mantiene conversión inversa para solicitudes cuando sea necesaria.
- `domain/repository` declara interfaces; los casos de uso encapsulan operaciones de negocio solo cuando aporten valor.
- `features/<feature>` contiene UI, estado y componentes propios de esa funcionalidad. Los controles que se reutilicen entre features pertenecen a `components`.
- `data/session` queda para sesión/autenticación; al crecer, conviene mover la caché genérica a `data/local/cache` o `data/cache` y dejar `EncryptedSessionStore` como wrapper tipado.
- Coloca pruebas junto a la capa correspondiente (`src/test` para lógica pura y `src/androidTest` para APIs que requieren Android/Keystore). Usa repositorios falsos para probar ViewModels sin red real.

Al agregar una librería, registra versión y alias en `gradle/libs.versions.toml`, úsalo desde `app/build.gradle.kts` y sincroniza Gradle. No agregues credenciales ni URLs privadas al repositorio; inyecta la configuración de entorno desde la configuración local/CI.
