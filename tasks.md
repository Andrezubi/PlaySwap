# Tasks.md
# Refactorización integral de arquitectura, implementación MVVM-MVI y Design System

## 1. Objetivo general

Realizar una refactorización arquitectónica completa de toda la aplicación Kotlin Multiplatform, siguiendo estrictamente las instrucciones, convenciones, tecnologías y estructuras definidas en `AGENTS.md`.

El objetivo es que toda la aplicación tenga una arquitectura uniforme, organizada, mantenible y correctamente implementada, utilizando:

- Clean Architecture.
- MVVM-MVI como patrón principal de presentación.
- Separación real entre Data, Domain y Presentation.
- ViewModels responsables del estado y de la interacción con los casos de uso.
- Events, States y Effects correctamente conectados.
- UseCases para encapsular las operaciones de negocio existentes.
- Repositories mediante interfaces en Domain e implementaciones en Data.
- Inyección de dependencias con Koin.
- Navegación integrada con la arquitectura.
- Design System compartido y reutilizable en todas las pantallas.
- Compose Multiplatform para la interfaz.

**IMPORTANTE:** No se busca desarrollar funcionalidades nuevas ni cambiar el funcionamiento actual de la aplicación. Se busca reorganizar y mejorar la arquitectura interna conservando íntegramente el comportamiento existente.

---

## 2. Documento de referencia obligatorio

Antes de comenzar, leer completamente el archivo:

`AGENTS.md`

Este archivo es la referencia principal para realizar todo el trabajo.

Todas las decisiones de arquitectura, organización de paquetes, implementación de ViewModels, Events, States, Effects, UseCases, repositorios, inyección de dependencias, navegación y Design System deben respetar sus indicaciones.

No ignorar, omitir ni reemplazar sus instrucciones por decisiones arquitectónicas propias.

Si alguna instrucción de este Tasks.md entra en conflicto con `AGENTS.md`, detenerse y explicar el conflicto antes de realizar una modificación destructiva.

---

## 3. Restricciones obligatorias

La refactorización debe cumplir las siguientes condiciones durante todo el proceso.

### 3.1. No modificar la lógica funcional

- No cambiar las reglas de negocio existentes.
- No modificar los algoritmos actuales.
- No cambiar cálculos ni validaciones funcionales.
- No alterar las condiciones de ejecución.
- No modificar los resultados que devuelve cada operación.
- No cambiar el comportamiento de las funcionalidades.
- No eliminar funcionalidades existentes.
- No introducir comportamientos nuevos.
- No simplificar ni reemplazar implementaciones funcionales por otras diferentes.

La lógica existente debe trasladarse a la capa arquitectónica correspondiente, no reinventarse.

### 3.2. No modificar el diseño visual

- No rediseñar ninguna pantalla.
- No cambiar colores.
- No cambiar tipografías.
- No cambiar tamaños.
- No cambiar espaciados.
- No modificar dimensiones de componentes.
- No cambiar iconos.
- No sustituir imágenes.
- No modificar animaciones.
- No cambiar distribuciones, alineaciones ni jerarquías visuales.
- No modificar textos visibles.
- No alterar navegación ni interacciones existentes.

La integración del Design System debe conservar exactamente la apariencia actual.

### 3.3. No modificar el backend

- No modificar endpoints.
- No cambiar contratos de API.
- No modificar servicios del backend.
- No modificar modelos o estructuras del servidor.
- No cambiar autenticación ni autorización.
- No alterar la comunicación existente con el backend.
- No cambiar la base de datos ni sus operaciones.

### 3.4. No modificar los tests

- No modificar archivos de pruebas.
- No eliminar pruebas.
- No cambiar expectativas.
- No modificar datos de prueba para hacer pasar pruebas.
- No desactivar pruebas.
- No cambiar la configuración de testing para ocultar errores.

Los tests existentes deben conservarse y utilizarse para comprobar que la refactorización no haya alterado el comportamiento.

### 3.5. No modificar dependencias sin justificación

- No actualizar versiones de Kotlin.
- No actualizar versiones de Compose.
- No actualizar versiones de Ktor.
- No actualizar versiones de Koin.
- No modificar versiones de plugins.
- No cambiar configuraciones de Gradle innecesariamente.
- No incorporar librerías alternativas que reemplacen tecnologías existentes.

