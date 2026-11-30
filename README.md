# Jaqui — Aprende turco jugando

Aplicación móvil Android nativa (Kotlin + Jetpack Compose) que resuelve una problemática real/simulada: **la dificultad de practicar vocabulario turco de forma breve, guiada y sin depender de internet**, mediante tarjetas, un cuestionario y un memorice con pronunciación y retroalimentación háptica.

Documentación para la defensa individual del Examen Final Transversal (EFT).

---

## 1. Contexto y alcance

- **Público objetivo:** estudiantes hispanohablantes que inician en turco y necesitan práctica corta y repetible.
- **Problemática:** las apps de vocabulario suelen depender de internet, no pronuncian las palabras ni entregan retroalimentación inmediata.
- **Hipótesis:** combinar juegos cortos, voz del sistema, vibración y persistencia local mejora la práctica autónoma.
- **Alcance:** una sola Activity, Compose + Material 3, `minSdk 24`, cuatro juegos, registro/login local, catálogo de 16 palabras incluido, dos APIs externas (traducción y posts) y APK firmado.
- **Fuera de alcance:** backend propio, autenticación con tokens/JWT, sincronización multi-dispositivo y producción (las contraseñas de DataStore se guardan en texto plano; ver §11).

---

## 2. Arquitectura

```
View (Compose)
   │ eventos (onClick) / collectAsState()
   ▼
ViewModel (StateFlow + coroutines)
   ▼
Repositorios (interfaces + implementaciones)
   ├── AuthRepository ────────► JaquiDataStore (usuarios)
   ├── ContenidoRepository ──► VocabularioTransporte (16 palabras)
   │                           └──► JaquiDataStore (caché)
   ├── TraduccionRepository ─► Google Translate ─► MyMemory ─► copia local
   ├── PostRepository ───────► API pública JSONPlaceholder
   └── JaquiDataStore ───────► preferencias (usuarios, índice, caché)
```

- **Patrón:** MVVM. La pantalla solo dibuja el estado; el ViewModel contiene la lógica y el modelo persiste/consume datos.
- **Estado:** `MutableStateFlow` privado + `StateFlow` público con `asStateFlow()`; actualizaciones atómicas con `update { it.copy(...) }`.
- **Asincronía:** `viewModelScope.launch`, funciones `suspend`, `Flow` de DataStore.
- **Navegación:** `NavHost` con rutas `inicio`, `registro`, `login`, `menu`, `tarjetas`, `quiz`, `memoria`, `pronunciacion`, `posts`.
- **Creación de ViewModels:** `JaquiViewModelFactory` crea `TarjetasViewModel` de forma explícita para evitar la reflexión rota en release (el constructor tiene un parámetro opcional).

### Estructura principal

| Ruta | Contenido |
|---|---|
| `app/src/main/java/com/example/jaqui/ui/screens/` | Pantallas Compose |
| `.../viewmodel/` | `Login`, `Formulario`, `Tarjetas`, `Quiz`, `Memoria`, `Pronunciacion`, `Post`, `JaquiViewModelFactory` |
| `.../repository/` | `AuthRepository`, `ContenidoRepository`, `TraduccionRepository`, `PostRepository` |
| `.../data/remote/` | Retrofit para posts y traducción, DTOs y `ApiConfig` |
| `.../data/local/` | `JaquiDataStore` |
| `.../model/` | `UiState`, `VocabularioTransporte` y modelos |
| `docs/` (solo local, no versionado) | Guías de estudio, defensa y guiones de demo/presentación |
| `app/src/test/` | Pruebas unitarias locales |

---

## 3. Recursos nativos

| Recurso | Dónde | Uso |
|---|---|---|
| `TextToSpeech` | `TarjetasScreen.kt`, `MemoriaScreen.kt`, `PronunciacionScreen.kt` | Pronuncia turco/español; se libera con `shutdown()` en `DisposableEffect` |
| `SpeechRecognizer` | `PronunciacionScreen.kt` | Reconocimiento de voz en `tr-TR` para evaluar pronunciación |
| `Vibrator` / `VibratorManager` | `MemoriaScreen.kt` | Retroalimentación al acertar/fallar con `VibrationEffect` |
| `INTERNET`, `VIBRATE`, `RECORD_AUDIO` | `AndroidManifest.xml` | Red, vibración y micrófono (runtime permission para micrófono) |

---

## 4. Formularios, navegación y estado

