This is a Kotlin Multiplatform project targeting Android, iOS.

* [/iosApp](./iosApp/iosApp) contains an iOS application. Even if you’re sharing your UI with Compose Multiplatform,
  you need this entry point for your iOS app. This is also where you should add SwiftUI code for your project.

* [/shared](./shared/src) is for code that will be shared across your Compose Multiplatform applications.
  It contains several subfolders:
  - [commonMain](./shared/src/commonMain/kotlin) is for code that’s common for all targets.
  - Other folders are for Kotlin code that will be compiled for only the platform indicated in the folder name.
    For example, if you want to use Apple’s CoreCrypto for the iOS part of your Kotlin app,
    the [iosMain](./shared/src/iosMain/kotlin) folder would be the right place for such calls.
    Similarly, if you want to edit the Desktop (JVM) specific part, the [jvmMain](./shared/src/jvmMain/kotlin)
    folder is the appropriate location.

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and options:

- Android app: `./gradlew :androidApp:assembleDebug`
- iOS app: open the [/iosApp](./iosApp) directory in Xcode and run it from there.

### Running tests

Use the run button in your IDE's editor gutter, or run tests using Gradle tasks:

- Android tests: `./gradlew :shared:testAndroidHostTest`
- iOS tests: `./gradlew :shared:iosSimulatorArm64Test`

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…

### Demo Android de la bandeja y Firebase Remote Config

Usar un APK debug, la API de desarrollo y dos cuentas con copias disponibles. En el emulador, `adb reverse tcp:5080 tcp:5080` conecta el APK con la API local del puerto 5080.

1. A propone el intercambio. B entra a **Inicio → campana**, comprueba «Recibiste una propuesta de intercambio», pulsa **Marcar como leída** y vuelve a abrir la bandeja. La fila debe seguir visible y haber perdido la acción de marcar.
2. B acepta en **Intercambios → Pendientes**. A vuelve a iniciar sesión y abre la campana. Debe ver «Aceptaron tu intercambio». Repetir la comprobación de lectura con A. La bandeja consulta la API autenticada en cada apertura. El listado y el marcado funcionan sobre la tabla `Notification`.
3. Para la demo de duración, abrir **Solicitar intercambio** y anotar los chips y el seleccionado (valores compilados: 7, **14**, 30). En **Firebase Console → Remote Config** del proyecto de desarrollo asociado al APK, crear o editar los dos parámetros de duración de la tabla, asignar `[3,21,30]` y `21`, y **publicar los cambios**. Volver al detalle y abrir un formulario nuevo con internet. Deben mostrarse 3, **21**, 30 y Personalizada. Registrar la versión de la plantilla y capturas antes/después. Al terminar, restablecer los valores previos si el proyecto es compartido.

| Parámetro | Tipo en Firebase | Valor compilado |
|---|---|---|
| `exchange_duration_options_days` | JSON | `[7,14,30]` |
| `exchange_duration_default_days` | Number (entero) | `14` |
| `exchange_max_custom_duration_days` | Number (entero) | `90` |
| `search_distance_options_km` | JSON | `[1,5,10]` |
| `search_distance_default_km` | Number | `5` |
| `chat_poll_interval_seconds` | Number (entero) | `5` |

La versión debug permite una consulta por apertura sin intervalo mínimo. En producción rige el intervalo del SDK. El formulario arranca con los valores compilados y aplica los recibidos sin sustituir una duración que el usuario ya eligió. La validación sigue `docs/decisions.md` §7. La UI descarta duraciones superiores a los 90 días que acepta el servidor y limita las personalizadas al menor de ambos máximos. Un fallo de Firebase conserva los valores compilados; para enviar una propuesta sigue siendo necesaria la API de PlaySwap. Los chips de distancia se mantienen deshabilitados mientras falta la búsqueda por ubicación. El intervalo de chat queda disponible para el futuro sondeo REST.

La prueba instrumentada de la demo inyecta parámetros y un fallo de red. La comprobación contra una plantilla publicada requiere acceso al proyecto Firebase de desarrollo. [Documentación de Firebase para Android](https://firebase.google.com/docs/remote-config/get-started?platform=android)