Si una dependencia es estrictamente necesaria para implementar la arquitectura definida en `AGENTS.md`, documentar el motivo y solicitar autorización antes de modificarla.

---

# 4. FASE 1: Auditoría completa del proyecto

Antes de modificar código, realizar un análisis integral de la aplicación.

No limitarse a revisar algunos módulos o funcionalidades.

### 4.1. Revisar la estructura completa

Identificar:

- Todos los módulos del proyecto.
- Todos los paquetes.
- Todas las funcionalidades.
- Todas las pantallas.
- Todos los Composables.
- Todos los ViewModels existentes.
- Todos los servicios.
- Todos los repositorios.
- Todos los modelos.
- Todos los DTO.
- Todos los DataSources.
- Todos los UseCases.
- Todos los sistemas de navegación.
- Toda la configuración de Koin.
- Todas las configuraciones de Gradle.
- Todos los elementos del Design System, si existe.

### 4.2. Identificar problemas arquitectónicos

Buscar específicamente:

- Pantallas que llaman directamente a servicios.
- Composables que contienen lógica de negocio.
- Composables que realizan solicitudes HTTP.
- ViewModels que contienen demasiadas responsabilidades.
- ViewModels que acceden directamente a implementaciones de Data.
- Repositorios ubicados en capas incorrectas.
- Modelos de API utilizados directamente en la interfaz.
- DTO utilizados como modelos de dominio.
- Lógica de negocio duplicada.
- Operaciones que deberían estar encapsuladas en UseCases.
- Eventos que no están conectados a los ViewModels.
- Estados que no representan correctamente la interfaz.
- Effects que no se utilizan o no están conectados.
- Dependencias circulares.
- Dependencias entre capas que incumplen Clean Architecture.
- Pantallas que implementan patrones diferentes sin justificación.
- Componentes visuales duplicados.
- Componentes que deberían pertenecer al Design System.

### 4.3. Crear un inventario

Documentar todas las funcionalidades y sus archivos relacionados.

Para cada funcionalidad indicar:

- Nombre.
- Pantallas involucradas.
- ViewModels existentes.
- Servicios utilizados.
- Repositorios existentes.
- Modelos y DTO.
- Operaciones disponibles.
- Estado arquitectónico actual.
- Archivos que necesitan reorganización.
- Archivos nuevos que serán necesarios.

### 4.4. Plan de refactorización

Antes de ejecutar cambios masivos, elaborar un plan por funcionalidades.

El plan debe indicar:

1. Qué archivos se conservarán.
2. Qué archivos se moverán.
3. Qué archivos se reorganizarán.
4. Qué archivos necesitarán modificaciones.
5. Qué archivos nuevos se crearán.
6. Cómo se conservará la lógica existente.
7. Cómo se conectarán las dependencias.
8. Cómo se verificará que el comportamiento no haya cambiado.

No realizar una reorganización masiva sin comprender primero las dependencias existentes.

---

# 5. FASE 2: Implementar Clean Architecture en toda la aplicación

Aplicar Clean Architecture de forma uniforme en todas las funcionalidades.

La arquitectura debe respetar la siguiente dirección de dependencias:

- Presentation depende de Domain.
- Data implementa los contratos definidos en Domain.
- Domain no depende de Presentation ni de Data.

## 5.1. Estructura por funcionalidad

Organizar cada funcionalidad utilizando una estructura equivalente a la siguiente:

    catalog/
    ├── data/
    │   ├── datasource/
    │   ├── dto/
    │   ├── mapper/
    │   ├── repository/
    │   └── service/
    │
    ├── domain/
    │   ├── model/
    │   ├── repository/
    │   └── usecase/
    │
    └── presentation/
        ├── screen/
        └── viewmodel/
            ├── CatalogViewModel.kt
            ├── CatalogState.kt
            ├── CatalogEvent.kt
            └── CatalogEffect.kt

Esta estructura es una referencia. Adaptarla a los nombres y convenciones reales de cada funcionalidad.

No crear carpetas vacías ni archivos que no tengan una responsabilidad real.

## 5.2. Capa Data

Reorganizar todas las implementaciones relacionadas con acceso a datos.

### DataSource

Responsabilidades:

- Acceder a las fuentes de datos existentes.
- Ejecutar las operaciones de comunicación actuales.
- Encapsular el acceso a servicios externos.
- Mantener la implementación de las operaciones existentes.

