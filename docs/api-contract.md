# Contrato REST del primer hito

JSON en camelCase. Los identificadores son enteros positivos sin signo. Fechas ISO 8601 en UTC. Todas las rutas salvo login requieren `Authorization: Bearer <JWT>`. El usuario actual proviene del token. Las listas aceptan `page` desde 1 y `pageSize` de 1 a 50 (20 por defecto), y devuelven `{items,page,pageSize,totalCount}` con orden estable por ID.

| Método y ruta | Entrada | Respuesta |
|---|---|---|
| POST /auth/login | email, password | 200 {token,userId} |
| GET /copies | scope=mine, others (por defecto) o matches (copias disponibles de juegos en la wishlist del JWT), q y console opcionales | 200 página de copias disponibles con id, ownerId, ownerName, gameId, title, console, matchType? (`Total` \| `Partial` cuando scope=matches) |
| GET /copies/{id}/comparison | copia disponible de otro usuario | 200 {target, theirCopies, ownWishlist, theirWishlist, compatibility}. `theirCopies` contiene todas las copias disponibles del dueño; las listas contienen títulos del catálogo y el porcentaje usa la fórmula de decisions §3. |
| GET /profile | JWT de la cuenta activa | 200 {name, rating, reviewCount, available, wished, completed, consoles[]} con nombres de consolas, principal primero |
| GET /auth/me | sesión vigente | 200 {name} con el nombre del propio usuario |
| GET /copies/{id} | ID de la copia | 200 copia disponible |
| POST /exchanges | receiverUserId, offeredCopyIds[], requestedCopyIds[], startDate?, dueDate?, message? | 201 {id} tras persistir propuesta, copias, conversación y notificación |
| GET /exchanges | tab=pending, active o history; counterpartId? (filtra por la otra cuenta dentro de los intercambios del JWT) | 200 página con id, status, proposerUserId, receiverUserId, counterpart, offeredTitles, requestedTitles, startDate, dueDate, canAccept, returnConfirmedByMe (solo en Accepted) |
| POST /exchanges/{id}/reject | sin cuerpo, receptor del JWT | 204 para Pending, 403 proponente, 404 tercero, 409 otro estado. Conserva las copias. |
| POST /exchanges/{id}/confirm-return | sin cuerpo, participante del JWT | 204 incluso en reintento propio o ya Completed. Primera cuenta marca sus copias Exchanged; segunda libera todas y completa. 404 tercero, 409 otro estado. |
| POST /exchanges/{id}/accept | sin cuerpo | 204 tras reservar todas las copias y notificar al proponente |
| GET /notifications | page y pageSize opcionales | 200 página de notificaciones del usuario actual, con id, type, referenceId, isRead y createdAt, de más reciente a más antigua |
| POST /notifications/{id}/read | sin cuerpo | 204 al marcar como leída una notificación propia, incluso si ya estaba leída. Si no existe o pertenece a otro usuario, devuelve 404 |
| GET /consoles | sin parámetros | 200 lista de consolas del catálogo con id, name, manufacturer, picture |
| GET /games | q?, consoleId?, page?, pageSize? | 200 página de juegos del catálogo con id, name, picture, publisher, consoles[{id, name}] |
| GET /library/copies | page?, pageSize? | 200 página de copias propias activas (no Inactive) con id, gameId, consoleId, title, console, condition, listingStatus, editionName, picture |
| POST /library/copies | gameId, consoleId, condition?, editionName?, description? | 201 copia creada; valida compatibilidad Game+Console y condición |
| DELETE /library/copies/{id} | sin cuerpo | 204 al eliminar o archivar una copia propia; 409 si está en intercambio Accepted; 404 si no existe o es ajena |
| GET /wishlist | page?, pageSize? | 200 página de juegos en la lista de deseos propia con id, gameId, title, picture, consoles[], createdAt |
| POST /wishlist | gameId | 201 entrada creada en wishlist; 409 si ya existe; 404 si el juego no existe |
| DELETE /wishlist/{gameId} | sin cuerpo | 204 al quitar el juego de la wishlist propia; 404 si no existe |

