# Jaqui — Aprende turco jugando

Aplicación móvil Android nativa (Kotlin + Jetpack Compose) que resuelve una problemática real/simulada: **la dificultad de practicar vocabulario turco de forma breve, guiada y sin depender de internet**, mediante tarjetas, un cuestionario y un memorice con pronunciación y retroalimentación háptica.

Documentación para la defensa individual del Examen Final Transversal (EFT).

---

## 1. Contexto y alcance

- **Público objetivo:** estudiantes hispanohablantes que inician en turco y necesitan práctica corta y repetible.
- **Problemática:** las apps de vocabulario suelen depender de internet, no pronuncian las palabras ni entregan retroalimentación inmediata.
- **Hipótesis:** combinar juegos cortos, voz del sistema, vibración y persistencia local mejora la práctica autónoma.
- **Alcance:** una sola Activity, Compose + Material 3, `minSdk 24`, tres juegos, registro/login local y remoto, dos microservicios propios, consumo de API pública y APK firmado.
- **Fuera de alcance:** autenticación con tokens/JWT, sincronización multi-dispositivo, producción (las contraseñas del fallback local se guardan en texto plano; ver §10).

---

## 2. Arquitectura

```
View (Compose)
   │ eventos (onClick) / collectAsState()
   ▼
ViewModel (StateFlow + coroutines)
   ▼
Repositorios (interfaces + implementaciones)
   ├── AuthRepository ──────► auth-service :8080 ──► SQLite usuarios
   ├── ContenidoRepository ─► contenido-service :8081 ─► SQLite palabras
   │                                  └──► API externa (Google Translate / MyMemory)
   ├── PostRepository ──────► API pública JSONPlaceholder
   └── JaquiDataStore ──────► preferencias (usuarios, índice, caché de palabras)
```

- **Patrón:** MVVM. La pantalla solo dibuja el estado; el ViewModel contiene la lógica y el modelo persiste/consume datos.
- **Estado:** `MutableStateFlow` privado + `StateFlow` público con `asStateFlow()`; actualizaciones atómicas con `update { it.copy(...) }`.
- **Asincronía:** `viewModelScope.launch`, funciones `suspend`, `Flow` de DataStore.
- **Navegación:** `NavHost` con rutas `inicio`, `registro`, `login`, `menu`, `tarjetas`, `quiz`, `memoria`, `posts`.
- **Creación de ViewModels:** `JaquiViewModelFactory` crea `TarjetasViewModel` de forma explícita para evitar la reflexión rota en release (el constructor tiene un parámetro opcional).

### Estructura principal

| Ruta | Contenido |
|---|---|
| `app/src/main/java/com/example/jaqui/ui/screens/` | Pantallas Compose |
| `.../viewmodel/` | `Login`, `Formulario`, `Tarjetas`, `Quiz`, `Memoria`, `Post`, `JaquiViewModelFactory` |
| `.../repository/` | Interfaces e implementaciones de repositorios |
| `.../data/remote/` | Retrofit, DTOs y `ApiConfig` |
| `.../data/local/` | `JaquiDataStore` |
| `.../model/` | `UiState`, vocabulary y modelos |
| `backend/` | Los dos microservicios Node |
| `docs/` | Guías de estudio de las Experiencias 2 y 3 |
| `app/src/test/` | Pruebas unitarias locales |

---

## 3. Recursos nativos

| Recurso | Dónde | Uso |
|---|---|---|
| `TextToSpeech` | `TarjetasScreen.kt`, `MemoriaScreen.kt` | Pronuncia turco/español; se libera con `shutdown()` en `DisposableEffect` |
| `Vibrator` / `VibratorManager` | `MemoriaScreen.kt` | Retroalimentación al acertar/fallar con `VibrationEffect` |
| `INTERNET`, `VIBRATE`, `ACCESS_LOCAL_NETWORK` | `AndroidManifest.xml` | Permisos necesarios; el último se solicita en runtime porque Android 17 (API 37) bloquea `10.0.2.2` sin él |
| `network_security_config.xml` | `res/xml/` | Permite HTTP claro solo hacia `10.0.2.2`, `127.0.0.1` y `localhost` |

