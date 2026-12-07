# AGENTS.md — Arquitectura, MVVM-MVI y Design System

# 1. PROYECTO

Este proyecto es una aplicación Kotlin Multiplatform desarrollada utilizando tecnologías como:

- Kotlin Multiplatform.
- Compose Multiplatform.
- Clean Architecture.
- MVVM-MVI.
- Ktor.
- Koin.
- Kotlin Serialization.
- Room.
- Firebase.
- gRPC.
- Design System compartido.

El proyecto debe mantener una arquitectura organizada, escalable, mantenible y uniforme en todas sus funcionalidades.

El objetivo arquitectónico es utilizar:

1. Clean Architecture para separar responsabilidades.
2. MVVM-MVI para administrar el estado y las interacciones de las pantallas.
3. Design System para centralizar los estilos, tokens y componentes visuales.
4. Koin para gestionar la inyección de dependencias.

Estas reglas deben respetarse en todas las funcionalidades nuevas y existentes.

---

# 2. REGLAS PRINCIPALES

## 2.1. Prioridad de la arquitectura

La aplicación debe utilizar obligatoriamente Clean Architecture y el patrón MVVM-MVI.

No basta con crear carpetas que tengan nombres como data, domain y presentation.

Se debe implementar realmente la separación de responsabilidades y la comunicación entre todas las capas.

Cada funcionalidad debe utilizar los componentes arquitectónicos que le corresponden.

## 2.2. Regla fundamental: no reinventar la lógica

Cuando se trabaje sobre funcionalidades existentes:

- Conservar todas las operaciones.
- Conservar las reglas de negocio.
- Conservar los cálculos.
- Conservar las validaciones.
- Conservar los parámetros.
- Conservar los resultados.
- Conservar los contratos.
- Conservar los flujos de ejecución.
- Conservar los mensajes.
- Conservar el comportamiento de los componentes.

Si una pantalla realiza actualmente una operación, esa misma operación debe continuar realizándose después de la refactorización.

La diferencia es que debe ejecutarse desde la capa arquitectónica correspondiente.

**La lógica se traslada a su responsabilidad correcta, no se reinventa ni se reemplaza por una implementación diferente.**

## 2.3. Uniformidad obligatoria

Todas las secciones y pantallas deben seguir la misma arquitectura.

No se permite:

- Implementar MVVM-MVI solamente en algunas pantallas.
- Mantener pantallas que llamen directamente a servicios.
- Mantener llamadas HTTP dentro de Composable.
- Mantener lógica de acceso a datos dentro de la UI.
- Mantener operaciones de negocio directamente en las pantallas.
- Crear funcionalidades nuevas utilizando patrones diferentes sin justificación.
- Mezclar responsabilidades entre Data, Domain y Presentation.

La arquitectura debe ser uniforme en toda la aplicación.

## 2.4. Regla de análisis previo

Antes de modificar cualquier archivo:

1. Analizar la estructura existente.
2. Identificar patrones utilizados en funcionalidades similares.
3. Revisar las implementaciones existentes.
4. Identificar las dependencias.
5. Revisar la arquitectura actual.
6. Identificar los archivos que deben modificarse.
7. Identificar los archivos que deben crearse.
8. Explicar los cambios arquitectónicos necesarios.

Para una refactorización integral previamente autorizada, presentar el plan antes de comenzar y proceder dentro del alcance autorizado.

No ampliar el alcance sin autorización.

## 2.5. Modificaciones permitidas

Modificar únicamente los archivos necesarios para cumplir la tarea.

No:

- Cambiar nombres de paquetes sin necesidad.
- Mover archivos innecesariamente.
- Cambiar Gradle sin necesidad.
- Actualizar dependencias sin autorización.
- Cambiar versiones de Kotlin.
- Cambiar versiones de Compose.
- Eliminar código existente que todavía se utiliza.
- Reemplazar una implementación funcional por otra diferente sin justificarlo.
- Crear abstracciones innecesarias.
- Duplicar implementaciones.

---

# 3. CLEAN ARCHITECTURE

Las capas principales son:

- presentation
- domain
- data

La dirección de las dependencias debe respetar el principio de inversión de dependencias:

**Presentation → Domain ← Data**

