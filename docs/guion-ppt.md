# Guion para la presentación — Jaqui

Guion slide por slide para `Presentacion_Jaqui.pptx` (14 diapositivas). No leerlo: usarlo como disparador, mirar la slide y decir estas frases con palabras propias.

> **Antes de proyectar:** completar los nombres en la slide 1 (hoy dice `Integrantes: ______________ · ______________`).

---

## Slide 1 — Portada (15 s)

**Decir:**

> "Buenas. Esta es Jaqui, una app para practicar turco jugando. Hoy les muestro el problema, la arquitectura y las evidencias, y después hago una demo corta en el emulador."

**Hacer:** no leer la lista de tecnologías del final; ya está en la slide.

**Corte:** *"Empecemos por el problema."*

---

## Slide 2 — El problema (30 s)

**Decir:**

> "Detectamos que quien empieza en turco necesita repetir vocabulario en sesiones cortas, escuchar la pronunciación y recibir feedback inmediato, incluso sin internet. Nuestra hipótesis fue combinar juegos breves, voz y vibración del sistema con persistencia local. El alcance: Android nativo, `minSdk 24`, una Activity, tres juegos, login/registro local y APIs externas. Sin servidores propios, por indicación del docente."

**Corte:** *"Y esto es lo que quedó construido."*

---

## Slide 3 — Qué hace Jaqui (30 s)

**Decir:**

> "Tenemos tres juegos: tarjetas con un catálogo de 15 palabras incluido, voltaje 3D y voz en turco y español; quiz con tres opciones, puntaje y estado en ViewModel; y memorice con 20 cartas, cronómetro y vibración. Arriba de eso, registro/login validado contra DataStore. El sostén son el catálogo incluido, DataStore, dos APIs externas y el APK firmado."

**Corte:** *"Ahora les muestro cómo está armado por dentro."*

---

## Slide 4 — Arquitectura (45 s)

**Decir:**

> "Es MVVM por capas. La View en Compose observa un `StateFlow` con `collectAsState()`; el ViewModel decide y expone estado; los repositorios devuelven `Result<T>`; y abajo están Retrofit y DataStore. A la derecha: el catálogo incluido con 15 palabras, DataStore con usuarios/índice/caché, y los externos: JSONPlaceholder, Google Translate/MyMemory y los recursos nativos."

**Hacer:** explicar **una sola flecha**, no cada cajón.

**Corte:** *"Esta arquitectura es la que demuestra los criterios base."*

---

## Slide 5 — Experiencia 2 (40 s)

**Decir:**

> "Acá está la evidencia de los fundamentos: Material 3 con tema claro/oscuro y dynamic color; formularios con error por campo en el `UiState`; navegación con 8 rutas y `popUpTo` después de login/registro; estado con `MutableStateFlow` privado y `StateFlow` público; y DataStore para usuarios, índice de tarjeta y caché de palabras."

**Corte:** *"Y en la siguiente está la parte avanzada."*

---

## Slide 6 — Experiencia 3 (40 s)

**Decir:**

> "Funcionalidades avanzadas: TTS y vibrador, catálogo incluido con caché en DataStore, las APIs externas, 20 pruebas unitarias, el APK firmado con keystore local y toda la documentación técnica. Nada quedó solo en el paper: cada punto tiene archivo y comando para mostrarlo."

**Corte:** *"Voy a dónde están esos datos."*

---

## Slide 7 — Fuentes de datos (50 s)

**Decir:**

> "No hay backend propio. Las 15 palabras viven en `VocabularioTransporte.kt`, dentro del APK, y se copian a DataStore al entrar a Tarjetas. Los usuarios también están en DataStore como un JSON en la clave `usuarios`. Las únicas URLs están en `ApiConfig.kt`: Google Translate y MyMemory para traducir, más JSONPlaceholder para los posts. El manifiesto solo pide `INTERNET` y `VIBRATE`."

**Frase clave:** *"Si no hay red, la app no se cae: el contenido ya está en el dispositivo."*

---

## Slide 8 — Flujo de una petición (45 s)

**Decir:**

> "El recorrido real de las tarjetas: el ViewModel llama al repositorio, este lee el catálogo incluido, guarda la copia en DataStore y el `StateFlow` pinta **'Vocabulario incluido · funciona sin internet'**. Si falla la escritura, se lee la copia y la etiqueta cambia a **'Contenido guardado (sin conexión)'**. Para login el recorrido es directo a DataStore: `usuarioExiste()` al registrar y `verificarCredenciales()` al entrar."

**Corte:** *"Ese es el modo sin conexión que después muestro en vivo."*

---

## Slide 9 — APIs (30 s)

**Decir:**