---

## 4. Formularios, navegación y estado

- **Registro:** nombre, correo válido, contraseña ≥ 8, confirmación y términos (`FormularioViewModel` + `FormularioErrores`).
- **Login:** formato de correo y contraseña obligatoria (`LoginViewModel` + `LoginErrores`).
- Ambos formularios usan `OutlinedTextField(isError, supportingText)` y limpian el error al volver a escribir.
- Tras login/registro se usa `popUpTo("inicio") { inclusive = true }` para vaciar el back stack.
- El estado de los siete ViewModels sobrevive a rotaciones; el quiz fue migrado desde la UI al `QuizViewModel`.

---

## 5. Almacenamiento local (DataStore)

`JaquiDataStore` usa `preferencesDataStore(name = "jaqui_preferencias")` con tres claves:

| Clave | Tipo | Contenido |
|---|---|---|
| `usuarios` | String (JSON) | Mapa correo → `{nombre, password}` |
| `indice_tarjeta` | Int | Última tarjeta vista |
| `palabras_cache` | String (JSON) | Copia del vocabulario del microservicio |

DataStore es asíncrono (Flow + coroutines), hace escrituras atómicas y no bloquea el hilo principal. Es la fuente de respaldo cuando los servicios no están disponibles: la app sigue funcionando sin conexión.

---

## 6. Microservicios

Dos servicios Node independientes, sin dependencias externas (`node:http`, `fetch` y `node:sqlite` incluidos en Node 24):

| Servicio | Puerto | Responsabilidad | BD |
|---|---|---|---|
| `auth-service` | 8080 | `/health`, `/register`, `/login` | `backend/auth-service/data/auth.db` |
| `contenido-service` | 8081 | `/health`, `/palabras`, `/traduccion` | `backend/contenido-service/data/contenido.db` |

- `auth-service` guarda contraseñas con `scrypt` + sal.
- `contenido-service` sirve 15 palabras sembradas y, cuando se pide `forzar=1`, consulta la API externa y actualiza su BD.
- La app usa dos clientes Retrofit definidos en `ApiConfig.kt` (`authApi` y `contenidoApi`) con timeouts de 10 s y caída controlada al fallback local.

### Ejecutar los servicios

```powershell
node backend/auth-service/server.js
node backend/contenido-service/server.js
```

Desde el emulador la app usa `http://10.0.2.2:8080/` y `http://10.0.2.2:8081/`. Como el proyecto apunta a API 37, el manifiesto declara `ACCESS_LOCAL_NETWORK` y `MainActivity` lo pide en runtime; sin ese permiso el sistema bloquea la conexión TCP y las tarjetas caen al modo guardado. En un dispositivo físico, cambiar esas constantes en `ApiConfig.kt` por la IP de la PC.

**Demo por terminal** (no hay pantalla de diagnóstico):

```powershell
Invoke-RestMethod http://localhost:8080/health
Invoke-RestMethod http://localhost:8081/health
Invoke-RestMethod http://localhost:8081/palabras
Invoke-RestMethod "http://localhost:8081/traduccion?turco=Kitap&forzar=1"
Invoke-RestMethod -Uri http://localhost:8080/login -Method Post -ContentType 'application/json' -Body '{"correo":"prueba@correo.com","password":"Clave123"}'
```

En la app se ve el resultado en la etiqueta de las tarjetas: **Contenido en línea** con servicios activos y **Contenido guardado (sin conexión)** al detener `contenido-service`.

---

## 7. APIs externas