### DTO

Responsabilidades:

- Representar los datos recibidos o enviados a las fuentes externas.
- Mantener los contratos existentes.
- Evitar que los modelos de transporte se filtren innecesariamente hacia Domain y Presentation.

### Mapper

Responsabilidades:

- Convertir DTO en modelos de dominio.
- Convertir modelos de dominio en DTO cuando sea necesario.
- Centralizar conversiones existentes sin modificar sus resultados.

### Repository

Responsabilidades:

- Implementar las interfaces declaradas en Domain.
- Coordinar las fuentes de datos.
- Mantener el comportamiento de las operaciones existentes.
- Transformar los resultados a modelos de dominio.

### Service

Responsabilidades:

- Mantener las operaciones de comunicación existentes.
- Encapsular las llamadas a servicios externos.
- Evitar que las pantallas accedan directamente a estos servicios.

No cambiar endpoints, parámetros, respuestas ni contratos.

## 5.3. Capa Domain

Implementar la capa de dominio de cada funcionalidad.

### Model

- Crear o reorganizar modelos independientes de la infraestructura.
- Representar los conceptos utilizados por las funcionalidades.
- Evitar dependencias de DTO, Compose o frameworks de presentación.

### Repository

- Declarar interfaces para las operaciones que necesita la aplicación.
- Mantener contratos claros.
- No implementar aquí el acceso a servicios externos.

### UseCase

Crear casos de uso para las operaciones existentes.

Cada UseCase debe representar una operación concreta y tener una responsabilidad clara.

Ejemplos orientativos:

- GetCatalogUseCase.
- GetCatalogDetailUseCase.
- CreateCatalogItemUseCase.
- UpdateCatalogItemUseCase.
- DeleteCatalogItemUseCase.

Los nombres y operaciones reales deben derivarse del código existente.

**Regla fundamental:** trasladar la lógica existente a los UseCases cuando corresponda. No cambiar su funcionamiento, resultados, validaciones ni condiciones.

## 5.4. Capa Presentation

Reorganizar todas las pantallas y sus elementos de presentación.

Responsabilidades:

- Mostrar información.
- Recibir interacciones del usuario.
- Enviar Events al ViewModel.
- Observar States.
- Ejecutar Effects.
- Mantener la presentación visual actual.

Las pantallas no deben implementar acceso directo a datos ni lógica de negocio.

---

# 6. FASE 3: Implementar MVVM-MVI en todas las funcionalidades

Esta es una de las partes más importantes de la tarea.

No basta con crear archivos llamados `ViewModel`, `State`, `Event` y `Effect`.

Todos deben estar implementados y conectados realmente.

## 6.1. ViewModel

Cada funcionalidad debe tener un ViewModel responsable de:

- Recibir Events.
- Ejecutar los UseCases correspondientes.
- Gestionar estados.
- Emitir Effects.
- Coordinar las operaciones de la pantalla.
- Manejar operaciones asíncronas mediante las herramientas existentes.
- Exponer el estado a la interfaz.

El ViewModel no debe:

- Implementar directamente la comunicación HTTP.
- Acceder a DataSource.
- Acceder directamente a servicios de infraestructura.
- Contener lógica visual.
- Contener código de interfaz.
- Reimplementar operaciones que corresponden a los UseCases.

## 6.2. State

Cada pantalla o conjunto de pantallas que comparta un mismo flujo debe tener un estado explícito.

Representar los datos necesarios para dibujar la interfaz.

Cuando corresponda, contemplar:

- Datos cargados.
- Indicador de carga.
- Errores.
- Estados vacíos.
- Selecciones.
- Formularios.
- Datos de entrada.
- Resultados de operaciones.

No modificar los estados visibles ni el comportamiento de la interfaz.

## 6.3. Event

Todas las interacciones relevantes deben estar representadas mediante Events.

Ejemplos:

- Load.
- Refresh.
- Search.
- SelectItem.
- Create.
- Update.
- Delete.
- Retry.
- FormFieldChanged.

Los Events deben representar acciones reales de la interfaz.

No crear eventos decorativos o sin implementación.

## 6.4. Effect

Utilizar Effects para eventos de una sola ejecución que no deban mantenerse dentro del State.

Según las necesidades reales de cada pantalla, pueden representar:

- Navegación.
- Mensajes.
- Notificaciones.
- Confirmaciones.
- Errores que requieren una acción puntual.
- Otras acciones transitorias.

Los Effects deben ser emitidos por el ViewModel y consumidos por la pantalla correspondiente.

No duplicar información innecesariamente entre State y Effect.

## 6.5. Flujo obligatorio

La comunicación debe seguir este flujo:

    Usuario
       |
       v
    Screen / Composable
       |
       v
    Event
       |
       v
    ViewModel
       |
       v
    UseCase
       |
       v
    Domain Repository
       |
       v
    Data Repository
       |
       v
    DataSource
       |
       v
    Service / Fuente de datos

    Resultado
       |
       v
    ViewModel
       |
       +------> State ------> Screen
       |
       +------> Effect -----> Screen

Este flujo debe aplicarse a todas las funcionalidades que realicen operaciones de datos o interacciones que requieran coordinación de presentación.

## 6.6. Conexión real de los componentes

Verificar obligatoriamente que:

- Las pantallas envíen Events.
- Los ViewModels reciban y procesen Events.
- Los ViewModels ejecuten UseCases.
- Los UseCases utilicen interfaces de repositorio.
- Los repositorios de Data implementen esas interfaces.
- Los ViewModels actualicen States.
- Las pantallas observen States.
- Los Effects sean consumidos correctamente.
- Koin proporcione las dependencias necesarias.

No dejar componentes desconectados ni implementaciones incompletas.

---

# 7. FASE 4: Refactorización de todas las pantallas

Revisar individualmente todas las pantallas de la aplicación.

No limitarse a las pantallas principales.

### 7.1. Revisar todos los Composables

Buscar:

- Llamadas directas a servicios.
- Solicitudes HTTP.
- Acceso directo a repositorios de Data.
- Operaciones de base de datos.
- Lógica de negocio.
- Cálculos que corresponden a Domain.
- Validaciones funcionales.
- Estados administrados incorrectamente.
- Operaciones asíncronas que deberían coordinarse desde ViewModel.

### 7.2. Reorganizar las responsabilidades

Cada pantalla debe:

1. Obtener su ViewModel mediante el mecanismo existente de inyección de dependencias.
2. Observar el State.
3. Enviar Events.
4. Consumir Effects.
5. Mostrar los datos recibidos.
6. Mantener los componentes visuales y sus interacciones originales.

### 7.3. Mantener la UI original

La refactorización debe ser interna.

Conservar:

- La estructura visual.
- Los componentes.
- Las animaciones.
- Los colores.
- Las dimensiones.
- Las tipografías.
- Los textos.
- Los iconos.
- Los recursos.
- La navegación visible.
- Los comportamientos de interacción.

No reconstruir las pantallas desde cero si pueden reorganizarse las implementaciones existentes.

### 7.4. Eliminar accesos incorrectos

Al finalizar, no deben existir pantallas que accedan directamente a servicios o fuentes de datos cuando esa responsabilidad corresponda a las capas Data y Domain.

No eliminar código funcional sin comprobar previamente que su responsabilidad haya sido trasladada y que todos sus consumidores estén conectados.

---

# 8. FASE 5: Implementar o reorganizar el Design System

Revisar primero si el proyecto ya dispone de un Design System.

## 8.1. Si no existe

Crear el Design System siguiendo las instrucciones de `AGENTS.md` y las tecnologías existentes.

Organizar sus elementos en:

    theme/
    ├── Color.kt
    ├── Type.kt
    └── Theme.kt

    components/
    ├── buttons/
    │   └── PrimaryButton.kt
    ├── inputs/
    ├── cards/
    ├── surfaces/
    ├── lists/
    └── labels/

    icons/
        └── UserIcon.kt

Adaptar los nombres y la estructura a las necesidades reales del proyecto.

## 8.2. Si ya existe

No crear otro Design System paralelo.

Auditar el existente y:

- Reorganizar sus paquetes.
- Unificar componentes duplicados.
- Centralizar los tokens.
- Corregir inconsistencias arquitectónicas.
- Mejorar la reutilización.
- Mantener los componentes que ya funcionan.
- Evitar eliminar componentes utilizados por la aplicación.

## 8.3. Tokens de diseño

Centralizar los valores visuales existentes.

### Colors

- Primary.
- Secondary.
- Background.
- Error.

Incluir otros colores existentes cuando sean necesarios para conservar la interfaz.