La propuesta debe incluir al menos una copia disponible de cada participante y ninguna repetida. El receptor debe ser distinto del proponente. Si hay dos fechas, la duración está entre cero y 90 días inclusive. Solo el receptor puede aceptar una propuesta pendiente. Un conflicto de reserva revierte toda la transacción. Los terceros reciben 404.

Errores Problem Details con status y title. 400 para validación, 401 para autenticación, 403 para rol de participante incorrecto, 404 para recursos inexistentes o ajenos, 409 para disponibilidad o estado y 429 para exceso de intentos.


## Conversaciones

Todas requieren JWT. El remitente se obtiene de `sub`. Solo los dos participantes pueden consultar o modificar una conversación; terceros reciben 404.

| Método y ruta | Entrada | Respuesta |
|---|---|---|
| GET /conversations | page?, pageSize?, exchangeId? | 200 página de parejas únicas por ID canónico descendente; exchangeId resuelve la pareja del intercambio autorizado |
| GET /conversations/{id} | ID | 200 ConversationDto |
| POST /conversations/direct | {userId} | 200 ConversationDto; encuentra o crea la conversación única del par, bloqueando ambas filas User en orden ascendente dentro de una transacción; no duplica ante solicitudes concurrentes |
| GET /conversations/{id}/messages | beforeMessageId? positivo, limit? (20 predeterminado, 1–50) | 200 {items: MessageDto[], hasMore}; IDs descendentes, cursor exclusivo |
| POST /conversations/{id}/messages | {content} | 201 MessageDto; texto recortado, 1–4000 caracteres UTF-16; mensaje y notificación NewMessage del destinatario se guardan atómicamente |
| POST /conversations/{id}/read | {throughMessageId} | 204; marca mensajes entrantes hasta el último ID efectivamente cargado. No marca mensajes propios ni llegadas posteriores. También marca las notificaciones NewMessage de esta conversación si no quedan mensajes entrantes sin leer |

ConversationDto: `{id, counterpartId, counterpartName, exchangeId?, unreadCount, myTitles[], otherTitles[], lastMessage?, lastMessageIsMine}`. Los títulos se orientan al JWT y quedan vacíos cuando la pareja todavía no tiene intercambios. La vista previa corresponde al mensaje de mayor ID. MessageDto: `{id, conversationId, senderUserId, content, sentAt, isRead, isMine}`. `sentAt` UTC ISO 8601. No hay presencia, adjuntos ni agenda. Una conversación por pareja. El ID canónico es la primera fila física del par. Los mensajes devuelven el ID canónico. Los IDs históricos se aceptan como alias y la paginación, el último mensaje, los no leídos y la lectura abarcan todos los mensajes del par. ExchangeId representa el intercambio solicitado por filtro o el más reciente. El chat abre los intercambios de su contraparte en cualquier estado. Autoconversación/ID cero/texto vacío o demasiado largo/paginación inválida → 400; usuario destinatario inexistente o inactivo → 404. Sondeos REST con intervalo Remote Config validado (3–60 segundos; defecto 5), solo mientras la pantalla está visible. Android recorre páginas nuevas hasta alcanzar un ID conocido para no perder ráfagas de más de 50 mensajes.

## Registro push y avisos sin leer

Las tres rutas requieren la sesión de PlaySwap. La cuenta se obtiene del JWT.

| Ruta | Entrada | Resultado |
|---|---|---|
| `PUT /devices/push` | `{"token":"<token FCM>"}` | 204. Asocia la instalación con la cuenta actual. |
| `POST /devices/push/unregister` | `{"token":"<token FCM>"}` | 204. Quita la asociación si pertenece a la cuenta actual. |
| `GET /notifications/unread-count` | Sin cuerpo | 200 con `{"count":0}` o el número de avisos sin leer de la cuenta. |

Las rutas de dispositivo devuelven 503 si el backend funciona sin configuración push. El envío por FCM se intenta después de guardar y confirmar el evento en MySQL. Un fallo de envío conserva el evento en la bandeja.
