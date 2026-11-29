# Guion de demostración en vivo — Jaqui

Objetivo: **5–6 minutos**, sin improvisar. Cada bloque tiene una frase de entrada, una acción concreta y una frase de salida.

> El PPT es un cartel, no un guion: no lo leas, usalo para marcar en qué sección estás.
>
> **Cambio respecto a versiones anteriores:** ya no hay servicios Node que arrancar. La demo empieza directo en el emulador.

---

## 0. Antes de que entre el profesor (2 min)

- [ ] Emulador `emulator-5554` encendido con el APK **release** instalado.
- [ ] Si antes instalaste el debug: `adb uninstall com.example.jaqui` (firmas distintas), luego instalar el release.
- [ ] Terminal con los tres comandos de APIs externas ya escritos.
- [ ] WiFi del emulador accesible desde el panel rápido (para el modo sin conexión).
- [ ] PPT abierto, README (sección 10) y salida de `.\gradlew.bat test` visibles.

### Emulador con el APK release

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb devices

# Solo si antes instalaste el debug: las firmas no coinciden
# & $adb uninstall com.example.jaqui

& $adb install .\app\build\outputs\apk\release\app-release.apk
```

Ya no se pide ningún permiso al abrir la app: solo `INTERNET` y `VIBRATE`, ambos automáticos.

**Frase de corte:** *"No hay nada que arrancar en una terminal: el vocabulario y los usuarios están dentro del APK y en DataStore."*

---

## 1. Apertura (30 s)

Decir sin leer:

> "Jaqui es una app para practicar turco en sesiones cortas, con pronunciación y retroalimentación, que funciona incluso sin internet. Está hecha en Kotlin con Compose, y los datos principales viven en el dispositivo: un catálogo incluido y DataStore. Las únicas llamadas de red son a APIs externas reales."

Pasás al emulador.

---

## 2. Demo de la app (3 min)

| Paso | Acción en el emulador | Qué decir |
|---|---|---|
| 1 | Abrir → **Jugar como invitado** | "Entramos como invitado; después muestro auth." |
| 2 | **Tarjetas de vocabulario** | "Fíjense en la etiqueta: **Vocabulario incluido · funciona sin internet**. Son las 15 palabras del catálogo, copiadas a DataStore." |
| 3 | Tocar la tarjeta; 🔊 Turco y 🔊 Español | "TextToSpeech del sistema, se libera al salir con `shutdown()`." |
| 4 | Volver y entrar de nuevo a Tarjetas | "El índice se conserva en DataStore." |
| 5 | **Cuestionario** → bien y mal | "Estado en `QuizViewModel`; puntaje y mensaje sobreviven a la rotación." |
| 6 | **Memorice** → emparejar | "20 cartas, 10 pares, bloqueo de 900 ms, vibración y cronómetro." |
| 7 | **Ver posts (API pública)** | "JSONPlaceholder: API externa real, consumida con Retrofit." |

**Frase de corte:** *"Hasta acá es la app; ahora muestro que funciona sin red."*

---

## 3. El momento clave: modo sin conexión (45 s)

1. Bajar el panel rápido del emulador y **apagar el WiFi**.
2. Volver al menú y entrar **otra vez** a Tarjetas.
3. Mostrar las mismas 15 palabras y la etiqueta **"Vocabulario incluido · funciona sin internet"** (o **"Contenido guardado (sin conexión)"** si se leyó la copia de DataStore).

> "No se cayó ni salió un error de red. El catálogo viene incluido y la copia en DataStore ya estaba guardada. Antes esto se demostraba apagando un microservicio; ahora no hay servicio que apagar."

4. Volver a **encender el WiFi**.

**Frase de corte:** *"Con red o sin red, la pantalla y los datos son los mismos. Eso es lo que pedía la consigna."*

Si sobra tiempo, entrar a Login sin red y mostrar que también funciona: usuarios y validación son locales.

---

## 4. APIs externas por terminal (1 min)

Ejecutá en este orden:

```powershell
Invoke-RestMethod "https://translate.googleapis.com/translate_a/single?client=gtx&sl=tr&tl=es&dt=t&q=Kitap"
```

> "Google Translate responde un arreglo; el texto está en `datos[0][0][0]`. Es la primera opción de `TraduccionRepository`."

```powershell
Invoke-RestMethod "https://api.mymemory.translated.net/get?q=Kitap&langpair=tr%7Ces"
```

> "MyMemory es el respaldo, con JSON simple en `responseData.translatedText`. `%7C` es el carácter `|` codificado."

```powershell
Invoke-RestMethod https://jsonplaceholder.typicode.com/posts/1
```

> "Y esta es la API pública de los posts que viste en la app."

**Frase de corte:** *"Las tres son HTTPS y las llama la app directamente: no hay ningún servidor nuestro en el medio."*

Mostrar en el IDE, sin entrar en detalle: `ApiConfig.kt` y `TraduccionRepository.kt`.

---

## 5. Auth desde la app (45 s)

1. Volver al inicio → **Regístrate aquí** con un correo nuevo (por ejemplo `demo@correo.com` / `Clave123`).
2. Cargar el mismo correo y clave en **Iniciar sesión** → **Entrar**.
3. Mostrar el JSON de usuarios en `JaquiDataStore.kt`.

> "Registro y login son 100% locales: el repositorio pregunta `usuarioExiste()` y luego `verificarCredenciales()` contra DataStore. No hay red."

Si sobra tiempo, intentar un correo ya registrado y mostrar el error de duplicado.

---

## 6. Evidencias finales (1 min)

### Pruebas unitarias

```powershell
.\gradlew.bat test
```

> "6 clases, 20 pruebas, 0 fallos. Quiz, memorice, repositorios y autenticación, todos con lógica local."

### APK firmado

```powershell
$apksigner = (Get-ChildItem "$env:LOCALAPPDATA\Android\Sdk\build-tools" -Filter apksigner.bat -Recurse | Select-Object -First 1).FullName
& $apksigner verify --print-certs .\app\build\outputs\apk\release\app-release.apk
```

> "Certificado `CN=Jaqui`, SHA-256 `3eb648a7...f83b`. Es el mismo APK que está en el emulador."

### Cierre

> "Material 3, formularios, navegación, estado, persistencia local, APIs externas, pruebas, APK firmado y documentación: los 10 criterios están cubiertos, sin servidores propios."

---

## Reglas para no irte por las ramas

- **Timebox:** si un bloque se pasa, cortás con *"Lo detallo en el README, seguimos con…"*.
- **No expliques Retrofit línea por línea.** Decí *"interfaz + `suspend` + `Response<T>`; está en `ApiConfig.kt`"* y seguí.
- **No abras logcat.** Si algo falla, usá el modo sin conexión como parte del guion.
- **No muestres más de 3 archivos:** `ApiConfig.kt`, `TraduccionRepository.kt` y `JaquiDataStore.kt`.
- **Si te preguntan fuera de tu aporte:** una frase y derivás. Ejemplo: *"Eso está en `JaquiDataStore.kt`; lo detallo si lo pedís."*
- **El PPT es cartel, no guion:** no lo leas.

---

## Preguntas que casi seguro caen

| Pregunta | Respuesta en 10 s |
|---|---|
| ¿Por qué no hay microservicios? | Indicación del docente: quitamos `backend/` y todo lo que apuntaba a `10.0.2.2`. |
| ¿De dónde salen las 15 palabras? | De `VocabularioTransporte.kt`, incluidas en el APK y copiadas a DataStore. |
| ¿Qué pasa si no hay internet? | Catálogo, juegos y login siguen funcionando; traducción cae a la copia local. |
| ¿Qué pasa si falla Google Translate? | MyMemory responde; si fallan ambos, `fuente: copia-local`. |
| ¿Por qué una factory para el ViewModel? | El constructor tenía un parámetro opcional y la reflexión fallaba en release. |
| ¿Contraseñas en texto plano? | Es una demo académica; en producción se usaría hash con sal. |

---

## Checklist final

- [ ] Release instalado en el emulador (sin conflicto de firmas).
- [ ] Tarjetas con las 15 palabras y la etiqueta "Vocabulario incluido".
- [ ] WiFi apagado → siguen las 15 palabras → WiFi encendido.
- [ ] Quiz y memorice con voz/vibración.
- [ ] Registro y login locales.
- [ ] Tres comandos `Invoke-RestMethod` a APIs externas.
- [ ] 20/20 tests y `apksigner`.
- [ ] Cierre con la matriz de 10 criterios.
