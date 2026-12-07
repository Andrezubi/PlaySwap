# PlaySwap · Entrega Android

Mateo ofrece **God of War Ragnarok** por **Elden Ring**, la copia de Sofía. La propuesta, la aceptación y las notificaciones se guardan en MySQL. Android conserva el JWT cifrado con Keystore y las preferencias en DataStore.

## Preparar la demo en Windows

Desde la raíz de la rama `adrian/chats`, usar PowerShell, el SDK .NET 10, Android Studio con JBR y el SDK de Android 37. Elegir **una** de las dos opciones de MySQL. Ambas utilizan `127.0.0.1:3309` y publican la API en `127.0.0.1:5080`.

### En el equipo de Marvin, con MySQL portátil

El ZIP oficial de MySQL Community Server 9.5.0 está extraído en la carpeta temporal. En otro equipo, extraer la distribución ZIP de Windows de MySQL 9 y pasar su carpeta `bin`. El lanzador pide dos claves distintas de al menos 12 caracteres, inicializa una base nueva con `DATABASE.txt` y carga catálogo, cuentas y copias. Mantener abierta esta consola durante la exposición. Ctrl+C detiene la sesión. Cada ejecución usa su propio directorio de datos, de modo que se puede repetir el intercambio con copias disponibles.

```powershell
.\backend\Start-PortableDemo.ps1 -MySqlBin "$env:TEMP\playswap-mysql-9.5.0-bin\mysql-9.5.0-winx64\bin"
```

### Con Docker y un volumen de desarrollo

Para ensayar desde cero, elegir un nombre de proyecto nuevo con el puerto libre. Para reabrir un volumen, conservar el nombre de proyecto y las claves de esa sesión. El seed crea las cuentas que faltan y conserva las copias ya reservadas.

```powershell
function Read-Secret($label) {
    [pscredential]::new('demo', (Read-Host $label -AsSecureString)).GetNetworkCredential().Password
}
$env:PLAYSWAP_DB_PASSWORD = Read-Secret 'Clave MySQL de playswap (alfanumérica)'
$env:PLAYSWAP_ROOT_PASSWORD = Read-Secret 'Clave root de MySQL'
$env:Demo__PasswordA = Read-Secret 'Clave de Mateo (12+ caracteres)'
$env:Demo__PasswordB = Read-Secret 'Clave de Sofía (distinta, 12+ caracteres)'
$project = 'playswap-demo-' + (Get-Date -Format 'yyyyMMddHHmmss')
docker compose -p $project -f backend/compose.yaml up -d --wait
$env:ConnectionStrings__SwapPlay = "server=127.0.0.1;port=3309;database=SwapPlayDB;user=playswap;password=$env:PLAYSWAP_DB_PASSWORD"
$env:ASPNETCORE_ENVIRONMENT = 'Development'
$env:Jwt__Issuer = 'playswap-dev'
$env:Jwt__Audience = 'playswap-android'
$env:Jwt__Key = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
$env:Jwt__Minutes = '120'
dotnet run --no-launch-profile --project backend/PlaySwap.Api -- --seed-demo
dotnet run --no-launch-profile --no-build --project backend/PlaySwap.Api -- --urls http://127.0.0.1:5080
```

