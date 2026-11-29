# Guía de entendimiento técnico — Jaqui

Esta guía explica **qué código se integró, dónde está, cómo funcionan las APIs, cómo se prueba y cómo se defiende**. Complementa el [`README.md`](../README.md) y el [`defensa.md`](defensa.md).

---

## 1. Mapa de dónde está cada cosa

```
Jaqui/
├─ app/src/main/java/com/example/jaqui/
│  ├─ MainActivity.kt                  → Activity única, tema + Scaffold
│  ├─ navigation/AppNavigation.kt      → NavHost con 8 rutas
│  ├─ ui/screens/                      → Traductor, Login, Formulario, Menu,
│  │                                     Tarjetas, Quiz, Memoria, Post
│  ├─ viewmodel/                       → lógica + StateFlow (7 ViewModels) + JaquiViewModelFactory
│  ├─ repository/                      → interfaces + implementaciones
│  │   ├─ AuthRepository               → usuarios en DataStore
│  │   ├─ ContenidoRepository          → catálogo incluido + caché DataStore
│  │   ├─ TraduccionRepository         → Google Translate → MyMemory → copia local
│  │   └─ PostRepository               → JSONPlaceholder
│  ├─ data/remote/
│  │   ├─ ApiConfig.kt                 → OkHttp + Retrofit (solo HTTPS externo)
│  │   ├─ ApiService.kt                → JSONPlaceholder
│  │   ├─ TraduccionApiService.kt      → Google Translate y MyMemory
│  │   └─ dto/ApiDtos.kt               → DTOs de traducción
│  ├─ data/local/JaquiDataStore.kt     → persistencia local (usuarios, índice, caché)
│  ├─ data/model/Post.kt
│  └─ model/                           → UiState, Palabra, VocabularioTransporte (15 palabras)
│  ├─ AndroidManifest.xml              → INTERNET y VIBRATE (nada de red local)
├─ app/src/test/java/com/example/jaqui/ → 6 clases de pruebas
├─ docs/                               → esta guía, guías de estudio y guiones
├─ README.md                           → documentación técnica principal
└─ release/ + keystore.properties      → firma (excluidos de Git)
```

> Ya no existe `backend/`: la directiva fue **no hacer servidores propios**. El antiguo `auth-service` y `contenido-service` se eliminaron y sus datos se incorporaron a la app.

---

## 2. Flujo completo de la app

1. `MainActivity` llama a `setContent { JaquiTheme { Scaffold { AppNavigation() } } }`. No pide permisos en runtime.
2. `AppNavigation` define un `NavHost`. La ruta inicial es `inicio` → `TraductorScreen`.
3. Desde inicio puedes entrar como invitado, registrarte o iniciar sesión.
4. **Registro:** `FormularioScreen` → `FormularioViewModel.validarFormulario()` → `AuthRepository.registrar()` → `usuarioExiste()` en DataStore → `guardarUsuario()` → `onRegistroExitoso` → navega a `menu`.
5. **Login:** mismas validaciones → `AuthRepository.verificarCredenciales()` lee el JSON de usuarios en DataStore. Si las credenciales no coinciden, error general.
6. **Menú:** botones para tarjetas, quiz, memoria y posts.
7. **Tarjetas:** `JaquiViewModelFactory` crea `TarjetasViewModel`; pide palabras a `ContenidoRepository` → lee `VocabularioTransporte` (15 palabras incluidas) → guarda copia en DataStore → `StateFlow` → pantalla con **"Vocabulario incluido · funciona sin internet"**. Si falla la escritura, lee la copia y muestra **"Contenido guardado (sin conexión)"**.
8. **Quiz:** usa el mismo vocabulario incluido; genera 3 opciones, controla puntaje, mensaje, avance y reinicio.
9. **Memoria:** 20 cartas mezcladas, 10 pares, aciertos, bloqueo de 900 ms tras un fallo, cronómetro, vibración y TTS.
10. **Posts:** `PostViewModel` → `PostRepository` → `GET /posts` a JSONPlaceholder.
11. **Traducción:** `TraduccionRepository` intenta Google Translate, luego MyMemory y, sin red, devuelve la copia incluida con `fuente: copia-local`. No está en una pantalla: se demuestra por terminal y en tests.

---

## 3. Cómo funcionan las APIs

### Retrofit (lado Android)

Retrofit convierte una interfaz Kotlin en una implementación HTTP:

```kotlin
@GET("translate_a/single")
suspend fun traducir(
    @Query("client") client: String = "gtx",
    @Query("sl") sl: String = "tr",
    @Query("tl") tl: String = "es",
    @Query("dt") dt: String = "t",
    @Query("q") texto: String
): Response<JsonElement>
```