- **Registro:** nombre, correo válido, contraseña ≥ 8, confirmación y términos (`FormularioViewModel` + `FormularioErrores`).
- **Login:** formato de correo y contraseña obligatoria (`LoginViewModel` + `LoginErrores`).
- Ambos formularios usan `OutlinedTextField(isError, supportingText)` y limpian el error al volver a escribir.
- Tras login/registro se usa `popUpTo("inicio") { inclusive = true }` para vaciar el back stack.
- El estado de los ViewModels sobrevive a rotaciones; el quiz fue migrado desde la UI al `QuizViewModel`.

---

## 5. Almacenamiento local (DataStore)

`JaquiDataStore` usa `preferencesDataStore(name = "jaqui_preferencias")` con tres claves:

| Clave | Tipo | Contenido |
|---|---|---|
| `usuarios` | String (JSON) | Mapa correo → `{nombre, password}` |
| `indice_tarjeta` | Int | Última tarjeta vista |
| `palabras_cache` | String (JSON) | Copia del vocabulario incluido |

DataStore es asíncrono (Flow + coroutines), hace escrituras atómicas y no bloquea el hilo principal. Es la fuente de usuarios y estado de la app: **funciona sin conexión y sin servidores propios**.

---

## 6. Fuentes de datos y modo sin conexión

### Vocabulario incluido

`model/VocabularioTransporte.kt` contiene las 16 palabras del vocabulario incluido:

`Araba/Auto`, `Otobüs/Autobús`, `Tren/Tren`, `Uçak/Avión`, `Bisiklet/Bicicleta`, `Gemi/Barco`, `Taksi/Taxi`, `Kitap/Libro`, `Elma/Manzana`, `Su/Agua`, `Kedi/Gato`, `Köpek/Perro`, `Anne/Madre`, `Baba/Padre`, `Ev/Casa` y `Güneş/Sol`.

Al entrar a Tarjetas, `ContenidoRepository` entrega ese catálogo y guarda una copia en DataStore. La pantalla muestra **"Vocabulario incluido · funciona sin internet"**. Si por algún motivo falla la escritura, se lee la copia guardada y se muestra **"Contenido guardado (sin conexión)"**.

### Autenticación

`AuthRepository` valida contra DataStore: correo duplicado al registrar, credenciales incorrectas al iniciar sesión. No hay red ni backend involucrado; las mismas validaciones de formulario siguen en los ViewModels.

### Traducción

`TraduccionRepository` intenta Google Translate, usa MyMemory como respaldo y, si no hay red, devuelve `fuente: copia-local` con el significado del catálogo incluido. La app nunca se cae por una traducción fallida.

---

## 7. Juego de pronunciación (Speech-to-Text)

`PronunciacionScreen` reutiliza el vocabulario incluido: muestra una palabra en turco, permite escuchar la referencia con TTS (`tr-TR`) y captura la voz del usuario con `android.speech.SpeechRecognizer`. El `PronunciacionViewModel` normaliza el texto reconocido y lo compara con el objetivo para dar feedback inmediato, puntaje y avance. `RECORD_AUDIO` se solicita en runtime; si el reconocimiento no está disponible, la pantalla informa el estado sin bloquear la app.

## 8. APIs externas

1. **JSONPlaceholder** (`https://jsonplaceholder.typicode.com/posts`): API pública de demostración consumida mediante `PostRepository`/`PostViewModel` y mostrada en la pantalla "Ver posts (API pública)".
2. **Traducción turco → español**: la app llama directamente a Google Translate (`https://translate.googleapis.com/translate_a/single`) con MyMemory (`https://api.mymemory.translated.net/get`) como respaldo. `ApiConfig.kt` define ambos clientes Retrofit con timeouts de 10 s.

**Demo por terminal** (sin servidores propios):

```powershell
Invoke-RestMethod "https://translate.googleapis.com/translate_a/single?client=gtx&sl=tr&tl=es&dt=t&q=Kitap"
Invoke-RestMethod "https://api.mymemory.translated.net/get?q=Kitap&langpair=tr%7Ces"
Invoke-RestMethod https://jsonplaceholder.typicode.com/posts/1
```

> Nota: el segundo comando usa `%7C` como `|` codificado; si la terminal no lo acepta, usar `langpair=tr|es` entre comillas dobles.

---

## 9. Pruebas unitarias

`app/src/test/java/com/example/jaqui/`:

| Archivo | Casos |
|---|---|
| `QuizViewModelTest` | acierto/error, segunda respuesta ignorada, avance, reinicio y fin del quiz |
| `MemoriaViewModelTest` | 20 cartas/10 pares, aciertos, bloqueo tras fallo y victoria |
| `PronunciacionViewModelTest` | acierto por voz, error, normalización y avance/reinicio |
| `AuthRepositoryTest` | registro local, correo duplicado, credenciales inválidas y login local |
| `ContenidoRepositoryTest` | catálogo incluido, caché de DataStore, traducción api-externa y copia local |
| `PostViewModelTest` | ViewModel recibe los posts y expone error de carga |
| `ExampleUnitTest` | prueba base del template |

Stack: JUnit 5 + Vintage, Kotest assertions, MockK y `kotlinx-coroutines-test` con `StandardTestDispatcher`.

```powershell
.\gradlew.bat test
```

Resultado verificado en este entorno: **20 pruebas, 0 fallos**.

---

## 10. Compilación y APK firmado

```powershell
.\gradlew.bat assembleDebug      # app\build\outputs\apk\debug\app-debug.apk
.\gradlew.bat assembleRelease    # app\build\outputs\apk\release\app-release.apk
```

La firma se configura en `app/build.gradle.kts` leyendo `keystore.properties` (archivo local, excluido con `.gitignore`). El keystore generado queda en `release/jaqui-release.jks` (también excluido). R8 se deja con la configuración estándar: un `packageScope` personalizado provocaba `IllegalAccessError` al iniciar en release.

Verificación:

```powershell
& "<AndroidSdk>\build-tools\<version>\apksigner.bat" verify --print-certs .\app\build\outputs\apk\release\app-release.apk
```

Certificado verificado:

- DN: `CN=Jaqui, OU=Duoc UC, L=Santiago, ST=RM, C=CL`
- SHA-256: `3eb648a7da112302b19549323dfac26470bac1ea037274ab140a6728b99af83b`
- SHA-1: `f16506a27544eb53ee33f6cd617956a06a15bbad`

---

## 11. Matriz de cumplimiento EFT

| Criterio | Evidencia |
|---|---|
| Diseño visual Material 3 | `ui/theme/Theme.kt`, `MainActivity.kt` (edge-to-edge), pantallas con componentes M3 |
| Formularios validados | `FormularioViewModel.kt`, `LoginViewModel.kt`, `*Errores.kt` |
| Navegación fluida | `navigation/AppNavigation.kt` (9 rutas, `popUpTo`) |
| Gestión de estado | `StateFlow` en los ViewModels + `collectAsState()` |
| Almacenamiento local | `data/local/JaquiDataStore.kt` (3 claves JSON/Int) y `VocabularioTransporte.kt` |
| Consumo de APIs externas | `data/remote/ApiService.kt` (JSONPlaceholder) y `TraduccionRepository.kt` (Google/MyMemory) |
| Persistencia local y APIs externas | Catálogo incluido + DataStore para usuarios/palabras + traducción y posts por HTTPS; sin backend propio |
| Pruebas unitarias | 6 clases de test, 20 casos, `.\gradlew.bat test` |
| APK firmado | `app-release.apk` + certificado verificado con `apksigner` |
| Documentación técnica | Este `README.md` (las guías y guiones de apoyo son material local, no incluido en el repositorio) |

> El criterio "Microservicios" de versiones anteriores fue reemplazado por **"Persistencia local y APIs externas"** según la indicación del docente: el proyecto no incluye servidores propios.

---

## 12. Limitaciones y temas para la defensa

- El catálogo de vocabulario es fijo (16 palabras incluidas en la app).
- Las contraseñas de DataStore se guardan en texto plano porque es una demo académica; en producción se usaría hash con sal y HTTPS.
- La API de Google Translate es un endpoint público no oficial; se incluye MyMemory como respaldo y `copia-local` como último recurso.
- No hay sincronización entre dispositivos ni backend: cada instalación conserva sus propios datos.
- La presentación y los guiones de demo/defensa son material de apoyo local (no incluido en el repositorio); deben completarse manualmente con nombres/roles individuales.

---

## 13. Comandos rápidos

```powershell
.\gradlew.bat test
.\gradlew.bat assembleRelease
Invoke-RestMethod "https://translate.googleapis.com/translate_a/single?client=gtx&sl=tr&tl=es&dt=t&q=Kitap"
Invoke-RestMethod https://jsonplaceholder.typicode.com/posts/1
```