### Typography

- Heading.
- Body.
- Label.

Conservar familias tipográficas, tamaños, pesos y estilos originales.

### Spacing

- Small: 4dp.
- Medium: 8dp.
- Large: 16dp.

Si la aplicación utiliza otros espaciados, conservarlos y centralizarlos también.

## 8.4. Componentes reutilizables

Centralizar los componentes que realmente se repiten:

- Botones.
- Campos de texto.
- Cards.
- Surfaces.
- Listas.
- Labels.
- Iconos.
- Otros componentes existentes.

No cambiar su apariencia ni comportamiento.

## 8.5. Tema compartido

Implementar o reorganizar el tema para permitir acceder a los tokens mediante una API consistente.

Ejemplo orientativo:

    MyProjectTheme.colors.primary

La API definitiva debe adaptarse al Design System real.

## 8.6. Publicación e integración del Design System

Si el Design System es un módulo o proyecto independiente, revisar su configuración de publicación.

Configuración de referencia:

    plugins {
        id("maven-publish")
    }

    group = "edu.ucb.ds"
    version = "1.0.0-SNAPSHOT"

Publicar mediante:

    ./gradlew publishToMavenLocal

En el proyecto consumidor, comprobar que los repositorios incluyan:

    dependencyResolutionManagement {
        repositories {
            google()
            mavenCentral()
            mavenLocal()
        }
    }

Integrar la dependencia:

    commonMain.dependencies {
        implementation("edu.ucb.ds:shared:1.0.0-SNAPSHOT")
    }

### Verificaciones obligatorias

- Comprobar que el artefacto publicado realmente se llame `shared`.
- Verificar el `group` y la versión.
- Revisar `libs.versions.toml` del Design System.
- Revisar `libs.versions.toml` del proyecto consumidor.
- Verificar compatibilidad entre Kotlin, Compose y las demás dependencias.
- Evitar actualizar versiones sin autorización.
- Comprobar que Maven Local resuelva correctamente la dependencia.
- Verificar que el proyecto compile después de la integración.

No asumir que los nombres del ejemplo coinciden necesariamente con los módulos reales. Primero inspeccionar la configuración existente.

## 8.7. Integrar el Design System en todas las pantallas

Una vez preparado el Design System:

- Revisar todas las pantallas.
- Identificar componentes visuales repetidos.
- Sustituir implementaciones duplicadas por los componentes compartidos cuando corresponda.
- Centralizar colores, tipografías y espaciados.
- Mantener las mismas propiedades visuales.
- Evitar que cada pantalla defina sus propios tokens equivalentes.
- No introducir cambios visuales durante la migración.

El objetivo es que todas las pantallas utilicen un sistema visual coherente sin que el usuario perciba diferencias en la interfaz.

---

# 9. FASE 6: Integración con Koin

Reorganizar la inyección de dependencias para reflejar correctamente las capas arquitectónicas.

Mantener el mecanismo de Koin existente.

Separar los módulos cuando corresponda:

### DataModule

Registrar:

- DataSources.
- Services.
- Implementaciones de repositorios.
- Dependencias de acceso a datos.

### DomainModule

Registrar:

- UseCases.
- Otras dependencias de Domain que necesiten inyección.

### PresentationModule

Registrar:

- ViewModels.
- Dependencias de presentación.

Verificar que:

- Todas las interfaces de Domain tengan su implementación registrada.
- Los UseCases reciban los repositorios correspondientes.
- Los ViewModels reciban sus UseCases.
- Todas las pantallas puedan obtener sus ViewModels.
- No existan dependencias sin resolver.
- No existan registros duplicados o innecesarios.

No cambiar la configuración de inicialización de Koin sin comprobar primero cómo funciona actualmente.

---

# 10. FASE 7: Integración con navegación

Revisar toda la navegación de la aplicación.

Mantener:

- Rutas existentes.
- Argumentos existentes.
- Parámetros.
- Navegación entre pantallas.
- Flujos actuales.
- Comportamiento de regreso.
- Deep links, si existen.

Reorganizar la navegación para que sea compatible con la arquitectura.

Las pantallas deben utilizar los ViewModels correspondientes y consumir los Effects de navegación cuando corresponda.

No cambiar destinos ni agregar pantallas nuevas.

---

# 11. FASE 8: Aplicar las reglas a todas las funcionalidades