Domain no debe depender de Presentation ni de implementaciones concretas de Data.

Data implementa los contratos definidos en Domain.

## 3.1. Estructura obligatoria

Cada funcionalidad debe organizarse siguiendo esta estructura de referencia:

```text
feature/
│
├── data/
│   │
│   ├── datasource/
│   │   └── FeatureRemoteDataSource.kt
│   │
│   ├── dto/
│   │   ├── FeatureDto.kt
│   │   └── AdditionalDto.kt
│   │
│   ├── mapper/
│   │   └── FeatureMapper.kt
│   │
│   ├── repository/
│   │   └── FeatureRepositoryImpl.kt
│   │
│   └── service/
│       └── FeatureService.kt
│
├── domain/
│   │
│   ├── model/
│   │   └── FeatureModel.kt
│   │
│   ├── repository/
│   │   └── FeatureRepository.kt
│   │
│   └── usecase/
│       ├── GetFeatureUseCase.kt
│       ├── CreateFeatureUseCase.kt
│       ├── UpdateFeatureUseCase.kt
│       └── DeleteFeatureUseCase.kt
│
└── presentation/
    │
    ├── screen/
    │   └── FeatureScreen.kt
    │
    └── viewmodel/
        ├── FeatureViewModel.kt
        ├── FeatureState.kt
        ├── FeatureEvent.kt
        └── FeatureEffect.kt
```

Los nombres deben adaptarse a cada funcionalidad.

No crear archivos vacíos ni componentes que no tengan una responsabilidad real.

Cuando una funcionalidad tenga varias pantallas relacionadas, organizar sus ViewModels y States de manera que cada pantalla tenga una gestión de estado clara y coherente.

La estructura debe conservar una organización consistente.

## 3.2. DATA

Contiene las implementaciones relacionadas con el acceso a datos.

### datasource/

- Interfaces de acceso a fuentes de datos.
- Operaciones de acceso remoto y local.
- Abstracciones necesarias para desacoplar las fuentes de datos.

### dto/

- Modelos de transferencia de datos.
- Estructuras de respuestas.
- Estructuras de solicitudes.
- Anotaciones de serialización.

### mapper/

- Conversión de DTO a modelos de dominio.
- Conversión de modelos de dominio a DTO cuando corresponda.
- Transformaciones necesarias para adaptar las fuentes de datos.

No introducir reglas de negocio en los mappers.

### repository/

- Implementaciones de los contratos de Domain.
- Coordinación de fuentes de datos.
- Conservación de resultados y errores.

### service/

- Comunicación con API.
- Comunicación con Firebase.
- Acceso a Room.
- Comunicación gRPC.
- Integraciones externas.

Mantener las implementaciones tecnológicas existentes.

## 3.3. DOMAIN

Contiene los modelos y contratos independientes de las tecnologías externas.

### model/

Modelos de dominio independientes de los DTO.

### repository/

Interfaces que definen las operaciones disponibles para la aplicación.

### usecase/

Cada operación debe estar organizada mediante casos de uso cuando corresponda.

Ejemplos:

- GetFeatureUseCase.
- GetFeatureByIdUseCase.
- CreateFeatureUseCase.
- UpdateFeatureUseCase.
- DeleteFeatureUseCase.

Los UseCase deben ser el punto de acceso del ViewModel a las operaciones de Domain.

No deben contener lógica de presentación ni depender de servicios concretos.

## 3.4. PRESENTATION

Contiene las pantallas, ViewModels y componentes de estado.

Las pantallas deben estar separadas de la lógica de acceso a datos.

Cada pantalla debe utilizar el ViewModel correspondiente.

No realizar llamadas HTTP, consultas a bases de datos ni operaciones directas sobre servicios desde las Composable.

---

# 4. MVVM-MVI — PATRÓN OBLIGATORIO

El patrón MVVM-MVI es uno de los requisitos arquitectónicos más importantes del proyecto.

Se debe implementar realmente en todas las funcionalidades y pantallas.

## 4.1. ViewModel

Cada pantalla que gestione estado e interacciones debe contar con su ViewModel correspondiente.

Responsabilidades:

