# Guía de entendimiento técnico — Jaqui

Esta guía explica **qué código se integró, dónde está, cómo funcionan las APIs, cómo se prueba y cómo se defiende**. complementa el [`README.md`](../README.md) y el [`defensa.md`](defensa.md).

---

## 1. Mapa de dónde está cada cosa

```
Jaqui/
├─ app/src/main/java/com/example/jaqui/
│  ├─ MainActivity.kt                  → Activity única, permiso de red local, tema + Scaffold
│  ├─ navigation/AppNavigation.kt      → NavHost con 8 rutas
│  ├─ ui/screens/                      → Traductor, Login, Formulario, Menu,
│  │                                     Tarjetas, Quiz, Memoria, Post
│  ├─ viewmodel/                       → lógica + StateFlow (7 ViewModels) + JaquiViewModelFactory
│  ├─ repository/                      → interfaces + implementaciones
│  ├─ data/remote/
│  │   ├─ ApiConfig.kt                 → URLs, OkHttp, Retrofit
│  │   ├─ ApiService.kt                → JSONPlaceholder
│  │   ├─ AuthApiService.kt            → auth-service
│  │   ├─ ContenidoApiService.kt       → contenido-service
│  │   └─ dto/ApiDtos.kt               → clases que mapean JSON
│  ├─ data/local/JaquiDataStore.kt     → persistencia local
│  ├─ data/model/Post.kt
│  └─ model/                           → UiState, Palabra, vocabularios
├─ app/src/test/java/com/example/jaqui/ → 6 clases de pruebas
├─ app/src/main/res/xml/network_security_config.xml
├─ backend/
│  ├─ auth-service/server.js           → microservicio :8080
│  ├─ contenido-service/server.js      → microservicio :8081
│  ├─ shared/db.js                     → apertura de SQLite
│  ├─ shared/http.js                   → respuestas JSON + CORS
│  └─ README.md
├─ docs/                               → esta guía, guías de estudio y guion de defensa
├─ README.md                           → documentación técnica principal
└─ release/ + keystore.properties      → firma (excluidos de Git)
```

---

## 2. Flujo completo de la app

1. `MainActivity` llama a `setContent { JaquiTheme { Scaffold { AppNavigation() } } }`.
2. `AppNavigation` define un `NavHost`. La ruta inicial es `inicio` → `TraductorScreen`.
3. Desde inicio puedes entrar como invitado, registrarte o iniciar sesión.
4. **Registro:** `FormularioScreen` → `FormularioViewModel.validarFormulario()` → `AuthRepository.registrar()` → Retrofit `POST /register` al `auth-service` → guarda en SQLite con `scrypt` → guarda copia en DataStore → callback `onRegistroExitoso` → navega a `menu`.
5. **Login:** igual pero `POST /login`. Si el servicio responde `401` → error. Si no hay red → `verificarCredenciales()` local en DataStore.
6. **Menú:** botones para tarjetas, quiz, memoria y posts. No hay pantalla de diagnóstico de microservicios.
7. **Tarjetas:** `JaquiViewModelFactory` crea `TarjetasViewModel`; pide palabras a `ContenidoRepository` → `GET /palabras` al `contenido-service` → SQLite → JSON → DTOs → `Palabra` → `StateFlow` → pantalla. Muestra **Contenido en línea**; si falla, usa caché de DataStore y muestra **Contenido guardado (sin conexión)**.
8. **Quiz:** usa el vocabulario local del paquete `model/`; genera 3 opciones, controla puntaje, mensaje, avance y reinicio. La conexión con microservicios se demuestra en tarjetas y autenticación, y por terminal.
9. **Memoria:** 20 cartas mezcladas, 10 pares, aciertos, bloqueo de 900 ms tras un fallo, cronómetro, vibración y TTS.
10. **Posts:** `PostViewModel` → `PostRepository` → `GET /posts` a JSONPlaceholder.
11. **Microservicios en demo:** se ejecutan desde PowerShell con `Invoke-RestMethod` contra `/health`, `/palabras`, `/traduccion` y `/login`; el código se recorre en `ApiConfig.kt`, `AuthRepository.kt` y `ContenidoRepository.kt`.

---

## 3. Cómo funcionan las APIs

### Retrofit (lado Android)

Retrofit convierte una interfaz Kotlin en una implementación HTTP:

```kotlin
@GET("palabras")
suspend fun getPalabras(): Response<List<PalabraRemote>>
```

- `@GET`, `@POST`, `@Body`, `@Query` indican método, ruta y parámetros.
- `suspend` hace que la llamada no bloquee el hilo principal (coroutines).
- `Response<T>` permite leer `isSuccessful`, `code()` y `body()`.
- `GsonConverterFactory` transforma JSON ↔ data classes. Las data class tienen `@Keep` para que R8 no las elimine en release.
- `ApiConfig` crea un `OkHttpClient` con timeouts de 10 s y caída controlada al fallback si el servicio está apagado.
- Las URLs base terminan en `/` y apuntan a `10.0.2.2` porque ese es el host visto desde el emulador. Android 17 (API 37) bloquea TCP hacia esa IP sin `ACCESS_LOCAL_NETWORK`, por eso `MainActivity` pide el permiso en runtime.

### Microservicios (lado backend)

No usamos Express ni frameworks: Node 24 trae `node:http`, `fetch` y `node:sqlite`.

- `shared/http.js`: escribe respuestas JSON, lee el body de peticiones POST y responde a `OPTIONS` (CORS).
- `shared/db.js`: abre un archivo SQLite y crea las tablas con `CREATE TABLE IF NOT EXISTS`.