- `@GET`, `@Query` indican método y parámetros.
- `suspend` hace que la llamada no bloquee el hilo principal (coroutines).
- `Response<T>` permite leer `isSuccessful`, `code()` y `body()`.
- `GsonConverterFactory` transforma JSON ↔ data classes; las data class tienen `@Keep` para que R8 no las elimine en release.
- `ApiConfig` crea un `OkHttpClient` con timeouts de 10 s y dos clientes: `googleTranslateApi` y `myMemoryApi`. Las URLs son HTTPS puras.
- `RetrofitInstance` aparte apunta a JSONPlaceholder para los posts.

### API externa de traducción

`TraduccionRepositoryImpl` hace tres intentos en este orden:

1. **Google Translate:** `translate.googleapis.com/translate_a/single?client=gtx&sl=tr&tl=es&dt=t&q=...`. La respuesta es un arreglo anidado; el texto está en `datos[0][0][0]`. Se expone como `proveedor: google-translate`.
2. **MyMemory:** `api.mymemory.translated.net/get?q=...&langpair=tr|es`, leyendo `responseData.translatedText`. Se expone como `proveedor: mymemory`.
3. **Sin red:** `VocabularioTransporte.buscar(turco)` devuelve la copia incluida; se marca `fuente: copia-local` y un `aviso`.

Todos los caminos devuelven `Result.success`: una traducción fallida nunca rompe la app. Es un endpoint público no oficial, por eso existe el respaldo.

### API pública de posts

`ApiService.getPosts()` → `GET https://jsonplaceholder.typicode.com/posts`. Es una API de demostración, sin autenticación. Si falla, `PostRepository` devuelve un `Result.failure` y la pantalla muestra el error.

### Permisos

El manifiesto solo declara `INTERNET` y `VIBRATE`. Se eliminaron `ACCESS_LOCAL_NETWORK` y `network_security_config.xml` porque ya no hay HTTP claro ni direcciones `10.0.2.2`.

---

## 4. Repositorios y fuentes de datos

Cada repositorio tiene una **interfaz** y una **implementación**:

- `AuthRepository` / `AuthRepositoryImpl`
- `ContenidoRepository` / `ContenidoRepositoryImpl`
- `TraduccionRepository` / `TraduccionRepositoryImpl`
- `PostRepository` / `PostRepositoryImpl`

¿Por qué una interfaz? Para que el ViewModel reciba un objeto inyectable y las pruebas puedan pasar un fake/mock sin red.

Los repositorios ya no siguen un patrón "remoto primero, local de respaldo" para el contenido:

```
Auth:        DataStore → Result<String>
Contenido:   VocabularioTransporte → DataStore → Result<PalabrasResultado>
Traducción:  Google → MyMemory → copia incluida → Result<TraduccionResponse>
Posts:       JSONPlaceholder → Result<List<Post>>
```

En Kotlin se usa `Result<T>` con `onSuccess`, `onFailure`, `getOrThrow()` y `getOrNull()`.

---

## 5. Estado en Compose

- `MutableStateFlow<T>` privado + `StateFlow<T>` público con `asStateFlow()`.
- `collectAsState()` convierte el `StateFlow` en estado de Compose y provoca recomposición.
- `update { it.copy(...) }` actualiza de forma atómica e inmutable.
- `viewModelScope.launch` cancela coroutines automáticamente al destruir el ViewModel.
- `TarjetasUiState` tiene `palabras`, `origen`, `cargando`, `indiceActual` y `mostrarEspanol`. Por eso la pantalla puede mostrar "Cargando...", el origen de los datos y la etiqueta correcta.

---

## 6. Recursos nativos

| Recurso | Código | Concepto clave |
|---|---|---|
| `TextToSpeech` | `TarjetasScreen`, `MemoriaScreen` | Constructor asíncrono con callback `SUCCESS`; `speak()`; liberar con `shutdown()` en `DisposableEffect`. |
| `Vibrator`/`VibratorManager` | `MemoriaScreen` | API 31+ usa `VibratorManager`; antes, `Vibrator`; `VibrationEffect.createWaveform(patron, -1)`. Permiso `VIBRATE`. |
| `LaunchedEffect` | `MemoriaScreen` | Coroutine ligada a la composición: temporizador, vibración, snackbar. |
| `DisposableEffect` | pantallas con TTS | Limpieza al salir: `stop()` + `shutdown()` para evitar fugas. |

---

## 7. Formularios y navegación

- `FormularioViewModel` valida nombre, correo con `Patterns.EMAIL_ADDRESS`, contraseña ≥ 8, confirmación y términos.
- `LoginViewModel` valida correo y contraseña no vacía.
- Los errores viven en `FormularioErrores`/`LoginErrores` dentro del `UiState`; la UI los muestra con `isError` y `supportingText`, y se limpian al escribir de nuevo.
- `AppNavigation` usa rutas string y callbacks (`onLoginClick`, `onTarjetasClick`...). Las pantallas no conocen `NavController`; eso las hace reutilizables y testeables.
- `popUpTo("inicio") { inclusive = true }` evita que el botón "atrás" vuelva al login después de entrar.