- Recibir Events.
- Ejecutar UseCase.
- Gestionar el State.
- Actualizar el State.
- Emitir Effects.
- Gestionar operaciones asíncronas.
- Coordinar las operaciones de presentación.
- Gestionar los estados de carga y error.

El ViewModel no debe acceder directamente a servicios, DataSource, DAO ni implementaciones de Repository.

Debe utilizar los UseCase de Domain.

## 4.2. State

Cada pantalla debe tener un State que represente su estado actual.

Ejemplo:

```kotlin
data class FeatureState(
    val items: List<FeatureModel> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)
```

Reglas:

- Utilizar data class.
- Mantener estados inmutables.
- Utilizar StateFlow.
- Actualizar mediante copy().
- Evitar estados duplicados.
- Representar los datos necesarios para renderizar la pantalla.
- Mantener los estados existentes y su comportamiento.

## 4.3. Event

Cada pantalla debe tener sus Events.

Ejemplo:

```kotlin
sealed interface FeatureEvent {

    data object OnLoad : FeatureEvent

    data object OnRefresh : FeatureEvent

    data class OnSelectItem(
        val id: String
    ) : FeatureEvent

}
```

Los Events representan las intenciones del usuario.

Ejemplos:

- Cargar información.
- Actualizar.
- Buscar.
- Filtrar.
- Seleccionar.
- Registrar.
- Editar.
- Eliminar.
- Confirmar.
- Cancelar.
- Reintentar.

La UI debe comunicar las acciones mediante Events.

## 4.4. Effect

Cada pantalla debe tener sus Effects cuando existan acciones de una sola ejecución.

Ejemplo:

```kotlin
sealed interface FeatureEffect {

    data class ShowToast(
        val message: String
    ) : FeatureEffect

    data class ShowError(
        val message: String
    ) : FeatureEffect

}
```

Los Effects pueden utilizarse para:

- Notificaciones.
- Navegación.
- Mensajes.
- Diálogos.
- Acciones puntuales.
- Resultados de operaciones.

Utilizar SharedFlow o el mecanismo equivalente existente para comunicar estos efectos.

No almacenar acciones de una sola ejecución como si fueran estados permanentes.

## 4.5. Flujo obligatorio

```text
UI / SCREEN
     |
     v
   EVENT
     |
     v
 VIEWMODEL
     |
     +----------+
     |          |
     v          v
   STATE      USECASE
     |          |
     |          v
     |        DOMAIN
     |          |
     |          v
     |      REPOSITORY
     |          |
     |          v
     |         DATA
     |          |
     |          v
     |      DATASOURCE
     |          |
     |          v
     |        SERVICE
     |          |
     |          v
     |      DATA SOURCE
     |
     v
    UI

 VIEWMODEL
     |
     v
   EFFECT
     |
     v
  ACCIÓN ÚNICA
```

**No basta con crear los cuatro archivos. Deben estar conectados y funcionar conjuntamente.**

---

# 5. REVISIÓN INTEGRAL DE TODAS LAS PANTALLAS Y ARCHIVOS

Cuando se solicite una refactorización arquitectónica:

Se debe revisar toda la aplicación, no solamente las pantallas principales.

Revisar:

- Todas las pantallas.
- Todas las secciones.
- Todos los formularios.
- Todas las pantallas secundarias.
- Pantallas de detalle.
- Componentes reutilizables.
- ViewModels.
- Servicios.
- Repositorios.
- DataSource.
- Modelos.
- DTO.
- Mappers.
- UseCase.
- Módulos de inyección.
- Navegación.
- Componentes de presentación.
- Componentes de estado.
- Integraciones externas.
- Design System.

Identificar las responsabilidades incorrectamente ubicadas.

Si una pantalla contiene operaciones de acceso a datos, trasladarlas a Data mediante las abstracciones de Domain.

Si una pantalla contiene operaciones que corresponden a casos de uso, trasladarlas a Domain.

Si una pantalla gestiona estados directamente, integrarla con su ViewModel.

Si una pantalla no utiliza MVVM-MVI, adaptarla.

Si existen componentes que mezclan responsabilidades, separarlos sin modificar su funcionamiento.

**No dejar pantallas ni funcionalidades fuera de la arquitectura objetivo.**

---

# 6. DESIGN SYSTEM