Al terminar, detener la API y ejecutar `docker compose -p $project -f backend/compose.yaml stop` en la misma consola. Swagger de desarrollo se abre en [la API local](http://127.0.0.1:5080/swagger/index.html).

### Android y pruebas

En una segunda consola, arrancar el AVD desde Device Manager si aún está apagado. El APK debug acepta la API HTTP en loopback. Usar un único dispositivo Android de demo o seleccionar su número de serie con `ANDROID_SERIAL`.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb devices -l
& $adb reverse tcp:5080 tcp:5080
.\gradlew.bat :androidApp:installDebug --console=plain
& $adb shell am start -n ucb.playswap/.MainActivity
```

```powershell
.\gradlew.bat :androidApp:assembleDebug :shared:testAndroidHostTest :androidApp:connectedDebugAndroidTest --console=plain
dotnet build backend/PlaySwap.slnx --verbosity quiet
dotnet test backend/PlaySwap.slnx --no-build --filter 'Category!=MySQL9' --verbosity quiet
dotnet test backend/PlaySwap.slnx --no-build --filter 'Category=MySQL9' --logger 'console;verbosity=normal'
```

En Windows también se puede ejecutar la misma prueba de integración sobre otra instancia portátil nueva con ambos puertos libres. Ejecutar `.\backend\Start-PortableDemo.ps1 -MySqlBin "$env:TEMP\playswap-mysql-9.5.0-bin\mysql-9.5.0-winx64\bin" -IntegrationTest`. El script comprueba la versión y la prueba comprueba el directorio temporal y que la base esté vacía antes de insertar datos.

El último comando Gradle ejecuta las pruebas de UI. El comando .NET con el filtro `Category=MySQL9`, sin el lanzador portátil, requiere el motor Docker para crear un contenedor desechable `mysql:9`. Las pruebas instrumentadas de rutina usan dobles para la red. Las dos pruebas que dependen de una plantilla publicada o de cuentas reales se activan por separado.

Para repetir el ensayo instrumentado en un AVD de pruebas, iniciar una base aislada nueva, compilar el APK de pruebas y ejecutar el script siguiente. Pide las claves del seed cuando las variables de entorno no existen. Fuerza el cierre del proceso Android entre etapas y verifica ambos buzones, las dos vistas de Activos y el idioma tras reiniciar. El ensayo reserva ambas copias. Para la exposición usar otra ejecución nueva del lanzador.

```powershell
.\gradlew.bat :androidApp:assembleDebug :androidApp:assembleDebugAndroidTest --console=plain
.\androidApp\Test-LiveDemo.ps1 -RemoteChip 15
```

El argumento `-RemoteChip 15` corresponde a la plantilla observada el 6 de diciembre. Usar `-RemoteChip 21` si el equipo publica esa opción. El script permite omitir la comprobación específica de ese chip.

## Guion de cuatro minutos

| Tiempo | Cuenta y pantalla | Qué comprobar |
|---|---|---|
| 0:00–0:45 | Mateo · Bienvenida → Iniciar sesión → Buscar | Entrar como `demo.mateo@example.test`. Buscar «Elden», abrir la copia de Sofía y mostrar la comparación. El nombre y los juegos vienen por REST. |
| 0:45–1:20 | Mateo · Solicitar intercambio | Mostrar su copia ofrecida y la duración seleccionada. Enviar una vez, enseñar la confirmación y volver a Inicio. |
| 1:20–2:20 | Sofía · Inicio → campana → Intercambios | Salir por Perfil → Configuración → Cerrar sesión. Entrar como `demo.sofia@example.test`. Abrir la propuesta en la bandeja, marcarla leída y reabrir la campana. En Pendientes pulsar Aceptar y abrir Activos. |
| 2:20–3:05 | Sofía · Activos tras reiniciar | Forzar el cierre y volver a abrir con los comandos de abajo. Mostrar las mismas dos carátulas y la contraparte en Activos. |
| 3:05–4:10 | Mateo · Inicio → campana → Perfil → Configuración | Volver a Mateo. Mostrar «Aceptaron tu intercambio», marcar como leída y reabrir. En Configuración elegir English y volver a la bandeja para ver el mismo evento traducido. |

```powershell
& $adb shell am force-stop ucb.playswap
& $adb shell am start -n ucb.playswap/.MainActivity
```

## Cómo defender la arquitectura

Las rutas móviles de la tabla parten de [shared/src/commonMain/kotlin/ucb/playswap](shared/src/commonMain/kotlin/ucb/playswap). `MainApplication.kt` inicia Koin en Android. `di/PlatformModule.android.kt` en `androidMain` aporta URL, sesión, preferencias y Firebase. `di/NetworkModule.kt`, `di/DataModule.kt` y `di/PresentationModule.kt` enlazan los puertos de dominio con Ktor y los ViewModels. Cada destino de `navigation/AppNavHost.kt` obtiene su ViewModel con Koin.

| Acción | Pantalla → estado/evento | Puerto → implementación |
|---|---|---|
| Entrar | `feature/auth/presentation/screen/AuthScreens.kt` → `feature/auth/presentation/viewmodel/AuthViewModel.kt` | `feature/auth/domain/repository/AuthRepository.kt` → `feature/auth/data/repository/AuthRepositoryImpl.kt` → POST /auth/login |
| Buscar y comparar | `feature/home/presentation/screen/HomeScreens.kt` y `feature/game/presentation/screen/GameScreens.kt` → `ExchangeViewModel.catalog/loadForm` | `feature/exchange/domain/repository/ExchangeRepository.kt` → `feature/exchange/data/repository/RestExchanges.kt` → GET /copies, GET /copies/{id}/comparison |
| Proponer y aceptar | `feature/exchange/presentation/screen/ExchangeScreens.kt` → `feature/exchange/presentation/viewmodel/ExchangeViewModel.kt` → `feature/exchange/domain/model/Proposal.kt` | `RestExchanges.kt` serializa copias y fechas UTC. `backend/PlaySwap.Infrastructure/ExchangeService.cs` persiste la propuesta, bloquea las copias al aceptar y escribe la notificación en la transacción. |
| Abrir y leer la bandeja | `feature/notification/presentation/NotificationsScreen.kt` → `NotificationViewModel.loadMore/markRead` | `feature/notification/domain/Notifications.kt` → `feature/notification/data/RestNotifications.kt` → GET /notifications y POST /notifications/{id}/read |
| Cambiar cuenta o idioma | `feature/profile/presentation/screen/ProfileScreens.kt` → `ProfileViewModel` / `PreferencesViewModel` | `feature/profile/data/RestProfile.kt` obtiene GET /profile. `feature/profile/data/StoredPreferences.kt` guarda idioma y tema locales. |

`core/network/KtorClient.kt` añade el JWT y traduce los errores HTTP. El repositorio convierte los DTO a modelos. El ViewModel publica el resultado en `StateFlow`, que Compose recoge con `collectAsStateWithLifecycle`. El éxito de login o envío llega una sola vez por `SharedFlow`. Las acciones de envío se deshabilitan mientras hay una petición en curso. La matriz de las 11 notas y los resultados de ejecución están en [tasks.md](tasks.md).

La correspondencia por pantalla y las capturas de la demo están en [el inventario del diseño](docs/FIGMA_INVENTORY.md).

## Firebase Remote Config

| Parámetro | Tipo en Firebase | Valor compilado |
|---|---|---|
| `exchange_duration_options_days` | JSON | `[7,14,30]` |
| `exchange_duration_default_days` | Number (entero) | `14` |
| `exchange_max_custom_duration_days` | Number (entero) | `90` |
| `search_distance_options_km` | JSON | `[1,5,10]` |
| `search_distance_default_km` | Number | `5` |
| `chat_poll_interval_seconds` | Number (entero) | `5` |

La versión debug permite una consulta por apertura sin intervalo mínimo. En producción rige el intervalo del SDK. El formulario arranca con los valores compilados y aplica los recibidos sin sustituir una duración que el usuario ya eligió. La validación sigue `docs/decisions.md` §7. La UI descarta duraciones superiores a los 90 días que acepta el servidor y limita las personalizadas al menor de ambos máximos. Un fallo de Firebase conserva los valores compilados; para enviar una propuesta sigue siendo necesaria la API de PlaySwap. Los chips de distancia se mantienen deshabilitados mientras falta la búsqueda por ubicación. El intervalo de chat queda disponible para el futuro sondeo REST.

**Proyecto del APK.** En `40f2ed2`, el archivo cliente de Android identifica `playswap-86ae5` y el paquete `ucb.playswap`. Para usar otro proyecto de desarrollo autorizado, su administrador registra ese mismo paquete en Firebase Console → Configuración del proyecto → Tus apps → Android, descarga el archivo cliente y lo coloca en `androidApp/src/debug/google-services.json`. El plugin da prioridad al archivo de la variante debug. El acceso de edición de Remote Config se concede desde Usuarios y permisos. La aplicación de intercambio usa JWT de la API.

**Valor comprobado en el emulador.** El 6 de diciembre, Firebase entregó 7, 15 y 30 días con 7 seleccionado. La captura de la solicitud permite mostrar la diferencia con los valores compilados de 7, 14 y 30. La prueba de 21 días usa parámetros inyectados.

**Para publicar 21 días.** En Remote Config, guardar los valores actuales, configurar `exchange_duration_options_days` con `[3,21,30]` y `exchange_duration_default_days` con `21`, y publicar en el proyecto autorizado. Reinstalar debug si se cambió de proyecto. Abrir un formulario nuevo con Internet, capturar las opciones y la versión de la plantilla. Restaurar los valores acordados con el equipo después de exponer.

La prueba instrumentada de la demo inyecta parámetros y un fallo de red. Para consultar la plantilla vigente desde el SDK real, ejecutar `.\gradlew.bat :androidApp:connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=ucb.playswap.PublishedConfigTest" "-Pandroid.testInstrumentationRunnerArguments.publishedConfig=true" --console=plain`. El resultado exige origen remoto en ambos parámetros, opciones distintas de las compiladas y una selección válida. [Documentación de Firebase para Android](https://firebase.google.com/docs/remote-config/get-started?platform=android)


## Conversaciones entre usuarios

Con la API y MySQL iniciados según las instrucciones anteriores:

1. Iniciar sesión como Mateo, buscar una copia de Sofía y abrir su detalle. **Enviar mensaje** abre o recupera la conversación directa de esas dos cuentas.
2. Escribir y enviar texto. El envío deshabilita el doble toque; ante error conserva el borrador para reintentar. La lista muestra horas locales y estado enviado/leído.
3. Iniciar sesión como Sofía. En **Intercambios → Conversaciones** se encuentra el mensaje pendiente. La campana también abre la conversación al tocar una notificación de mensaje.
4. Responder y volver a Mateo. Mientras el chat está visible consulta la API cada 5 segundos por defecto (Remote Config admite 3–60). Al salir o poner la app en segundo plano se detiene ese sondeo.
5. **Cargar mensajes anteriores** recorre el historial. Reiniciar la app y reabrir la conversación verifica los datos persistidos en MySQL.
6. Cada tarjeta de intercambio abre el chat compartido por esa pareja. Una nueva propuesta, incluso después de un rechazo, reutiliza los mensajes previos. Desde el chat, **Intercambios** muestra las propuestas de esas dos cuentas en Pendientes, Activos e Historial.

Las pruebas nuevas están en `ChatViewModelTest.kt`, `ChatRepositoryTest.kt`, `ChatRulesTests.cs`, `ChatUiTest.kt` y en el recorrido MySQL/JWT de `MySqlExchangeTests.cs`. La integración incluye ocho solicitudes simultáneas del mismo par, 55 mensajes paginados, lectura parcial/completa, notificaciones, respuesta del receptor y un tercer usuario que recibe 404.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat :shared:testAndroidHostTest :androidApp:assembleDebug :androidApp:assembleDebugAndroidTest --no-configuration-cache --console=plain
dotnet test backend/PlaySwap.Tests/PlaySwap.Tests.csproj --filter 'Category!=MySQL9'
# MySQL 9 desechable: usar Start-PortableDemo.ps1 -IntegrationTest o Testcontainers como se describe arriba.
# Con un dispositivo disponible:
.\gradlew.bat :androidApp:connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=ucb.playswap.ChatUiTest' --no-configuration-cache
```

**Limitaciones del equipo durante esta implementación (7 de diciembre de 2026).** La generación protobuf preexistente de `LogApi.proto` no pudo lanzar `protoc-3.25.1-windows-x86_64.exe` por el error de DLL 623 de Windows; el chat usa Ktor REST y no utiliza ese archivo. No se modificaron versiones ni configuración del sistema para resolverlo. El AVD Pixel_10_Pro_XL tampoco arrancó por falta de acceso a aceleración de hardware desde el entorno de ejecución. La validación de interfaz sobre dispositivo sigue pendiente; los resultados exactos de las demás comprobaciones están en `tasks.md`.


Resultado final de esta pasada: **24 pruebas Kotlin host**, **51 pruebas backend** y **1 integración MySQL 9** aprobadas. Se generaron el APK debug y el APK de pruebas instrumentadas sobre las fuentes finales, con un init script externo que deshabilitó solo `generateDebugProto` del `LogApi.proto` sin consumidores para sortear el fallo local de DLL. La compilación normal de ese generador y la ejecución de UI en dispositivo continúan pendientes. El comando y la excepción exactos están registrados en `tasks.md`.


## Arranque para probar juegos y la pestaña Chats en Docker

Abrir Docker Desktop con contenedores Linux y esperar a que el motor esté listo. En PowerShell, desde la raíz de PlaySwap:

```powershell
.\backend\Start-DockerDemo.ps1
```

El lanzador pide cuatro claves mediante entrada oculta: usuario MySQL, root MySQL y las dos cuentas de demo. Para MySQL usar 12 o más letras/números; para las cuentas usar contraseñas distintas de 12 o más caracteres. No hay contraseñas fijas en el SQL. `--seed-demo` crea `demo.mateo@example.test` y `demo.sofia@example.test` mediante el hasher del backend: Mateo tiene God of War Ragnarok, Sofía tiene Elden Ring, y cada uno desea el juego del otro.

Se carga `DATABASE.txt` en un volumen nuevo. El catálogo idempotente `backend/seed/catalog.sql` se reaplica después del arranque: contiene seis consolas, 19 juegos, sus claves de imagen y las compatibilidades que compartió el compañero. Los UPDATE adicionales de PS5, God of War y Elden Ring ya están incluidos. No hace falta pegar la versión del chat con barras invertidas ni `&#x20;`; no son SQL válido. El adjunto original es un suplemento que asume filas 1 y 2 existentes y sus INSERT simples pueden fallar si los IDs ya existen.

Cada ejecución usa un nombre de proyecto Docker nuevo y deja impreso el comando para detenerlo. Para reabrir una base conservada, usar `-ProjectName <nombre anterior>` con las mismas claves MySQL; las cuentas existentes conservan sus contraseñas anteriores. Se puede usar `-SeedOnly` para preparar y comprobar la base sin iniciar la API. El lanzador no borra volúmenes ni datos. Docker Compose solo ejecuta los scripts de inicialización al crear el volumen; por eso el catálogo se importa también de forma explícita.

Con la consola de la API abierta, en otra consola y con un dispositivo conectado:

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb reverse tcp:5080 tcp:5080
```

Abrir la app e iniciar sesión como Mateo. En la barra inferior aparece **Chats**, entre Intercambios y Perfil. **Nuevo chat** abre la búsqueda: elegir el juego de Sofía y tocar **Enviar mensaje**, sin proponer ningún intercambio. Enviar un mensaje, cerrar sesión desde Perfil y entrar como Sofía; abrir directamente **Chats** y responder. Reabrir Mateo y comprobar la respuesta. El acceso desde un intercambio se conserva como atajo adicional.

Esta demo es **local**: Docker aloja MySQL y la consola ejecuta la API en el equipo. No requiere migrar el chat a Firebase ni supone un despliegue en Internet.

## Notificaciones push de Android

La API usa Firestore solo para registrar los tokens de dispositivo. La bandeja y su estado de lectura siguen en MySQL. No se aplica una migración de MySQL para push.

- Habilita Cloud Firestore y Cloud Messaging en el mismo proyecto Firebase indicado por el APK. Configura la base Firestore predeterminada y reserva la colección `playswapPushEnvironments` para acceso exclusivo del backend. La APK registra tokens mediante la API autenticada.
- Configura Application Default Credentials para el proceso de la API. La identidad del servidor necesita acceso a Firestore y permiso para enviar mensajes FCM. Mantén las credenciales fuera del repo y del APK.
- Define `Push__ProjectId` con el ID del Firebase del APK y `Push__Environment` con un identificador único de esta base de desarrollo, por ejemplo `marvin-demo`. Dos bases de datos diferentes no deben compartir ese identificador. Sin ambas variables, la bandeja interna sigue disponible.
- Inicia sesión en los dos dispositivos y permite notificaciones en Android. Envía una propuesta, una aceptación y un mensaje de chat con la app destinataria en segundo plano. Verifica el aviso del sistema y luego el punto de pendientes en la campana. El canal PlaySwap usa el sonido por defecto y respeta la configuración del dispositivo.
- Puedes salir con Inicio o retirar la app de recientes para la prueba. Si usaste Forzar detención, vuelve a abrir PlaySwap antes de repetir la prueba de entrega.

### Verificar la entrega push en segundo plano

El APK de esta rama usa el proyecto Firebase `playswap-86ae5`. En ese proyecto, abrir **Firestore Database → Crear base de datos** si aún falta la base `(default)`. Habilitar Firebase Cloud Messaging API y conceder a la identidad del proceso de la API acceso a documentos de Firestore y permiso de envío FCM. Antes de iniciar el lanzador de demo, configurar en esa misma consola:

```powershell
$env:Push__ProjectId = 'playswap-86ae5'
$env:Push__Environment = 'demo-' + [guid]::NewGuid().ToString('N')
# Si se usa una cuenta de servicio autorizada, introducir la ruta de su archivo externo.
$env:GOOGLE_APPLICATION_CREDENTIALS = Read-Host 'Ruta del JSON de la cuenta de servicio'
```

Conservar el mismo identificador de entorno al reabrir esa base. Con dos sesiones Android y permiso de notificaciones, abrir PlaySwap en Mateo y enviarla al fondo con **Inicio**. Desde Sofía, enviar un mensaje. Antes de abrir la campana, desplegar la barra del sistema en Mateo, comprobar el aviso de PlaySwap y la configuración de sonido del canal. Volver al inicio de la app, abrir la campana y marcar las entradas como leídas hasta que desaparezca el punto. Las pruebas instrumentadas reinician procesos, por lo que esta prueba de entrega se hace aparte.

### Repetir rechazo y devolución con dos dispositivos

Con una base de demo nueva y dos dispositivos de prueba con navegación por gestos, sustituir los seriales por los de `adb devices -l`. El script instala ambos APK, conecta cada dispositivo a la API local y pide las claves de Mateo y Sofía. Cada fase vuelve a abrir la app con la sesión del dispositivo.

```powershell
.\gradlew.bat :androidApp:assembleDebug :androidApp:assembleDebugAndroidTest --console=plain
.\androidApp\Test-BilateralDemo.ps1 -MateoDevice emulator-5554 -SofiaDevice emulator-5556
```

La primera propuesta se rechaza y aparece en ambos historiales. En la segunda, Mateo mantiene abierto otro formulario mientras Sofía acepta. Ese envío muestra el error de disponibilidad. Sofía envía un mensaje y ambas sesiones comprueban títulos y vista previa. Mateo confirma primero, reabre la app y repite la solicitud autenticada de confirmación. Sofía confirma después. Las dos sesiones verifican Historial y vuelven a encontrar la copia de la otra persona en Buscar.

En Inicio, Buscar, Mis juegos, Intercambios y Chats, deslizar hacia la izquierda avanza a la siguiente pestaña y hacia la derecha vuelve a la anterior. El borde del sistema sigue disponible para Atrás. Los filtros horizontales y el campo de búsqueda mantienen sus gestos. Perfil se abre desde la barra. El recorrido bilateral también verifica la posición de scroll, la búsqueda al volver, una sola fila tras la segunda propuesta y el acceso desde ese chat a los intercambios relacionados.

Para probar el push real cuando el backend tenga credenciales y Firestore esté habilitado, conectar el Samsung por ADB y configurar el puente con `adb -s <serial-samsung> reverse tcp:5080 tcp:5080`. Iniciar sesión en el Samsung como Mateo, pasar la app al fondo con Inicio y enviar un mensaje desde Sofía en el emulador. Registrar primero si aparece en la barra antes de abrir la bandeja. Registrar aparte si se oye con el canal PlaySwap habilitado, volumen de notificaciones audible y el modo No molestar del Samsung anotado.