Realizar la refactorización de forma completa.

No considerar finalizada la tarea porque una funcionalidad de ejemplo esté correctamente implementada.

Crear una lista de control interna con todas las funcionalidades detectadas durante la auditoría.

Para cada una verificar:

- [ ] Estructura Clean Architecture.
- [ ] Separación Data, Domain y Presentation.
- [ ] Modelos de dominio independientes.
- [ ] DTO correctamente ubicados.
- [ ] Mappers cuando correspondan.
- [ ] Interfaces de repositorio en Domain.
- [ ] Implementaciones de repositorio en Data.
- [ ] UseCases para operaciones existentes.
- [ ] ViewModel correctamente implementado.
- [ ] State conectado.
- [ ] Events conectados.
- [ ] Effects conectados cuando correspondan.
- [ ] Pantallas sin acceso directo a servicios.
- [ ] Sin lógica de negocio dentro de Composables.
- [ ] Dependencias registradas en Koin.
- [ ] Navegación conservada.
- [ ] Design System utilizado.
- [ ] UI visualmente conservada.
- [ ] Comportamiento original conservado.

Repetir esta revisión para todas las funcionalidades, sin excepciones injustificadas.

---

# 12. FASE 9: Validación técnica

Después de cada funcionalidad refactorizada, ejecutar las comprobaciones correspondientes.

## 12.1. Compilación

- Compilar los módulos afectados.
- Comprobar que no existan errores de referencias.
- Comprobar que no existan dependencias sin resolver.
- Comprobar que Koin pueda construir las dependencias.
- Comprobar que las implementaciones multiplataforma sigan siendo compatibles.

Utilizar las tareas Gradle que correspondan a la estructura real del proyecto.

No asumir nombres de módulos o tareas sin inspeccionar Gradle.

## 12.2. Tests

Ejecutar los tests existentes.

No modificar sus archivos ni sus expectativas.

Si algún test falla:

1. Identificar la causa.
2. Comprobar si la refactorización cambió el comportamiento.
3. Corregir la implementación arquitectónica.
4. Mantener intactos los tests.
5. Documentar cualquier problema previo que no esté relacionado con la refactorización.

## 12.3. Validación de comportamiento

Comparar el comportamiento anterior y posterior de las funcionalidades.

Comprobar:

- Carga de información.
- Actualización de información.
- Formularios.
- Validaciones.
- Navegación.
- Acciones de usuario.
- Estados de carga.
- Estados vacíos.
- Manejo de errores.
- Operaciones asíncronas.
- Comunicación con los servicios existentes.

No aceptar una refactorización que compile pero haya alterado el comportamiento funcional.

## 12.4. Validación visual

Comprobar que las pantallas mantengan su apariencia original.

Si existen capturas de referencia, utilizarlas para comparar antes y después.

Verificar:

- Colores.
- Tipografías.
- Tamaños.
- Espaciados.
- Componentes.
- Iconos.
- Imágenes.
- Distribución.
- Animaciones.

La integración del Design System no debe introducir cambios visuales.

---

# 13. FASE 10: Limpieza y consistencia

Después de completar todas las funcionalidades:

- Eliminar duplicaciones arquitectónicas únicamente cuando se haya verificado que no tienen consumidores.
- Eliminar imports innecesarios.
- Corregir referencias.
- Eliminar implementaciones obsoletas que ya hayan sido migradas.
- Comprobar que no existan servicios utilizados directamente desde pantallas.
- Comprobar que no existan dependencias circulares.
- Comprobar que Domain sea independiente.
- Comprobar que todas las funcionalidades sigan las mismas convenciones.
- Comprobar que el Design System no tenga componentes duplicados innecesariamente.

No eliminar archivos únicamente porque parezcan no utilizarse. Verificar primero sus referencias y posibles usos dinámicos.

---

# 14. FASE 11: Documentación final

Actualizar la documentación necesaria para reflejar la arquitectura resultante.

Documentar:

1. Estructura final del proyecto.
2. Organización de las capas.
3. Responsabilidades de Data, Domain y Presentation.
4. Funcionamiento de MVVM-MVI.
5. Flujo de Events, States y Effects.
6. Organización de UseCases.
7. Inyección de dependencias con Koin.
8. Navegación.
9. Estructura del Design System.
10. Tokens y componentes compartidos.
11. Configuración de publicación e integración del Design System.
12. Decisiones arquitectónicas importantes.