El proyecto debe utilizar un Design System compartido, centralizado y reutilizable.

Si el Design System no existe, se debe crear.

Si ya existe, se debe auditar, reorganizar y adaptar a una estructura coherente.

El Design System debe ser utilizado por todas las pantallas de la aplicación.

No debe existir una implementación visual diferente para cada sección cuando se trate de componentes que pertenecen al sistema de diseño.

## 6.1. Objetivo

Centralizar:

- Colores.
- Tipografía.
- Espaciados.
- Formas.
- Temas.
- Componentes atómicos.
- Iconos.
- Estilos reutilizables.

Todas las pantallas deben consumir los recursos del Design System.

La UI debe mantener su apariencia actual.

**La centralización visual no autoriza a modificar el diseño existente.**

Si actualmente un botón tiene un color, tamaño, forma o tipografía determinados, esos valores deben conservarse al trasladar su implementación al Design System.

No aplicar estilos nuevos por iniciativa propia.

## 6.2. Estructura del Design System

Utilizar como referencia la siguiente organización:

```text
ds/
│
├── build.gradle.kts
│
└── src/
    │
    └── commonMain/
        │
        └── kotlin/
            │
            └── edu/
                │
                └── ucb/
                    │
                    └── ds/
                        │
                        ├── theme/
                        │   ├── Color.kt
                        │   ├── Type.kt
                        │   ├── Theme.kt
                        │   ├── Shape.kt
                        │   └── Spacing.kt
                        │
                        ├── components/
                        │   │
                        │   ├── buttons/
                        │   │   └── PrimaryButton.kt
                        │   │
                        │   ├── textfields/
                        │   │   └── PrimaryTextField.kt
                        │   │
                        │   ├── cards/
                        │   │   └── PrimaryCard.kt
                        │   │
                        │   ├── surfaces/
                        │   │   └── PrimarySurface.kt
                        │   │
                        │   ├── lists/
                        │   │   └── PrimaryList.kt
                        │   │
                        │   └── labels/
                        │       └── PrimaryLabel.kt
                        │
                        └── icons/
                            └── UserIcon.kt
```

Esta estructura es una referencia organizativa.

Adaptar los nombres a los componentes existentes y evitar duplicaciones.

No crear componentes que no tengan una utilidad real.

## 6.3. Design Tokens

Definir los tokens centralizados.

### Colors

Como mínimo:

- Primary.
- Secondary.
- Background.
- Error.

También pueden existir otros tokens si la aplicación los necesita actualmente:

- Surface.
- OnPrimary.
- OnSecondary.
- OnBackground.
- OnSurface.
- Border.
- Disabled.
- Success.
- Warning.

Los valores deben corresponder a los colores que ya utiliza la aplicación.

No inventar una nueva paleta.

### Typography

Centralizar:

- Heading.
- Body.
- Label.

También pueden definirse variantes para los tamaños y pesos tipográficos existentes.

Mantener las tipografías actuales.

### Spacing

Centralizar los espaciados.

Valores de referencia:

- Small: 4.dp.
- Medium: 8.dp.
- Large: 16.dp.

Si la aplicación utiliza otros espaciados, conservarlos e incorporarlos como tokens adicionales.

No sustituir valores existentes por los valores de referencia si esto modifica la interfaz.

### Shape

Centralizar las formas y radios utilizados actualmente.

Mantener los bordes, radios y proporciones originales.

## 6.4. Forma de acceso

El Design System debe proporcionar una API consistente.

Ejemplo:

```kotlin
MyProjectTheme.colors.primary
MyProjectTheme.colors.secondary
MyProjectTheme.colors.background

MyProjectTheme.typography.heading
MyProjectTheme.typography.body
MyProjectTheme.typography.label

MyProjectTheme.spacing.small
MyProjectTheme.spacing.medium
MyProjectTheme.spacing.large
```

Los nombres pueden adaptarse a la implementación real, pero deben ser consistentes y fáciles de utilizar.

## 6.5. Componentes atómicos

Centralizar los componentes visuales reutilizables.

Como mínimo, revisar:

- Botones.
- Campos de texto.
- Cards.
- Surfaces.
- Listas.
- Labels.
- Iconos.