1. **JSONPlaceholder** (`https://jsonplaceholder.typicode.com/posts`): API pública de demostración consumida mediante `PostRepository`/`PostViewModel` y mostrada en la pantalla "Ver posts (API pública)".
2. **Traducción turco → español**: el microservicio de contenidos llama a Google Translate (`translate.googleapis.com`) con MyMemory como respaldo. La app consume el microservicio, no la API directamente; así se oculta la URL externa y se puede cachear.

---

## 8. Pruebas unitarias

`app/src/test/java/com/example/jaqui/`:

| Archivo | Casos |
|---|---|
| `QuizViewModelTest` | acierto/error, segunda respuesta ignorada, avance, reinicio y fin del quiz |
| `MemoriaViewModelTest` | 20 cartas/10 pares, aciertos, bloqueo tras fallo y victoria |
| `AuthRepositoryTest` | registro remoto, correo duplicado, credenciales inválidas y fallback local |
| `ContenidoRepositoryTest` | palabras desde microservicio, caché sin red, traducción y error de traducción sin conexión |
| `PostViewModelTest` | ViewModel recibe los posts del repositorio simulado |
| `ExampleUnitTest` | prueba base del template |

Stack: JUnit 5 + Vintage, Kotest assertions, MockK y `kotlinx-coroutines-test` con `StandardTestDispatcher`.

```powershell
.\gradlew.bat test
```

Resultado verificado en este entorno: **20 pruebas, 0 fallos**.

---

## 9. Compilación y APK firmado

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

## 10. Matriz de cumplimiento EFT

| Criterio | Evidencia |
|---|---|
| Diseño visual Material 3 | `ui/theme/Theme.kt`, `MainActivity.kt` (edge-to-edge), pantallas con componentes M3 |
| Formularios validados | `FormularioViewModel.kt`, `LoginViewModel.kt`, `*Errores.kt` |
| Navegación fluida | `navigation/AppNavigation.kt` (8 rutas, `popUpTo`) |
| Gestión de estado | `StateFlow` en los 7 ViewModels + `collectAsState()` |
| Almacenamiento local | `data/local/JaquiDataStore.kt` (3 claves JSON/Int) |
| Consumo de APIs externas | `data/remote/ApiService.kt`, JSONPlaceholder y traducción desde microservicio |
| Conexión con microservicios | `backend/`, `ApiConfig.kt`, `AuthRepository`, `ContenidoRepository`, demo por terminal y etiqueta de tarjetas; `ACCESS_LOCAL_NETWORK` solicitado en runtime |
| Pruebas unitarias | 6 clases de test, 20 casos, `.\gradlew.bat test` |
| APK firmado | `app-release.apk` + certificado verificado con `apksigner` |
| Documentación técnica | Este `README.md`, `backend/README.md` y `docs/` |

## 11. Limitaciones y temas para la defensa

- El fallback local guarda contraseñas en texto plano porque es una demo académica; en producción se usaría hash con sal en el cliente/servidor y HTTPS.
- El microservicio de autenticación no emite tokens; demuestra separación de responsabilidades, no seguridad completa.
- El tráfico claro (`http://`) se limita a IPs locales de desarrollo mediante `network_security_config.xml`.
- Android 17 exige `ACCESS_LOCAL_NETWORK` para llegar a `10.0.2.2`; si el usuario lo rechaza, las tarjetas siguen funcionando con DataStore.
- La API de Google Translate usada es un endpoint público no oficial; se incluye MyMemory como respaldo y se documenta el proveedor en la respuesta.
- La presentación `Presentacion_Jaqui.pptx` debe ser completada manualmente con nombres/roles individuales; el guion de defensa está en `docs/defensa.md`.

---

## 12. Comandos rápidos

```powershell
node backend/auth-service/server.js
node backend/contenido-service/server.js
.\gradlew.bat test
.\gradlew.bat assembleRelease
Invoke-RestMethod http://localhost:8081/palabras
Invoke-RestMethod "http://localhost:8081/traduccion?turco=Kitap&forzar=1"
```
