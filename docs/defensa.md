# Guion de defensa individual — Jaqui

## 1. Presentación (1 min)

> "Jaqui es una app Android para practicar turco desde cero. Detectamos que una persona que empieza necesita repetir vocabulario en sesiones cortas, escuchar la pronunciación y recibir retroalimentación inmediata, incluso sin internet. Por eso construimos tres juegos —tarjetas, quiz y memorice— con voz y vibración del sistema, persistencia local y dos microservicios propios para autenticación y contenidos."

## 2. Demo en vivo (4-5 min)

Orden sugerido:

1. **Inicio:** pantalla de bienvenida → "Jugar como invitado".
2. **Tarjetas:** tocar la tarjeta (animación 3D), botones 🔊 Turco y 🔊 Español. Mostrar la etiqueta **"Contenido en línea"** (15 palabras vienen de `contenido-service`).
3. **Conversión:** apagar temporalmente `contenido-service` y volver a entrar a tarjetas → la etiqueta cambia a **"Contenido guardado (sin conexión)"** y se siguen mostrando las 15 palabras desde DataStore. Esto demuestra fallback.
4. **Quiz:** responder bien y mal; mostrar puntuación, mensaje y botón de reinicio.
5. **Memorice:** emparejar, mostrar vibración al acierto/error, cronómetro y snackbar.
6. **Microservicios por terminal:** en PowerShell ejecutar `Invoke-RestMethod http://localhost:8081/palabras` (15 palabras desde SQLite) e `Invoke-RestMethod "http://localhost:8081/traduccion?turco=Kitap&forzar=1"` (`fuente: api-externa`, `proveedor: google-translate` o `mymemory`). Mostrar también `/health` de ambos servicios. Recorrer luego `ApiConfig.kt`, `AuthRepository.kt` y `ContenidoRepository.kt` en el IDE.
7. **Formularios:** registro con validaciones y login; el registro crea un usuario en la SQLite de `auth-service` y el login se valida allí (demostrar con `Invoke-RestMethod -Uri http://localhost:8080/login -Method Post ...`).
8. **Posts:** pantalla de API pública JSONPlaceholder.
9. **Evidencias:** ejecutar `./gradlew test` (20 pruebas) y mostrar `apksigner verify --print-certs`.

## 3. Mapa rápido de preguntas del profesor

| Pregunta | Respuesta corta |
|---|---|
| ¿Por qué MVVM? | La UI solo dibuja; el ViewModel conserva el estado al girar y permite testear la lógica sin Android. |
| ¿Qué es un StateFlow? | Un flow con valor actual; se expone como solo lectura y Compose lo observa con `collectAsState()`. |
| ¿Por qué DataStore y no SharedPreferences? | Asíncrono con coroutines/Flow, escrituras atómicas y no bloquea el hilo principal. |
| ¿Cómo funciona el fallback? | El repositorio intenta el microservicio; si falla, lee la caché en DataStore y, si no hay caché, usa el vocabulario local. |
| ¿Dónde están los microservicios? | En `backend/`: `auth-service:8080` y `contenido-service:8081`, cada uno con su SQLite. |
| ¿Por qué `10.0.2.2`? | Es la IP con la que el emulador ve la máquina host; en un dispositivo físico se cambia por la IP de la red. |
| ¿Por qué pide permiso de red local? | El proyecto apunta a API 37 y Android bloquea TCP hacia `10.0.2.2` sin `ACCESS_LOCAL_NETWORK`. Se solicita en `MainActivity` y, si se rechaza, las tarjetas usan DataStore. |
| ¿Para qué el `network_security_config`? | Permite HTTP claro solo contra las IPs locales de desarrollo. |
| ¿Por qué una factory para `TarjetasViewModel`? | El constructor tiene un parámetro opcional, así que la factory por defecto no encuentra el constructor `(Application)` por reflexión y la app cerraba en release; `JaquiViewModelFactory` lo crea explícitamente. |
| ¿Qué recursos nativos usan? | `TextToSpeech` y `Vibrator`/`VibratorManager`. TTS se libera con `shutdown()` en `DisposableEffect`. |
| ¿Cómo se firma el APK? | `keystore.properties` + `signingConfigs.release` en Gradle; se compila con `assembleRelease` y se verifica con `apksigner`. |
| ¿Qué pasa si falla la API externa? | `contenido-service` usa MyMemory como respaldo; si ambas fallan, devuelve la copia local con `fuente: copia-local`. |
| ¿Por qué contraseñas en texto plano en DataStore? | Es una demo académica; en producción se usaría hash con sal y HTTPS. El microservicio ya usa `scrypt`. |

## 4. Aporte individual (completar antes de exponer)

Cada estudiante debe llenar su fila y poder explicar el código correspondiente:

| Estudiante | Módulos que implementó | Archivos clave | Qué pregunta se le puede asignar |
|---|---|---|---|
| ____________ | ______________________ | ______________ | ________________________________ |
| ____________ | ______________________ | ______________ | ________________________________ |

> Aunque cada persona defiende su aporte, debe poder responder cualquier pregunta del proyecto: la nota es individual.

## 5. Evidencias que deben estar abiertas al defender

- `README.md` (matriz EFT).
- `backend/README.md`, dos terminales con los servicios corriendo y una tercera con los comandos `Invoke-RestMethod`.
- `app/build/outputs/apk/release/app-release.apk` y la salida de `apksigner`.
- Salida de `.\gradlew.bat test` (20/20).
- Este archivo y las guías de `docs/`.