Cada componente debe:

- Ser reutilizable.
- Tener parámetros claros.
- Utilizar los Design Tokens.
- Mantener los estilos originales.
- Evitar lógica de negocio.
- Evitar dependencias de funcionalidades específicas.
- Mantener compatibilidad con Compose Multiplatform.

No duplicar un mismo componente en distintas secciones cuando puede utilizarse el componente compartido.

Los componentes específicos de una funcionalidad pueden permanecer en su módulo correspondiente.

## 6.6. Theme

Implementar un tema centralizado que permita acceder a los tokens.

El Theme debe proporcionar:

- Colores.
- Tipografía.
- Espaciados.
- Formas.
- Configuraciones visuales existentes.

Todas las pantallas deben utilizar el Theme del Design System.

No crear temas independientes para cada funcionalidad si deben compartir el mismo sistema de diseño.

Conservar los modos de tema que ya existan.

---

# 7. CONFIGURACIÓN Y PUBLICACIÓN DEL DESIGN SYSTEM

El Design System debe funcionar como una biblioteca compartida que pueda consumirse desde el proyecto principal.

Utilizar como referencia la siguiente configuración.

## 7.1. Configuración de Gradle

En el módulo del Design System, revisar la configuración del plugin:

```kotlin
plugins {
    id("maven-publish")
}
```

Configurar:

```kotlin
group = "edu.ucb.ds"
version = "1.0.0-SNAPSHOT"
```

La biblioteca debe mantener una configuración compatible con Kotlin Multiplatform y Compose Multiplatform.

No modificar las versiones existentes de las tecnologías sin autorización.

No reemplazar la configuración del proyecto si ya existe una configuración equivalente y funcional.

## 7.2. Publicación local

El Design System debe poder publicarse en Maven Local utilizando:

```bash
./gradlew publishToMavenLocal
```

Comprobar que la publicación genere correctamente los artefactos necesarios.

No considerar la publicación exitosa únicamente porque Gradle no muestre errores iniciales.

Verificar que la dependencia pueda resolverse desde el proyecto consumidor.

## 7.3. Configuración del proyecto consumidor

En el `settings.gradle.kts` del proyecto consumidor, revisar la configuración de repositorios.

Debe incluir `mavenLocal()` dentro de los repositorios de resolución de dependencias.