> "Dos APIs externas reales, llamadas directamente desde la app: JSONPlaceholder para los posts y la traducción turco → español, que intenta Google Translate con MyMemory como respaldo. Si fallan ambos, `TraduccionRepository` devuelve `fuente: copia-local` desde el catálogo incluido. La demostración es por terminal con `Invoke-RestMethod`, y en el IDE se ve en `ApiConfig.kt` y `TraduccionRepository.kt`. No pusimos pantalla de diagnóstico: la evidencia es el terminal y el código."

---

## Slide 10 — Pruebas (30 s)

**Decir:**

> "20 pruebas, 0 fallos, 6 clases: quiz, memorice, repositorios, autenticación, posts y una base. Usamos JUnit 5 con Vintage, Kotest, MockK y `coroutines-test`. Al final las corro en vivo con `.\\gradlew.bat test`."

---

## Slide 11 — APK firmado (40 s)

**Decir:**

> "El release usa nuestra clave, guardada en un keystore fuera de Git; `apksigner verify` confirma que la firma es válida y que el certificado es **CN=Jaqui, Duoc UC**, con huella `3eb648a7...f83b`. Es el mismo APK que tengo instalado en el emulador. De hecho, cuando Android Studio quiso instalar el debug me avisó de firma distinta: eso confirma que el release está firmado correctamente."

**No entrar en detalles de `keytool`** salvo que te pregunten.

---

## Slide 12 — Matriz EFT (40 s)

**Decir:**

> "No la leo entera: la recorro por grupos. Los primeros cinco son bases de la app; persistencia local y APIs externas son la integración; y pruebas, APK y documentación son la evidencia final. Los 10 criterios están cubiertos, cada uno con un archivo concreto. El criterio que antes era 'Microservicios' se reemplazó por **'Persistencia local y APIs externas'**."

**Hacer:** señalar con el cursor tres filas nomás: Material 3, Persistencia local y APIs externas, y APK firmado.

---

## Slide 13 — Demo (30 s)

**Decir:**

> "Este es el orden de la demo: invitado, tarjetas con el catálogo incluido, apago el WiFi y muestro que siguen las 15 palabras, quiz, memorice, comandos a las APIs por terminal, registro/login locales y posts. Tengo el paso a paso en `docs/guion-demo.md`. Arranco por el emulador."

**Aviso:** el slide dice 4–5 min. Si aprieta el tiempo, **recortar posts**; no recortar el modo sin conexión, que es lo que más convence.

---

## Slide 14 — Cierre (30 s)

**Decir:**

> "Como fortalezas: arquitectura por capas y testeable, funciona sin red, evidencia concreta de E2 y E3, y release firmado y verificado. Como limitaciones las reconozco: el catálogo es fijo de 15 palabras, las contraseñas de DataStore están en texto plano, el endpoint de Google es público no oficial y la traducción online necesita internet. Quedo abierto a preguntas."

**Hacer:** callarse después de "preguntas". No rellenar el silencio.

---

## Reglas para no irte por las ramas

- **El PPT es cartel, no guion:** nunca leer los bullets.
- **Timebox:** si un bloque se pasa, cortar con *"Lo detallo en el README, seguimos con…"*.
- **Máximo 3 archivos en pantalla:** `ApiConfig.kt`, `TraduccionRepository.kt` y `JaquiDataStore.kt`.
- **Si te preguntan fuera de tu aporte:** una frase y derivar. Ejemplo: *"Eso está en `JaquiDataStore.kt`; lo detallo si lo pedís."*
- **Si te preguntan algo del sync/release:** *"Fue un conflicto de firmas entre debug y release, no un error de código; el sync y la compilación pasan correctamente."*

---

## Frases de rescate para preguntas frecuentes

| Pregunta | Respuesta corta |
|---|---|
| ¿Por qué no hay microservicios? | Indicación del docente: se eliminó `backend/` y las URLs a `10.0.2.2`. |
| ¿De dónde salen las palabras? | De `VocabularioTransporte.kt`, dentro del APK, con copia en DataStore. |
| ¿Qué pasa si apago el WiFi? | Todo lo esencial sigue funcionando; la traducción usa la copia local. |
| ¿Qué pasa si falla Google Translate? | MyMemory responde; si fallan ambos, `fuente: copia-local`. |
| ¿Por qué una factory para el ViewModel? | El constructor tenía un parámetro opcional y la reflexión fallaba en release. |
| ¿Los servicios los inicia la app? | No hay servicios que iniciar: solo APIs externas por HTTPS. |

---

## Archivos relacionados

- `Presentacion_Jaqui.pptx` — presentación (14 slides).
- `docs/guion-demo.md` — demo en vivo paso a paso y checklist.
- `docs/defensa.md` — guion de defensa individual y preguntas.
- `README.md` — sección 10 con la matriz de criterios EFT.
