# Guion PPT — Jaqui (Pauta Final)

Guion para `Presentacion_Jaqui.pptx`. Enfocado en la pauta solicitada. **No hay microservicios propios ni Trello**: se presenta la arquitectura real del proyecto (Compose + MVVM + DataStore local + APIs externas) y evidencia GitHub.

## Datos clave
- **Rutas**: 10 (`inicio, registro, login, menu, tarjetas, quiz, memoria, pronunciacion, perfil, posts`).
- **Pruebas**: 43 pruebas, 9 clases, 0 fallos (`.\gradlew.bat test`).
- **APK**: firmado, verificado con `apksigner`.
- **Cambio en vivo (40%)**: agregar palabra al catálogo y validar impacto en modelo/repositorio/DataStore/UI/prueba.

---

## Slide 1 — Portada (15s)
**Decir:** “Soy Javi-EP y presento Jaqui, app Android nativa para practicar turco. Demostraré funcionamiento, arquitectura/datos, cambio en vivo, pruebas unitarias, APK firmado y mi participación técnica en GitHub.”

## Slide 2 — IE 3.1.1 Funcionamiento completo (12%, ~2 min)
**Objetivo:** demostrar app completa e interacción interfaz-capa de datos.
**Demo:** Inicio → Registro (error + éxito con diálogo “Gracias, {nombre}…”) → Login → Menú con botón perfil → Tarjetas → Quiz → Memoria → Pronunciación (micrófono/TTS) → Perfil (registrado/invitado) → Posts (API externa, carga/error/reintento).
**Decir:** “La UI en Compose observa `StateFlow` con `collectAsState()`. Los ViewModels gestionan estado/lógica; los repositorios acceden a DataStore o APIs externas. La navegación usa NavHost con 10 rutas y `popUpTo` tras autenticación.”

## Slide 3 — IE 3.1.2 Estructura, lógica, endpoints y persistencia (12%, ~1.5 min)
**Objetivo:** explicar arquitectura y datos (adaptado a la implementación real).
**Decir:**
- “Arquitectura MVVM: Screen → ViewModel → Repository → DataStore/Vocabulario/APIs externas.”
- “Entidades/modelos: `Usuario`, `SesionUsuario`, `Palabra`, `*UiState`.”
- “Persistencia local: `JaquiDataStore` guarda usuarios, índice de tarjeta, caché de palabras y sesión.”
- “Endpoints externos: JSONPlaceholder `/posts`, Google Translate y MyMemory con fallback local. No hay microservicios propios; la persistencia evaluada es local y las integraciones son APIs externas.”
**Evidencia:** `AppNavigation.kt`, `JaquiDataStore.kt`, `AuthRepository.kt`, `ContenidoRepository.kt`, `ApiConfig.kt`.

## Slide 4 — IE 3.1.3 Cambio en tiempo real (40%, ~3-4 min)
**Cambio elegido:** agregar `Palabra("🍞", "Ekmek", "Pan")`.

1. **Antes:** abrir Tarjetas, mostrar contador actual. Abrir `VocabularioTransporte.kt`.
2. **Código:** agregar la palabra. “Modifico la fuente de datos del catálogo”.
3. **Prueba:** actualizar `ContenidoRepositoryTest` (tamaño + assert Ekmek/Pan). Ejecutar:
   ```powershell
   .\gradlew.bat :app:testDebugUnitTest --tests "com.example.jaqui.ContenidoRepositoryTest"
   ```
4. **App:** ejecutar/recargar app, abrir Tarjetas, mostrar nueva tarjeta y contador.
5. **Cierre:** “El cambio impactó modelo, repositorio, caché DataStore, UI y prueba unitaria. Demuestra trazabilidad de la arquitectura”.

## Slide 5 — IE 3.2.1 Prueba unitaria (12%, ~1.5 min)
**Comando:**
```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "com.example.jaqui.PostViewModelTest"
# o total
.\gradlew.bat test
```
**Explicar `PostViewModelTest`:** propósito validar carga/ error; MockK simula repo; `StandardTestDispatcher` + `advanceUntilIdle()`; asserts sobre `PostUiState`. Resultado: 43 pruebas, 9 clases, 0 fallos.

## Slide 6 — IE 3.2.2 Aporte de pruebas (8%, ~1 min)
- **Seguridad:** Auth/Formulario/Login evitan duplicados, credenciales inválidas y datos inválidos.
- **Estabilidad:** Quiz/Memoria/Pronunciación evitan estados inválidos, doble respuesta, avance incorrecto.
- **Confiabilidad:** Contenido/Post prueban caché/fallback/errores; `gradlew test` detecta regresiones antes del APK.

## Slide 7 — IE 3.3.1 APK firmado (8%, ~1.5 min)
**Paso a paso:**
1. Generar keystore (`keytool`) → `release/jaqui-release.jks`.
2. `keystore.properties` con credenciales, fuera de Git.
3. `app/build.gradle.kts`: `signingConfigs.release`, `buildTypes.release` usa firma, `optimization.enable=true`.
4. Identidad: `applicationId`, `versionCode 1`, `versionName 1.0`, `minSdk 24`, `targetSdk 37`.
5. Generar: `.\gradlew.bat assembleRelease`.
6. Verificar: `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk`.
7. Publicación: proteger keystore, no subir secretos, incrementar versionCode/versionName.

**Evidencia:** DN `CN=Jaqui, OU=Duoc UC, L=Santiago, ST=RM, C=CL`; SHA-256 `3eb648a7da112302b19549323dfac26470bac1ea037274ab140a6728b99af83b`.

## Slide 8 — IE 3.3.2 Participación técnica GitHub (8%, ~1 min)
**Soy Javi-EP.** Evidencia: `git log --author="Javi" --oneline --shortstat`.
- `97fa746` — juego de pronunciación STT/TTS, permiso micrófono, ViewModel, tests.
- `e0e1290` — sesión DataStore, perfil MVP, diálogo registro, botón perfil/menú.
- `bfd4e31` — navegación volver y estados de carga/error/reintento en Posts.
(Trello no usado; evidencia en GitHub).

## Slide 9 — Cierre (20s)
“Demostré la app completa, la arquitectura/datos real, un cambio en vivo con impacto trazable, pruebas unitarias, APK firmado y mi participación en GitHub. Quedo atento a preguntas.”
