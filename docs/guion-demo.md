# Guion de demo — Jaqui (Pauta Final)

Duración objetivo: 8–10 min. Sin microservicios ni Trello. Enfocar en evidencia real.

## 0. Preparación
- [ ] Emulador encendido, app instalada.
- [ ] Abrir Android Studio en `C:\Users\saabm\StudioProjects\Jaqui`.
- [ ] Terminal lista con comandos:
  ```powershell
  .\gradlew.bat :app:testDebugUnitTest --tests "com.example.jaqui.ContenidoRepositoryTest"
  .\gradlew.bat :app:testDebugUnitTest --tests "com.example.jaqui.PostViewModelTest"
  .\gradlew.bat test
  .\gradlew.bat assembleRelease
  apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk
  git log --author="Javi" --oneline -5
  ```
- [ ] Archivos abiertos: `AppNavigation.kt`, `JaquiDataStore.kt`, `VocabularioTransporte.kt`, `ContenidoRepositoryTest.kt`, `PostViewModelTest.kt`, `app/build.gradle.kts`.
- [ ] Internet activo para Posts; micrófono disponible para Pronunciación.

## 1. IE 3.1.1 — Funcionamiento completo (12%)
**Demo:**
1. Inicio → Invitado/Login/Registro.
2. Registro: mostrar validación; registrar usuario; aparece diálogo **“¡Gracias, {nombre}, por registrarte!”**; Continuar.
3. Menú: mostrar saludo y botón perfil arriba.
4. Tarjetas: voltear, TTS, contador.
5. Quiz/Memoria: jugar breve.
6. Pronunciación: escuchar referencia, hablar, ver feedback.
7. Perfil: datos cuenta, estadísticas MVP, cerrar sesión.
8. Posts: carga API externa; mencionar error/reintento.
**Frase:** “La UI Compose observa StateFlow de los ViewModels; la lógica pasa por repositorios a DataStore o APIs externas”.

## 2. IE 3.1.2 — Estructura/lógica/persistencia (12%)
**Mostrar:** `JaquiDataStore.kt`, `AuthRepository.kt`, `ContenidoRepository.kt`, `ApiConfig.kt`.
**Frase:** “MVVM con persistencia local DataStore y APIs externas Retrofit. Modelos/UiState representan entidades y estado. Endpoints externos: JSONPlaceholder, Google Translate/MyMemory. No hay microservicios propios; muestro la arquitectura real implementada”.

## 3. IE 3.1.3 — Cambio en vivo (40%)
**Cambio:** `VocabularioTransporte.kt` agregar:
```kotlin
Palabra("🍞", "Ekmek", "Pan"),
```
**Prueba:** en `ContenidoRepositoryTest` ajustar a 17 y agregar assert de `Ekmek/Pan`. Ejecutar:
```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "com.example.jaqui.ContenidoRepositoryTest"
```
**App:** volver a Tarjetas, mostrar nueva tarjeta y contador.
**Frase:** “Un cambio en el modelo se propaga a repositorio, caché DataStore, UI y prueba. Impacto trazable y validado”.

## 4. IE 3.2.1 — Prueba unitaria (12%)
**Ejecutar:** `PostViewModelTest` o `.\gradlew.bat test`.
**Explicar:** propósito, MockK, dispatcher/corrutinas, asserts de estado, resultado verde. “43 pruebas, 9 clases, 0 fallos”.

## 5. IE 3.2.2 — Seguridad, estabilidad, confiabilidad (8%)
- **Seguridad:** Auth/Formulario/Login.
- **Estabilidad:** Quiz/Memoria/Pronunciación.
- **Confiabilidad:** Contenido/Post + regresión con `gradlew test`.

## 6. IE 3.3.1 — APK firmado (8%)
**Mostrar `app/build.gradle.kts` + comando:**
```powershell
apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk
```
**Paso a paso:** keystore, `keystore.properties`, signingConfig, buildType release, assembleRelease, apksigner, buenas prácticas de publicación.

## 7. IE 3.3.2 — Participación GitHub (8%)
```powershell
git log --author="Javi" --oneline -5
```
**Decir:** “Soy Javi-EP. Aportes: pronunciación STT, sesión/perfil/diálogo registro, navegación/estados posts y cambio de vocabulario. Evidencia en commits GitHub; no usamos Trello”.

## 8. Cierre
“Cubrí funcionamiento, arquitectura/datos, cambio en vivo, pruebas, APK firmado y participación técnica. Listo para preguntas.”

## Plan B
- Si falla compilación en vivo: mostrar diff + última ejecución verde.
- Si falla micrófono/internet: explicar manejo de error y probar otra función.
- Si preguntan por microservicios/BD/Trello: responder con transparencia, mostrando lo implementado realmente y la trazabilidad en GitHub.