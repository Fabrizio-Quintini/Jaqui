# Guion de defensa individual — Jaqui

## 1. Presentación (1 min)

> "Jaqui es una app Android para practicar turco desde cero. Detectamos que una persona que empieza necesita repetir vocabulario en sesiones cortas, escuchar la pronunciación y recibir retroalimentación inmediata, incluso sin internet. Por eso construimos tres juegos —tarjetas, quiz y memorice— con voz y vibración del sistema, persistencia local y dos microservicios propios para autenticación y contenidos."

## 2. Demo en vivo (4-5 min)

Orden sugerido:

1. **Inicio:** pantalla de bienvenida → "Jugar como invitado".
2. **Tarjetas:** tocar la tarjeta (animación 3D), botones 🔊 Turco y 🔊 Español. Mostrar la etiqueta **"Origen de datos: microservicio contenido-service"**.
3. **Conversión:** apagar temporalmente `contenido-service` y recargar tarjetas → la etiqueta cambia a **"caché DataStore"** o **"vocabulario local"**. Esto demuestra fallback.
4. **Quiz:** responder bien y mal; mostrar puntuación, mensaje y botón de reinicio.
5. **Memorice:** emparejar, mostrar vibración al acierto/error, cronómetro y snackbar.
6. **Microservicios (demo):** mostrar `/health` de `auth-service` y `contenido-service`, y `Kitap → Libro`, `fuente: api-externa`, `proveedor: google-translate`.
7. **Formularios:** registro con validaciones y login; si los servicios están activos, el login se valida en `auth-service`.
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
| ¿Para qué el `network_security_config`? | Permite HTTP claro solo contra las IPs locales de desarrollo. |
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
- `backend/README.md` y dos terminales con los servicios corriendo.
- `app/build/outputs/apk/release/app-release.apk` y la salida de `apksigner`.
- Salida de `.\gradlew.bat test` (20/20).
- Este archivo y las guías de `docs/`.
