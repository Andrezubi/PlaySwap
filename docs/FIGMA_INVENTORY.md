# FIGMA INVENTORY — PlaySwap

Inventario completo de pantallas, componentes y recursos extraídos de `Figma_Complete_Export`.

## Referencia para la defensa del 7 de diciembre

La exportación oficial permanece en el historial de este mismo repositorio, en el commit `24c5f38adaf1bb0af0f8adb65e7621518c10b148`. El manifiesto identifica el archivo Figma `gJWnFxERiSgD7f7PlCiXMW`. Se recuperaron las 17 pantallas PNG @2x y los 17 SHA-256 coincidieron con el manifiesto. Se puede abrir la referencia desde GitHub o reproducir la extracción local. [Pantallas originales](https://github.com/Andrezubi/PlaySwap/tree/24c5f38adaf1bb0af0f8adb65e7621518c10b148/Figma_Complete_Export/01_Screens/PNG) · [Manifiesto](https://github.com/Andrezubi/PlaySwap/blob/24c5f38adaf1bb0af0f8adb65e7621518c10b148/Figma_Complete_Export/MANIFEST.json)

```powershell
git archive --format=zip --output=build/figma-frames.zip 24c5f38 Figma_Complete_Export/01_Screens/PNG
Expand-Archive build/figma-frames.zip build/figma-review -Force
```

| Frame del equipo | Pantalla Android | Correspondencia observada en el recorrido |
|---|---|---|
| 16 · Login | `AuthScreens.kt / LoginScreen` | Marca, correo, contraseña y botón degradado. La recuperación se omite según decisiones §1. |
| 05 · Home y 12 · Search | `HomeScreens.kt` | Saludo, campana y barra inferior en Inicio. Buscar muestra campo, filtros, carátula y propietario. El hito usa el catálogo de copias disponibles. La sección completa de coincidencias cercanas y los filtros por GPS siguen en el backlog. |
| 06 · Match detail | `GameScreens.kt / MatchDetailScreen` | Propietaria, porcentaje, dos bibliotecas, deseos y acción principal. El estado de presencia se omite según §1. |
| 07 · Request form | `ExchangeScreens.kt / RequestFormScreen` | Duración en chips, selección de copias y envío. El modo es intercambio temporal y los valores llegan de Remote Config. |
| 08 · Request sent | `ExchangeScreens.kt / RequestSentScreen` | Check, confirmación y regreso a Inicio. |
| 10 · Exchanges list | `ExchangeScreens.kt / ExchangesListScreen` | Tres pestañas, contraparte, copias y estado. El tiempo restante depende del vencimiento real. |
| 13 · Profile y 15 · Settings | `ProfileScreens.kt` | Nombre y estadísticas de la cuenta, consolas, preferencias y cierre de sesión. Las filas de idioma y tema y el contador de deseados siguen §1. |
| Campana del frame 05 | `NotificationsScreen.kt` | La bandeja del producto amplía la campana. El export de 17 frames termina sin una pantalla específica de bandeja. |

La comparación cubre jerarquía, acciones y recursos del recorrido. Las capturas muestran datos y dimensiones reales del emulador. La vista de búsqueda existente dispone los chips en una fila desplazable y la lista de intercambios usa la tarjeta de Compose del equipo. La tabla documenta la correspondencia funcional y visual a ese nivel. [Comparación de pantallas](evidence/figma-android.jpg) · [Bandejas de ambas cuentas](evidence/bandejas.jpg)

## 1. Páginas y Pantallas (`01_Screens/PNG/`)

| # | Frame / Pantalla | Archivo PNG | Propósito / Descripción |
|---|---|---|---|
| 1 | Splash & Logo | `01_splash-logo.png` | Pantalla inicial con logotipo de PlaySwap y carga. |
| 2 | Welcome / Onboarding | `02_welcome.png` | Pantalla de bienvenida e introducción a la app de intercambios. |
| 3 | Console Selection | `03_console-selection.png` | Selección de consolas favoritas o compatibles (PS4, PS5, Xbox, Switch, etc.). |
| 4 | Profile Creation | `04_profile-creation.png` | Creación y configuración inicial del perfil de usuario. |
| 5 | Home Feed | `05_home-feed.png` | Pantalla principal con catálogo de juegos disponibles para intercambio o préstamo. |
| 6 | Match Detail | `06_match-detail.png` | Detalle de un juego / publicación con información y opciones de intercambio. |
| 7 | Request Form | `07_request-form.png` | Formulario para enviar solicitud de intercambio o préstamo de videojuego. |
| 8 | Request Sent | `08_request-sent.png` | Confirmación de solicitud enviada exitosamente. |
| 9 | Chat Screen | `09_chat-screen.png` | Mensajería directa entre usuarios para coordinar el intercambio. |
| 10 | Exchanges List | `10_exchanges-list.png` | Listado de intercambios activos, pendientes y completados. |
| 11 | My Games | `11_my-games.png` | Gestión de los juegos propios publicados por el usuario. |
| 12 | Search Screen | `12_search-screen.png` | Búsqueda avanzada y filtros de juegos. |
| 13 | Profile Screen | `13_profile-screen.png` | Perfil de usuario, estadísticas, valoraciones y juegos. |
| 14 | Rating Screen | `14_rating-screen.png` | Calificación y reseñas de usuarios tras un intercambio. |
| 15 | Settings | `15_settings.png` | Configuración de la aplicación y cuenta. |
| 16 | Login | `16_login.png` | Pantalla de autenticación / inicio de sesión. |
| 17 | Loan Return | `17_loan-return.png` | Gestión de devoluciones de préstamos de juegos. |

## 2. Assets y Recursos (`02_Assets/`)
- **SVG Exports (`02_Assets/MCP_Exports/`)**: Iconos de interfaz, botones, insignias, vectores de consolas.
- **Original Image Fills (`02_Assets/Original_Image_Fills/`)**: Fotografías de carátulas de videojuegos, avatares de usuarios, fondos e ilustraciones.

## 3. Especificaciones Técnicas (`03_Technical/`)
- Índices de imágenes, metadatos de componentes y endpoints de API documentados en el export.
