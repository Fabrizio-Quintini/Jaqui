# Guion de defensa individual — Jaqui

## 1. Presentación (1 min)

> "Jaqui es una app Android para practicar turco desde cero. Detectamos que una persona que empieza necesita repetir vocabulario en sesiones cortas, escuchar la pronunciación y recibir retroalimentación inmediata, incluso sin internet. Por eso construimos tres juegos —tarjetas, quiz y memorice— con voz y vibración del sistema, persistencia en DataStore y dos APIs externas reales para traducción y posts. No hay servidores propios: el vocabulario y los usuarios viven dentro del dispositivo."

## 2. Demo en vivo (4-5 min)

Orden sugerido:

1. **Inicio:** pantalla de bienvenida → "Jugar como invitado".
2. **Tarjetas:** tocar la tarjeta (animación 3D), botones 🔊 Turco y 🔊 Español. Mostrar la etiqueta **"Vocabulario incluido · funciona sin internet"** (15 palabras incluidas en la app y copiadas a DataStore).
3. **Modo sin conexión:** apagar el WiFi del emulador y volver a entrar a Tarjetas → las mismas 15 palabras siguen ahí. Volver a encender el WiFi. Esto reemplaza al antiguo apagado de servicios.
4. **Quiz:** responder bien y mal; mostrar puntuación, mensaje y botón de reinicio.
5. **Memorice:** emparejar, mostrar vibración al acierto/error, cronómetro y snackbar.
6. **Formularios:** registro con validaciones y login; ambos se guardan/validan contra DataStore (mostrar `JaquiDataStore.kt` con el JSON de usuarios).
7. **Posts:** pantalla de API pública JSONPlaceholder.
8. **APIs externas por terminal:** en PowerShell ejecutar `Invoke-RestMethod` a Google Translate y a JSONPlaceholder (ver §5). Recorrer luego `ApiConfig.kt`, `TraduccionRepository.kt` y `ContenidoRepository.kt` en el IDE.
9. **Evidencias:** ejecutar `.\gradlew.bat test` (20 pruebas) y mostrar `apksigner verify --print-certs`.

## 3. Mapa rápido de preguntas del profesor

| Pregunta | Respuesta corta |
|---|---|
| ¿Por qué MVVM? | La UI solo dibuja; el ViewModel conserva el estado al girar y permite testear la lógica sin Android. |
| ¿Qué es un StateFlow? | Un flow con valor actual; se expone como solo lectura y Compose lo observa con `collectAsState()`. |
| ¿Por qué DataStore y no SharedPreferences? | Asíncrono con coroutines/Flow, escrituras atómicas y no bloquea el hilo principal. |
| ¿De dónde salen las palabras? | De `VocabularioTransporte.kt`, 15 palabras incluidas en el APK; se guarda una copia en DataStore. No hay servidor. |
| ¿Qué pasa sin internet? | Todo lo esencial funciona: catálogo, juegos y login. Solo faltan posts y traducción online, que caen a la copia local. |
| ¿Cómo funciona la traducción? | `TraduccionRepository` llama a Google Translate, usa MyMemory como respaldo y, si no hay red, devuelve `fuente: copia-local`. |
| ¿Por qué no hay microservicios? | Indicación del docente: el proyecto debía funcionar sin servidores propios. Quitamos `backend/` y las rutas a `10.0.2.2`. |
| ¿Cómo se autentica? | `AuthRepository` valida contra DataStore: correo duplicado al registrar y credenciales al entrar. |
| ¿Qué APIs externas quedan? | JSONPlaceholder (posts) y Google/MyMemory (traducción), ambas HTTPS y llamadas directamente desde la app. |
| ¿Por qué una factory para `TarjetasViewModel`? | El constructor tiene un parámetro opcional, así que la factory por defecto no encuentra el constructor `(Application)` por reflexión y la app cerraba en release; `JaquiViewModelFactory` lo crea explícitamente. |
| ¿Qué recursos nativos usan? | `TextToSpeech` y `Vibrator`/`VibratorManager`. TTS se libera con `shutdown()` en `DisposableEffect`. |
| ¿Cómo se firma el APK? | `keystore.properties` + `signingConfigs.release` en Gradle; se compila con `assembleRelease` y se verifica con `apksigner`. |
| ¿Por qué contraseñas en texto plano en DataStore? | Es una demo académica; en producción se usaría hash con sal y HTTPS. |

## 4. Aporte individual (completar antes de exponer)

Cada estudiante debe llenar su fila y poder explicar el código correspondiente:

| Estudiante | Módulos que implementó | Archivos clave | Qué pregunta se le puede asignar |
|---|---|---|---|
| ____________ | ______________________ | ______________ | ________________________________ |
| ____________ | ______________________ | ______________ | ________________________________ |

> Aunque cada persona defiende su aporte, debe poder responder cualquier pregunta del proyecto: la nota es individual.

## 5. Comandos de las APIs externas

```powershell
Invoke-RestMethod "https://translate.googleapis.com/translate_a/single?client=gtx&sl=tr&tl=es&dt=t&q=Kitap"
Invoke-RestMethod "https://api.mymemory.translated.net/get?q=Kitap&langpair=tr%7Ces"
Invoke-RestMethod https://jsonplaceholder.typicode.com/posts/1
```

> `%7C` es el carácter `|` codificado para el parámetro `langpair`.

## 6. Evidencias que deben estar abiertas al defender

- `README.md` (matriz EFT, con el criterio **Persistencia local y APIs externas**).
- Emulador con el APK release instalado y el WiFi a mano para el modo sin conexión.
- Terminal con los tres comandos de la sección 5.
- `app/build/outputs/apk/release/app-release.apk` y la salida de `apksigner`.
- Salida de `.\gradlew.bat test` (20/20).
- Este archivo y las guías de `docs/`.