La documentación debe describir la implementación real, no una arquitectura ideal que no se haya terminado de implementar.

---

# 15. Criterios de aceptación

La tarea se considerará terminada únicamente cuando se cumplan todos los puntos siguientes.

## Arquitectura

- [ ] Toda la aplicación utiliza Clean Architecture.
- [ ] Todas las funcionalidades están organizadas en Data, Domain y Presentation.
- [ ] Domain no depende de Data ni de Presentation.
- [ ] Los repositorios están correctamente separados por interfaces e implementaciones.
- [ ] Las operaciones existentes están encapsuladas en UseCases cuando corresponde.

## MVVM-MVI

- [ ] Todas las pantallas están conectadas a sus ViewModels.
- [ ] Los ViewModels reciben Events.
- [ ] Los ViewModels actualizan States.
- [ ] Los Effects se emiten y consumen cuando corresponde.
- [ ] Los UseCases son ejecutados desde los ViewModels.
- [ ] No existen archivos arquitectónicos creados únicamente para aparentar una estructura MVVM-MVI.
- [ ] No existen pantallas con acceso directo a servicios o fuentes de datos.

## Design System

- [ ] Existe un Design System funcional.
- [ ] Si ya existía, se reorganizó en lugar de duplicarlo.
- [ ] Los tokens están centralizados.
- [ ] Los componentes compartidos están correctamente organizados.
- [ ] Todas las pantallas utilizan el Design System cuando corresponde.
- [ ] La integración no cambió la apariencia visual.

## Integración

- [ ] Koin tiene todas las dependencias correctamente registradas.
- [ ] La navegación funciona como antes.
- [ ] Las dependencias multiplataforma siguen siendo compatibles.
- [ ] El proyecto compila.

## Conservación

- [ ] No se modificó el backend.
- [ ] No se modificó la lógica funcional.
- [ ] No se modificó el comportamiento de las funcionalidades.
- [ ] No se modificó la UI.
- [ ] No se modificaron los tests.
- [ ] No se eliminaron funcionalidades.
- [ ] No se introdujeron cambios de dependencias no autorizados.

---

# 16. Informe de finalización obligatorio

Al terminar, entregar un informe que contenga:

### A. Auditoría inicial

- Problemas arquitectónicos encontrados.
- Funcionalidades revisadas.
- Estado inicial del Design System.

### B. Cambios realizados

- Archivos reorganizados.
- Archivos creados.
- Archivos modificados.
- Estructuras eliminadas únicamente cuando correspondía.
- Funcionalidades refactorizadas.

### C. Arquitectura final

- Estructura de carpetas.
- Implementación de Clean Architecture.
- Implementación de MVVM-MVI.
- Flujo real de Events, States y Effects.
- Integración de UseCases.
- Configuración de Koin.
- Navegación.
- Design System.

### D. Validaciones

- Resultado de compilación.
- Resultado de tests.
- Problemas encontrados.
- Problemas corregidos.
- Comprobaciones visuales realizadas.

### E. Restricciones

Confirmar explícitamente si se conservaron:

- La lógica funcional.
- El comportamiento de la aplicación.
- El diseño visual.
- El backend.
- Los tests.
- Las dependencias y versiones existentes.

Si alguna restricción tuvo que incumplirse por una incompatibilidad técnica, documentar exactamente qué ocurrió y por qué. No ocultar modificaciones.

---

# 17. Instrucción final

Ejecutar la refactorización completa de acuerdo con `AGENTS.md`.

No limitarse a crear carpetas, mover archivos o generar clases vacías.

Se necesita una implementación real, funcional y conectada de toda la arquitectura.

La prioridad principal es conseguir que **todas las funcionalidades y pantallas utilicen Clean Architecture y MVVM-MVI de manera uniforme**, con Events, States, Effects, ViewModels y UseCases correctamente conectados.

El Design System también debe quedar implementado e integrado en toda la aplicación.

Conservar íntegramente la lógica funcional, el comportamiento, la UI, el backend y los tests.

Trabajar progresivamente, verificar cada funcionalidad y corregir los problemas arquitectónicos antes de continuar.

**No declarar la tarea finalizada mientras existan funcionalidades sin migrar, pantallas que incumplan la arquitectura o componentes que estén creados pero no conectados.**