---

## 8. DataStore

`JaquiDataStore.kt` usa `preferencesDataStore(name = "jaqui_preferencias")`, una sola instancia a nivel de archivo. Tres claves:

- `usuarios`: String JSON con todos los usuarios (porque las claves de DataStore deben conocerse en tiempo de compilación).
- `indice_tarjeta`: Int.
- `palabras_cache`: String JSON con el vocabulario incluido.

Lectura reactiva con `data.map {}`, lectura puntual con `first()`, escritura atómica con `edit {}`. Ventaja sobre SharedPreferences: asíncrono, no bloquea el hilo principal y usa Flows.

---

## 9. Pruebas unitarias

| Clase | Casos | Qué demuestra |
|---|---|---|
| `QuizViewModelTest` | 6 | aciertos, errores, segunda respuesta ignorada, avance, reinicio, final |
| `MemoriaViewModelTest` | 4 | 20 cartas, pares, bloqueo y victoria |
| `AuthRepositoryTest` | 4 | registro local, duplicado, credenciales inválidas, login local |
| `ContenidoRepositoryTest` | 4 | catálogo incluido, caché de DataStore, traducción api-externa, copia local |
| `PostViewModelTest` | 1 | ViewModel recibe posts de un repositorio simulado |
| `ExampleUnitTest` | 1 | prueba base |

**Total: 20 pruebas, 0 fallos** con `.\gradlew.bat test`.

Herramientas:

- **JUnit 5**: anotación `@Test` y `Assertions`. `ExampleUnitTest` es JUnit 4 y corre gracias al motor Vintage.
- **Kotest**: `shouldBe` para aserciones más legibles.
- **MockK**: `mockk<T>()`, `coEvery`/`coVerify` para funciones `suspend`.
- **kotlinx-coroutines-test**: `StandardTestDispatcher`, `Dispatchers.setMain`, `runTest`, `advanceUntilIdle` para controlar el `delay(900)` del memorice sin esperar 900 ms reales.

Las pruebas se guardan en `app/build/test-results/testDebugUnitTest/*.xml`.

---

## 10. APK firmado

1. `keytool -genkeypair` crea `release/jaqui-release.jks`.
2. `keystore.properties` guarda ruta y contraseñas (ignorado por Git).
3. `app/build.gradle.kts` lee ese archivo y define `signingConfigs { create("release") { ... } }`.
4. `buildTypes.release.signingConfig = signingConfigs.getByName("release")`.
5. `.\gradlew.bat assembleRelease` genera `app-release.apk` con R8 en modo estándar (sin `packageScope`, que causaba `IllegalAccessError` en el arranque).
6. `apksigner verify --print-certs` confirma el certificado `CN=Jaqui...` con SHA-256 `3eb648a7...f83b`.

---

## 11. Herramientas que conviene saber nombrar

| Herramienta | Para qué |
|---|---|
| Kotlin, Jetpack Compose, Material 3 | UI declarativa y tema |
| Gradle + AGP + wrapper | build, test, firma |
| Coroutines + Flow + StateFlow | asincronía y estado |
| Retrofit + Gson + OkHttp | consumo HTTP de APIs externas |
| DataStore Preferences | persistencia local |
| JSON (org.json) | guardar usuarios y caché en una sola clave |
| Google Translate / MyMemory / JSONPlaceholder | APIs externas |
| JUnit 5, Kotest, MockK, coroutines-test | pruebas |
| `keytool` / `apksigner` | generar y verificar firma |

---

## 12. Cómo contarlo en 3 minutos (hilo conductor)

> "Tenemos una app para aprender turco que nace de una necesidad real: práctica corta, sin internet y con pronunciación. La Experiencia 2 la resolvimos con Compose, Material 3, formularios validados, navegación, ViewModels y DataStore. En la Experiencia 3 añadimos recursos nativos —TTS y vibración—, un catálogo de 15 palabras incluido, traducción y posts desde APIs externas reales, pruebas unitarias de la lógica de negocio y un APK firmado. Según la indicación del docente no hay servidores propios: por eso el contenido es local y la demo arranca sin terminales. Si no hay red, la app sigue siendo útil; solo la traducción cae a la copia incluida."

---

## 13. Limitaciones que conviene decir antes de que pregunten

- El catálogo de vocabulario es fijo (15 palabras incluidas en la app).
- Las contraseñas de DataStore se guardan en texto plano porque es una demo académica; en producción se usaría hash con sal y HTTPS.
- La API de Google Translate es un endpoint público no oficial; por eso existe el respaldo MyMemory y la copia local.
- No hay sincronización entre dispositivos ni backend: cada instalación conserva sus propios datos.
- Los posts y la traducción online necesitan internet; el resto de la app funciona sin él.
- La presentación PPT debe estar actualizada con nombres, roles y la matriz EFT.