**`auth-service` (`backend/auth-service/server.js`, puerto 8080):**

- `GET /health` → comprobación.
- `POST /register` → valida, hashea con `scrypt` + sal y guarda en `auth.db`.
- `POST /login` → compara con `timingSafeEqual`.

**`contenido-service` (`backend/contenido-service/server.js`, puerto 8081):**

- Siembra 15 palabras en `contenido.db`.
- `GET /palabras` → devuelve la lista.
- `GET /traduccion?turco=Kitap` → si existe en SQLite devuelve `fuente: "base de datos"`; con `forzar=1` llama a la API externa, actualiza la BD y devuelve `fuente: "api-externa"` y `proveedor`.
- Si fallan las APIs externas, devuelve la copia local con `fuente: "copia-local"` y un `aviso`.

### API externa de traducción

Dentro de `contenido-service`:

1. Intenta Google Translate: `translate.googleapis.com/translate_a/single?client=gtx&sl=tr&tl=es&dt=t&q=...`. La traducción está en `datos[0][0][0]`.
2. Si falla, usa MyMemory: `api.mymemory.translated.net/get?q=...&langpair=tr|es`, leyendo `responseData.translatedText`.
3. El proveedor usado se devuelve en el campo `proveedor` para poder demostrarlo por terminal con `Invoke-RestMethod "http://localhost:8081/traduccion?turco=Kitap&forzar=1"`.

`network_security_config.xml` permite HTTP claro solo hacia `10.0.2.2`, `127.0.0.1` y `localhost`. En un dispositivo físico hay que cambiar las URLs por la IP real de la PC.

---

## 4. Repositorios y fallback

Cada repositorio tiene una **interfaz** y una **implementación**:

- `AuthRepository` / `AuthRepositoryImpl`
- `ContenidoRepository` / `ContenidoRepositoryImpl`
- `PostsRepository` / `PostRepository`

¿Por qué una interfaz? Para que el ViewModel reciba un objeto inyectable y las pruebas puedan pasar un fake/mock sin red.

El patrón de fallback es siempre el mismo:

```
try {
  llamada Retrofit al microservicio
  si éxito → Result.success(datos)
  si falla → leer DataStore / vocabulario local → Result.success(datos locales)
} catch { ... }
```

En Kotlin se usa `Result<T>` con `onSuccess`, `onFailure`, `getOrThrow()` y `getOrNull()`.

---

## 5. Estado en Compose

- `MutableStateFlow<T>` privado + `StateFlow<T>` público con `asStateFlow()`.
- `collectAsState()` convierte el `StateFlow` en estado de Compose y provoca recomposición.
- `update { it.copy(...) }` actualiza de forma atómica e inmutable.
- `viewModelScope.launch` cancela coroutines automáticamente al destruir el ViewModel.
- `TarjetasUiState` tiene `palabras`, `origen`, `cargando`, `indiceActual` y `mostrarEspanol`. Por eso la pantalla puede mostrar "Cargando..." y luego el origen real de los datos.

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
- `palabras_cache`: String JSON con el vocabulario del microservicio.

Lectura reactiva con `data.map {}`, lectura puntual con `first()`, escritura atómica con `edit {}`. Ventaja sobre SharedPreferences: asíncrono, no bloquea el hilo principal y usa Flows.

---

## 9. Pruebas unitarias

| Clase | Casos | Qué demuestra |
|---|---|---|
| `QuizViewModelTest` | 6 | aciertos, errores, segunda respuesta ignorada, avance, reinicio, final |
| `MemoriaViewModelTest` | 4 | 20 cartas, pares, bloqueo y victoria |
| `AuthRepositoryTest` | 4 | registro remoto, duplicado, credenciales inválidas, fallback |
| `ContenidoRepositoryTest` | 4 | palabras desde microservicio, caché, traducción, error sin conexión |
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
| Retrofit + Gson + OkHttp | consumo HTTP |
| DataStore Preferences | persistencia local |
| Node 24, `node:http`, `node:sqlite` | microservicios y BD |
| Google Translate / MyMemory | API externa |
| JUnit 5, Kotest, MockK, coroutines-test | pruebas |
| `keytool` / `apksigner` | generar y verificar firma |

---

## 12. Cómo contarlo en 3 minutos (hilo conductor)

> "Tenemos una app para aprender turco que nace de una necesidad real: práctica corta, sin internet y con pronunciación. La Experiencia 2 la resolvimos con Compose, Material 3, formularios validados, navegación, ViewModels y DataStore. En la Experiencia 3 añadimos recursos nativos —TTS y vibración—, dos microservicios propios —autenticación y contenidos—, una API externa de traducción, pruebas unitarias de la lógica de negocio y un APK firmado. Todo funciona con fallback: si los servicios no responden, la app usa la caché local y sigue siendo útil."

---

## 13. Limitaciones que conviene decir antes de que pregunten

- El quiz usa vocabulario local; la conexión con microservicios se demuestra en tarjetas, auth y por terminal.
- El fallback local guarda contraseñas en texto plano; el microservicio ya usa `scrypt` + sal.
- El endpoint de Google Translate es público no oficial; por eso existe el respaldo MyMemory.
- `10.0.2.2` funciona en emulador; en dispositivo físico se cambia la IP. Con API 37 hay que conceder `ACCESS_LOCAL_NETWORK`; si se rechaza, las tarjetas funcionan con DataStore.
- La presentación PPT debe estar actualizada con nombres, roles y la matriz EFT.