Ejemplo:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        mavenLocal()
    }
}
```

No eliminar los repositorios existentes.

Mantener la configuración original y agregar Maven Local cuando corresponda.

## 7.4. Dependencia del Design System

En las dependencias de `commonMain` del proyecto consumidor:

```kotlin
commonMain.dependencies {
    implementation("edu.ucb.ds:shared:1.0.0-SNAPSHOT")
}
```

Verificar que el nombre real del artefacto publicado sea `shared`.

Si el módulo utiliza otro nombre, comprobar su configuración de publicación y ajustar la dependencia al artefacto real.

No asumir que el nombre del módulo y el nombre del artefacto son necesariamente iguales.

## 7.5. Compatibilidad de dependencias

El proyecto del Design System y el proyecto consumidor deben tener configuraciones compatibles.

Revisar:

- `libs.versions.toml` del proyecto principal.
- `libs.versions.toml` del Design System.
- Versiones de Kotlin.
- Versiones de Compose.
- Plugins.
- Dependencias compartidas.
- Configuración de Kotlin Multiplatform.
- Configuración de Compose Compiler cuando corresponda.

Si existen incompatibilidades, identificarlas y documentarlas.

No actualizar versiones automáticamente.

No introducir versiones diferentes sin justificar su necesidad.

Priorizar la reutilización de las versiones compatibles que ya utiliza el proyecto principal.

---

# 8. INTEGRACIÓN DEL DESIGN SYSTEM EN TODAS LAS PANTALLAS

El Design System no debe quedarse como una biblioteca aislada.

Se debe integrar realmente en toda la aplicación.

Revisar todas las pantallas y componentes visuales.

Identificar:

- Botones duplicados.
- Campos de texto duplicados.
- Cards duplicadas.
- Estilos repetidos.
- Colores declarados directamente.
- Tipografías declaradas directamente.
- Espaciados repetidos.
- Formas y radios repetidos.
- Iconos compartidos.

Cuando un componente pertenezca al Design System, utilizar su implementación compartida.

Reemplazar las implementaciones locales únicamente cuando el componente compartido pueda reproducir exactamente su apariencia y comportamiento.

No reemplazar componentes específicos que tengan una función diferente.

No modificar las interacciones de los componentes.

No modificar los formularios.

No modificar la distribución de las pantallas.

No cambiar las animaciones.

No modificar las dimensiones visuales.

**El resultado debe ser una UI visualmente idéntica, pero con estilos y componentes centralizados.**

---

# 9. COMPOSE MULTIPLATFORM

Seguir las convenciones de Compose Multiplatform.

Las Composable deben:

- Ser pequeñas y reutilizables.
- Recibir parámetros cuando corresponda.
- Evitar lógica de negocio.
- Utilizar ViewModel para administrar el estado.
- Observar State.
- Enviar Events.
- Consumir Effects.
- Utilizar componentes del Design System.
- Mantener las implementaciones visuales existentes.

No colocar llamadas HTTP directamente dentro de una Composable.

No colocar operaciones de base de datos dentro de una Composable.

No utilizar servicios directamente desde las pantallas.

Mantener las implementaciones compatibles con los targets existentes.

Priorizar `commonMain` cuando la implementación sea compartida y sea compatible con las plataformas.

No mover código específico de plataforma a `commonMain` si utiliza APIs que no son multiplataforma.

---

# 10. INYECCIÓN DE DEPENDENCIAS CON KOIN

Organizar la inyección de dependencias respetando la separación arquitectónica.

## 10.1. DataModule

Registrar:

- DataSource.
- Service.
- RepositoryImpl.
- Interfaces de Repository.

Ejemplo:

```kotlin
val dataModule = module {

    single<FeatureRemoteDataSource> {
        FeatureService()
    }

    single<FeatureRepository> {
        FeatureRepositoryImpl(get())
    }

}
```

## 10.2. DomainModule

Registrar los UseCase.

```kotlin
val domainModule = module {

    factory {
        GetFeatureUseCase(get())
    }

}
```

## 10.3. PresentationModule

Registrar los ViewModel.

```kotlin
val presentationModule = module {

    viewModelOf(::FeatureViewModel)

}
```

## 10.4. Reglas

- Evitar registros duplicados.
- Evitar dependencias circulares.
- Mantener los scopes necesarios.
- Mantener la inicialización existente.
- Garantizar que cada ViewModel pueda resolverse.
- Garantizar que los UseCase reciban sus dependencias.
- Garantizar que los Repository utilicen las implementaciones correctas.

---

# 11. NAVEGACIÓN

Mantener el sistema de navegación existente.

Revisar la conexión entre:

```text
AppNavHost
    |
    v
NavRoute
    |
    v
FeatureScreen
    |
    v
