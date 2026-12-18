# ShowStream

Aplicación Android de catálogo de series de televisión. Práctica final (Endterm) del módulo M07-0488, Desarrollo de Interfaces, La Salle DAM 2025.

Autor: Luis Alberto Dávalos Castán.
Repositorio: https://github.com/Kstor10/ShowStream_Endterm

## Funcionalidad

- **Splash** de dos segundos con el logo de ShowStream. Después abre la lista si hay sesión guardada o el login si no la hay.
- **Login** con email y contraseña contra el servicio de autenticación de la práctica. Valida el formato del email y que la contraseña no esté vacía, con los errores bajo cada campo. Las credenciales rechazadas se avisan con una Snackbar.
- **Registro** (tarea opcional) con email, contraseña, repetir contraseña y validación local. Al registrarse vuelve al login.
- **Catálogo** con la lista de series de TVmaze (`https://api.tvmaze.com/shows`): póster, nombre, año, estado, géneros y puntuación. Funciona sin conexión con los datos guardados.
- **Estados de carga y error**: indicador de progreso y mensaje de error con el botón «Reintentar» cuando no hay datos guardados.
- **Detalle** de serie con imagen grande, nombre, géneros, estreno, puntuación, estado, idioma, cadena o plataforma y sinopsis sin etiquetas HTML. Admite scroll. El botón «Más info (sitio oficial)» abre el navegador con un intent implícito y solo aparece si la serie tiene `officialSite`.
- **Cerrar sesión** desde el catálogo: borra la sesión y los datos locales y no permite volver atrás a la lista.
- **Accesibilidad**: `contentDescription` en los pósters («Póster de la serie …»), mensajes de estado y error anunciables por lectores de pantalla.

## Tecnología

| Área | Elección |
|---|---|
| Lenguaje | Kotlin 2.2 |
| Interfaz | Jetpack Compose, Material 3 |
| Navegación | Navigation Compose, con `popUpTo` tras el login y el logout |
| Arquitectura | MVVM: un ViewModel por pantalla con estado inmutable expuesto por `StateFlow` |
| Red | Retrofit con Gson, dos instancias: TVmaze y servicio de autenticación |
| Datos locales | Room (fuente única de verdad del catálogo) y DataStore (sesión) |
| Imágenes | Coil 3 |
| Pruebas | JUnit (unitarias) y Compose UI Test (instrumentadas) |

## Estructura

```
app/src/main/java/com/albertodavalos/showstream/
├── MainActivity.kt
├── data/
│   ├── AuthRepository.kt     login, registro y sesión (DataStore)
│   └── ShowRepository.kt     Retrofit, entidad, DAO y base de datos Room, mapeo
└── ui/
    ├── ShowStreamApp.kt      grafo de navegación y formularios
    ├── AuthViewModel.kt
    ├── ShowsViewModel.kt
    ├── CatalogueScreen.kt
    ├── DetailScreen.kt
    ├── Validation.kt
    └── theme/
app/src/test/                  pruebas unitarias (validación)
app/src/androidTest/           pruebas de interfaz con Compose
```

## Cómo compilarlo

1. Abre la carpeta del proyecto con Android Studio.
2. Crea el archivo `local.properties` en la raíz del proyecto, junto a `settings.gradle.kts`, con la clave del servicio de autenticación que figura en el anexo del enunciado:

   ```
   AUTH_API_KEY=<clave del anexo>
   ```

   El archivo no se versiona. La clave se carga en `BuildConfig.AUTH_API_KEY` mediante Gradle y solo se envía, en la cabecera `X-Api-Key`, al servicio de autenticación.
3. Sincroniza Gradle y ejecuta la configuración `app` en un emulador o dispositivo con API 26 o superior. También se puede usar `./gradlew assembleDebug`.

Usuario de prueba de la práctica: `admin@lasalle.es` con contraseña `admin1234`.

## Pruebas

Pruebas unitarias de la validación de formularios:

```
./gradlew testDebugUnitTest
```

Pruebas de interfaz (necesitan un emulador o dispositivo con conexión a internet):

```
./gradlew connectedDebugAndroidTest
```

Cubren que un login válido abre el catálogo y que pulsar una serie abre su detalle.

## Entrega

El APK y el AAB de release firmados (`app-release.apk` y `app-release.aab`) están en la raíz del ZIP de entrega. La keystore no forma parte del proyecto ni del repositorio.

Datos de series proporcionados por [TVmaze](https://www.tvmaze.com/api).