FeatureViewModel
```

Conservar:

- Todas las rutas.
- Argumentos.
- Parámetros.
- Destinos.
- Transiciones.
- Navegación hacia atrás.
- Comportamientos existentes.

Los Effects pueden utilizarse para comunicar acciones de navegación cuando corresponda.

No cambiar el comportamiento de la navegación durante una refactorización arquitectónica.

---

# 12. TECNOLOGÍAS EXISTENTES

Mantener las tecnologías y servicios que ya utiliza el proyecto.

Revisar su ubicación arquitectónica y conservar su funcionamiento.

Entre ellos:

- Ktor.
- Koin.
- Room.
- Firebase.
- Firestore.
- Realtime Database.
- Remote Config.
- gRPC.
- WorkManager.
- Push Notifications.
- Kotlin Serialization.
- Servicios de autenticación.
- Almacenamiento local.
- APIs externas.

Reglas:

- No sustituir servicios existentes.
- No modificar contratos.
- No cambiar endpoints.
- No modificar consultas.
- No cambiar la configuración de autenticación.
- No modificar las operaciones de persistencia.
- No modificar las tareas en segundo plano.
- No modificar los mecanismos de sincronización.

La reorganización debe respetar las características de cada tecnología.

---

# 13. RESTRICCIONES DE FUNCIONAMIENTO

Estas restricciones son obligatorias cuando se realicen tareas de arquitectura o refactorización.

## 13.1. Backend

No modificar:

- Controladores.
- Endpoints.
- Servicios.
- Reglas de negocio.
- Validaciones.
- Consultas.
- Base de datos.
- Contratos de comunicación.
- Autenticación.
- Autorización.

No cambiar el funcionamiento del backend.

## 13.2. Frontend

No modificar:

- Diseño visual.
- Colores.
- Tipografías.
- Dimensiones.
- Distribuciones.
- Componentes visuales.
- Formularios.
- Interacciones.
- Animaciones.
- Navegación funcional.
- Procesos existentes.

Se permite modificar internamente las pantallas para conectarlas con ViewModel, State, Event, Effect y Design System, siempre que se conserve su apariencia y comportamiento.

## 13.3. Tests

No modificar:

- Tests unitarios.
- Tests de integración.
- Tests de UI.
- Mocks.
- Fakes.
- Fixtures.
- Assertions.
- Configuraciones de pruebas.
- Datos de prueba.

No eliminar ni deshabilitar pruebas.

Si un test falla después de una refactorización, corregir la implementación productiva.

Nunca modificar las expectativas del test para ocultar un error.

## 13.4. Gradle y dependencias

No modificar versiones sin autorización.

Los cambios de Gradle deben limitarse a lo estrictamente necesario para integrar correctamente el Design System o mantener la arquitectura.

No realizar actualizaciones generales.

---

# 14. KOTLIN

Seguir las convenciones estándar de Kotlin.

Preferir:

- val sobre var cuando sea posible.
- data class para modelos de datos.
- Funciones pequeñas.
- Nombres descriptivos.
- Null safety.
- Coroutines para operaciones suspendidas.
- Flows para estados y flujos reactivos.

Evitar:

- Código duplicado.
- Funciones excesivamente grandes.
- lateinit innecesario.
- !! cuando pueda evitarse.
- Comentarios que expliquen código obvio.
- Acoplamiento entre capas.
- Dependencias circulares.

No modificar la lógica de las operaciones durante la reorganización.

---

# 15. VALIDACIÓN OBLIGATORIA

Después de cualquier refactorización, comprobar:

## Arquitectura

- [ ] Todas las funcionalidades utilizan Clean Architecture.
- [ ] Todas las funcionalidades tienen separación Data, Domain y Presentation.
- [ ] Todas las pantallas utilizan el ViewModel correspondiente.
- [ ] Los ViewModel utilizan UseCase.
- [ ] Los UseCase utilizan contratos de Repository.
- [ ] Los Repository tienen implementaciones en Data.
- [ ] Los DataSource están correctamente conectados.
- [ ] Los Mapper funcionan correctamente.
- [ ] Los DTO conservan sus contratos.
- [ ] No existen dependencias circulares.

## MVVM-MVI

- [ ] Todos los ViewModel reciben Events.
- [ ] Los Events ejecutan las operaciones correspondientes.
- [ ] Los ViewModel actualizan State.
- [ ] Las pantallas observan State.
- [ ] Los Effects se emiten correctamente.
- [ ] Las pantallas consumen los Effects.
- [ ] Las operaciones asíncronas conservan su funcionamiento.
- [ ] No existe lógica de acceso a datos en las Composable.
- [ ] No existen llamadas HTTP directas desde las pantallas.
- [ ] No existen pantallas que mantengan un patrón diferente sin justificación.

## Design System

- [ ] Existe un Design System compartido.
- [ ] Está organizado correctamente.
- [ ] Los tokens están centralizados.
- [ ] Los colores están centralizados.
- [ ] La tipografía está centralizada.
- [ ] Los espaciados están centralizados.
- [ ] Las formas están centralizadas.
- [ ] Los componentes atómicos están organizados.
- [ ] Los componentes reutilizables utilizan los tokens.
- [ ] Todas las pantallas utilizan el Design System cuando corresponde.
- [ ] No existen implementaciones duplicadas de componentes compartidos.
- [ ] La interfaz conserva su apariencia original.
- [ ] El módulo se publica correctamente en Maven Local.
- [ ] El proyecto consumidor resuelve correctamente la dependencia.

## Funcionamiento

- [ ] Todas las funcionalidades siguen funcionando.
- [ ] Los formularios siguen funcionando.
- [ ] Las operaciones CRUD siguen funcionando.
- [ ] La comunicación con el backend sigue funcionando.
- [ ] La autenticación sigue funcionando.
- [ ] Las fuentes de datos siguen funcionando.
- [ ] La persistencia local sigue funcionando.
- [ ] Las integraciones externas siguen funcionando.
- [ ] La navegación sigue funcionando.
- [ ] Koin resuelve todas las dependencias.

## Integridad del proyecto

- [ ] El proyecto compila.
- [ ] Los módulos Gradle compilan.
- [ ] No existen imports rotos.
- [ ] No existen referencias inválidas.
- [ ] No existen dependencias duplicadas.
- [ ] Los tests existentes pasan sin modificaciones.
- [ ] No se han introducido cambios funcionales.

---

# 16. DOCUMENTACIÓN DE CAMBIOS

Cuando se complete una refactorización importante, generar un informe que incluya:

1. Arquitectura anterior.
2. Arquitectura implementada.
3. Estructura de carpetas.
4. Funcionalidades revisadas.
5. Pantallas adaptadas.
6. ViewModels implementados.
7. States implementados.
8. Events implementados.
9. Effects implementados.
10. UseCase creados o reorganizados.
11. Repository reorganizados.
12. DataSource y Services reorganizados.
13. Módulos de Koin modificados.
14. Navegación adaptada.
15. Design System creado o reorganizado.
16. Tokens implementados.
17. Componentes compartidos.
18. Integración Maven Local.
19. Archivos creados.
20. Archivos modificados.
21. Archivos movidos.
22. Validaciones ejecutadas.
23. Resultados de compilación.
24. Resultados de tests.
25. Problemas encontrados y soluciones.

No afirmar que una validación fue exitosa si no se ejecutó realmente.

---

# 17. REGLAS PARA NUEVAS FUNCIONALIDADES

Toda funcionalidad nueva debe respetar obligatoriamente la arquitectura establecida.

Antes de implementar una funcionalidad:

1. Buscar una funcionalidad equivalente.
2. Utilizarla como referencia.
3. Mantener la estructura de carpetas.
4. Mantener el patrón DataSource.
5. Mantener el patrón Service/Repository.
6. Mantener el patrón Model/DTO/Mapper.
7. Mantener el patrón UseCase.
8. Mantener el patrón ViewModel.
9. Implementar State.
10. Implementar Event.
11. Implementar Effect cuando corresponda.
12. Mantener el patrón de navegación.
13. Mantener la inyección de dependencias.
14. Utilizar el Design System.
15. Reutilizar componentes existentes.

No introducir patrones nuevos si no son necesarios.

No duplicar componentes que ya existen.

No crear estilos visuales independientes cuando el Design System ya proporciona el componente correspondiente.

---

# 18. PRINCIPIO FINAL DEL PROYECTO

La aplicación debe mantener una arquitectura uniforme y consistente.

Todas las funcionalidades deben seguir Clean Architecture.

Todas las pantallas deben utilizar MVVM-MVI de manera real.

Todos los componentes visuales compartidos deben utilizar el Design System.

Las responsabilidades deben estar correctamente separadas.

El código debe ser mantenible, escalable, reutilizable y fácil de depurar.

**REGLAS FUNDAMENTALES:**

1. No basta con crear carpetas: conectar realmente Events, States, Effects, ViewModels y UseCases.
2. La lógica se traslada, no se reinventa.
3. La uniformidad arquitectónica es obligatoria en todas las pantallas y funcionalidades.
4. El Design System debe existir como biblioteca compartida y estar integrado en toda la aplicación.
5. La UI debe conservar su apariencia y comportamiento.
6. El backend debe conservar su funcionamiento.
7. Los tests deben permanecer intactos.
8. No introducir dependencias innecesarias ni actualizar versiones sin autorización.

**EL OBJETIVO ES TENER UNA APLICACIÓN CON CLEAN ARCHITECTURE + MVVM-MVI + DESIGN SYSTEM REALMENTE IMPLEMENTADOS, SIN ALTERAR SU FUNCIONAMIENTO ORIGINAL.**