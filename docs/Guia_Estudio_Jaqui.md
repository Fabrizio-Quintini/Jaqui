> **Nota:** esta guía describe la base de la Experiencia 2 (MVVM, DataStore, navegación y validaciones). La documentación actual del proyecto, incluida la persistencia local, las APIs externas, las pruebas y el APK firmado, está en [`../README.md`](../README.md).

# Guía de Estudio — Proyecto Jaqui: Métodos, Arquitectura y DataStore

**Asignatura:** Aplicaciones Móviles
**Proyecto:** Jaqui — "Aprende turco jugando"
**Stack:** Android nativo · Kotlin · Jetpack Compose · Material 3
**Objetivo de esta guía:** preparar las preguntas del profesor a la hora de exponer el proyecto: entender **todos los métodos/conceptos utilizados** y a fondo **la persistencia con DataStore**.

---

## 1. Visión general del proyecto

Jaqui es una app de una sola Activity (`MainActivity`) construida totalmente con **Jetpack Compose** (declarativa, sin XML). Contiene un registro/login con persistencia y tres mini-juegos para aprender turco.

### Estructura de paquetes

```
com.example.jaqui
├── MainActivity.kt              → Activity única, setContent + tema + Scaffold + navegación
├── navigation/
│   └── AppNavigation.kt         → NavHost con todas las rutas
├── viewmodel/                   → lógica de la app (patrón MVVM)
│   ├── FormularioViewModel.kt   → registro con contraseña (AndroidViewModel)
│   ├── LoginViewModel.kt        → inicio de sesión (AndroidViewModel)
│   ├── TarjetasViewModel.kt     → flashcards de vocabulario (AndroidViewModel)
│   ├── QuizViewModel.kt         → cuestionario (ViewModel)
│   └── MemoriaViewModel.kt      → juego Memorice (ViewModel)
├── model/                       → estados y datos (data classes)
│   ├── FormularioUiState / FormularioErrores
│   ├── LoginUiState / LoginErrores
│   ├── TarjetasUiState / QuizUiState / MemoriaUiState
│   ├── Palabra / CartaMemoria / Idioma
│   └── VocabularioTransporte / VocabularioMemoria (objects con los datos)
├── data/local/
│   └── JaquiDataStore.kt        → persistencia (usuarios + índice de tarjeta)
└── ui/
    ├── screens/                 → pantallas @Composable
    │   ├── TraductorScreen (inicio) · FormularioScreen (registro)
    │   ├── LoginScreen · MenuScreen · TarjetasScreen · MemoriaScreen
    └── theme/                   → Color.kt, Type.kt, Theme.kt (Material 3)
```

### Rutas de navegación

| Ruta | Pantalla | Destinos desde ahí |
|---|---|---|
| `inicio` | TraductorScreen | → menu (invitado), → login, → registro |
| `registro` | FormularioScreen | éxito → menu, enlace → login |
| `login` | LoginScreen | éxito → menu, enlace → registro |
| `menu` | MenuScreen | → tarjetas, → quiz, → memoria |
| `tarjetas` / `quiz` / `memoria` | juegos | |

---

## 2. Arquitectura: ¿qué patrón usamos y por qué?

Usamos **MVVM (Model–View–ViewModel)**:

```
┌──────────────┐  StateFlow<UiState>   ┌──────────────┐   suspend fun    ┌──────────────┐
│    View      │ ────────────────────► │  ViewModel   │ ───────────────► │    Model     │
│  (Compose)   │ ◄──────────────────── │  (lógica)    │ ◄─────────────── │ (DataStore)  │
│ collectAsState│   eventos/onClick    │              │   Flow de datos  │  (persist.)  │
└──────────────┘                       └──────────────┘                  └──────────────┘
```

- **View (Compose):** solo dibuja el estado y envía eventos (`onClick` → métodos del ViewModel). No contiene lógica de negocio.
- **ViewModel:** guarda el estado en un `StateFlow` y expone funciones. **Sobrevive a rotación de pantalla** (no se destruye al girar el dispositivo).
- **Model/DataStore:** donde se persisten los datos.

**Pregunta típica del profe:** *¿Por qué no dejar la lógica en la pantalla?*
→ Porque si la lógica vive en el ViewModel, el estado sobrevive a rotaciones y cambios de configuración, y la pantalla solo "observa". También permite testear la lógica sin UI.

---

## 3. Métodos y conceptos de Kotlin usados en el proyecto

### 3.1 Funciones y sus variantes

```kotlin
// Función simple
fun voltearTarjeta() { ... }

// Con parámetros por defecto (muy usada en Compose)
fun TraductorScreen(
    modifier: Modifier = Modifier,
    onLoginClick: () -> Unit = {}      // ← función como parámetro (higher-order)
)

// Expresión (devuelve valor sin llave)
private fun imagenPara(turco: String): String = when (turco) { ... }
```

- **Funciones de orden superior (higher-order):** una función que recibe o devuelve otra función. En el proyecto: todos los callbacks `onExitoso`, `onRegistroExitoso`, `onClick = { ... }`. Ejemplo clave:

```kotlin
// FormularioViewModel
fun registrar(onExitoso: () -> Unit) {
    ...
    viewModelScope.launch {
        almacenamiento.guardarUsuario(...)   // guarda
        onExitoso()                          // y avisa a la pantalla
    }
}
```

Esto **desacopla** el ViewModel de la navegación: el ViewModel no conoce `NavController`, solo avisa "fue exitoso" y la pantalla decide qué hacer.

### 3.2 Control de flujo

- **`if / else if`** → validaciones (`validarFormulario()`).
- **`when`** → selección múltiple, como `imagenPara(turco)` en `QuizViewModel` o las ramas de `Build.VERSION.SDK_INT` en `MemoriaScreen`.
- **Bucles:** `for (fila in 0 until FILAS)`, `while (true)` (temporizador), `while (correos.hasNext())` (leer JSON).

### 3.3 Null safety (seguridad contra nulos)

Kotlin distingue tipos que pueden ser nulos (`String?`) de los que no (`String`).

| Construcción | Significado | Ejemplo real |
|---|---|---|
| `String?` | puede ser nulo | `val correo: String? = null` en `FormularioErrores` |
| `?.` | solo ejecuta si no es nulo | `estado.errores.correo?.let { ... }` |
| `?.let { }` | "si no es nulo, haz esto" | `supportingText = errores.correo?.let { { Text(it) } }` |
| `?:` (elvis) | valor alternativo si es nulo | `preferencias[INDICE_TARJETA] ?: 0` |
| `!!` | fuerza a no-nulo (puede lanzar excepción) | prácticamente no usado (buena práctica) |
| `firstOrNull { }` | devuelve nulo si no encuentra | `actual.cartas.firstOrNull { it.id == cartaId } ?: return` |

### 3.4 Funciones de alcance (scope functions)

- **`let`** → `estado.mensaje?.let { texto -> snackbar(texto) }` (ejecuta solo si hay mensaje).
- **`apply`** → configura un objeto sin devolver otro:
  ```kotlin
  JSONObject().apply {
      put("nombre", usuario.nombre)
      put("password", usuario.password)
  }
  ```
- **`copy`** (de data class) → crea una copia modificando solo algunos campos. Es **la base de la UI reactiva**: nunca se muta el estado, se reemplaza:
  ```kotlin
  _estado.update { it.copy(password = password, errores = ...) }
  ```

### 3.5 Estructuras de datos y colecciones

| Método | Qué hace | Dónde se usa |
|---|---|---|
| `map { }` | transforma cada elemento | `data.map { ... }` en DataStore; `pares.map { Palabra(...) }` en Quiz |
| `filter { }` | filtra | respuestas incorrectas del Quiz |
| `shuffled()` | mezcla aleatoriamente | cartas del Memorice, opciones del Quiz |
| `take(n)` | primeros N elementos | `.take(2)` → 2 opciones falsas |
| `distinctBy { }` | elimina duplicados por clave | `.distinctBy { it.espanol.lowercase() }` |
| `forEachIndexed { i, x }` | recorre con índice | crear cartas del Memorice |
| `forEach { (k, v) -> }` | recorre pares clave/valor | serializar usuarios a JSON |
| `toMutableMap()` | copia modificable | agregar usuario al map existente |
| `containsKey(clave)` | ¿existe la clave? | `usuarioExiste(correo)` |
| `first()` | primer elemento (suspend en Flow) | leer DataStore una vez |
| `+` de listas | concatena | `VocabularioTransporte.palabras + VocabularioMemoria...` |
| `indices` / `lastIndex` | últimos índices | botón "Siguiente" habilitado |
| `.trim()`, `.lowercase()`, `.isBlank()`, `.length` | texto | validaciones y normalización de correo |

### 3.6 Estructuras de datos

- **`data class`** → clase de solo datos con `equals`, `hashCode`, `copy` y `toString` automáticos: todos los `*UiState`, `Palabra`, `CartaMemoria`, `Usuario`.
- **`object`** → singleton (una única instancia): `VocabularioTransporte`, `VocabularioMemoria`. Se usa como "base de datos" en memoria.
- **`enum class`** → conjunto de constantes: `Idioma { ESPANOL, TURCO }`.
- **Interpolación de strings:** `"Tarjeta ${estado.indiceActual + 1} de ${viewModel.palabras.size}"`.

---

## 4. Jetpack Compose: métodos de UI utilizados

### 4.1 Conceptos base

- **`@Composable`**: función que describe UI. Compose es **declarativa**: describes *qué* quieres, no *cómo* construirlo.
- **Recomposición**: cuando cambia un estado que una composable observa, Compose vuelve a ejecutar solo esa parte de la UI.
- **`Modifier`**: parámetro que aplica estilo/comportamiento (`fillMaxWidth`, `padding`, `clickable`, `size`). **El orden importa**: `padding(16.dp).fillMaxWidth()` ≠ `fillMaxWidth().padding(16.dp)`.
- **`dp` vs `sp`**: `dp` = píxeles independientes de densidad (tamaños de caja); `sp` = también depende del tamaño de fuente del usuario (textos, accesibilidad).
- **Material 3**: `Button`, `TextButton`, `OutlinedTextField`, `Card`, `Checkbox`, `Text`, `Scaffold`, `SnackbarHost`.

### 4.2 Estado en Compose

```kotlin
// Estado local que sobrevive a recomposiciones (pantalla)
val snackbarHostState = remember { SnackbarHostState() }
var segundos by remember { mutableStateOf(0L) }

// Estado global del ViewModel (se observa)
val estado by viewModel.estado.collectAsState()
```

- **`remember { }`**: conserva el valor entre recomposiciones; se pierde al salir de la pantalla.
- **`mutableStateOf`**: caja de estado observable; con `by` necesita imports `getValue`/`setValue`.
- **`collectAsState()`**: convierte un `StateFlow` en `State` de Compose → **puente entre ViewModel y UI**. Cuando el Flow emite un nuevo estado, la UI se recomposición automáticamente.

### 4.3 Efectos (lo más "tricky" para preguntar)

| Efecto | Cuándo se ejecuta | Uso en el proyecto |
|---|---|---|
| **`LaunchedEffect(clave)`** | al componer y cada vez que la **clave cambia**; corre en una coroutine | vibración al acertar (`estado.aciertos`), vibración al fallar (`estado.bloqueado`), **temporizador** cada 1 s (`estado.inicioMillis, estado.terminado`), mostrar Snackbar (`estado.mensajeId`) |
| **`DisposableEffect(clave)`** | tiene `onDispose` que se ejecuta al **salir** de la pantalla | crear el motor `TextToSpeech` y **liberarlo** con `stop()`/`shutdown()` |

```kotlin
// MemoriaScreen: libera el motor de voz al salir (evita fugas de memoria)
DisposableEffect(Unit) {
    val motor = TextToSpeech(contexto) { estadoInit -> ttsListo = estadoInit == TextToSpeech.SUCCESS }
    tts = motor
    onDispose {
        motor.stop()
        motor.shutdown()
        tts = null
    }
}
```

**Pregunta típica:** *¿qué pasa si no llamas `shutdown()`?*
→ Se queda un proceso de síntesis de voz corriendo en segundo plano: fuga de memoria y batería.

### 4.4 Animaciones y layouts avanzados

- **`animateFloatAsState` + `tween`**: anima la rotación de la tarjeta (0° → 180° en 600 ms) para el efecto de volteo.
- **`graphicsLayer { rotationY = ...; cameraDistance = 12 * density }`**: rotación 3D real; `cameraDistance` evita que el efecto perspective se vea aplastado.
- **`BoxWithConstraints`**: expone `maxWidth`/`maxHeight` para calcular el tamaño de las cartas del Memorice (grid 4×5 adaptable).
- **`Arrangement.spacedBy(12.dp)`**: espacio uniforme entre elementos.
- **`Alignment`**: alineación en Row (horizontal) y Column (vertical).

### 4.5 Recursos nativos usados

- **`TextToSpeech`** (TTS): pronuncia palabras en turco/español. Se inicializa de forma **asíncrona** (callback con `TextToSpeech.SUCCESS`); `speak(texto, QUEUE_FLUSH, null, id)`; `isLanguageAvailable(locale)` verifica si hay datos de voz.
- **`Vibrator` / `VibratorManager`** (API 31+): `VibrationEffect.createWaveform(patron, -1)` para pulsos; se pide el sistema con `getSystemService`. Requiere permiso `VIBRATE` (normal) en el manifest. TTS **no** requiere permiso.
- **`Build.VERSION.SDK_INT >= ...`**: compatibilidad hacia atrás con versiones antiguas de Android.

---

## 5. ViewModel, StateFlow y Coroutines

### 5.1 La receta MVVM del proyecto

```kotlin
class TarjetasViewModel(application: Application) : AndroidViewModel(application) {

    private val _estado = MutableStateFlow(TarjetasUiState())   // fuente mutable (privada)
    val estado: StateFlow<TarjetasUiState> = _estado.asStateFlow() // vista pública (solo lectura)

    fun siguiente() {
        _estado.update { it.copy(indiceActual = it.indiceActual + 1) } // cambio atómico
        viewModelScope.launch {
            almacenamiento.guardarIndiceTarjeta(nuevo)                 // persistencia
        }
    }
}
```

- **`MutableStateFlow`**: contenedor de valor actual + emisor. **`StateFlow`**: expuesto a la UI para que no pueda escribir en él (inmutabilidad).
- **`asStateFlow()`**: "sella" el flujo como solo lectura.
- **`update { it.copy(...) }`**: actualización **atómica** y thread-safe (mejor que `value =` porque evita condiciones de carrera).
- **`viewModelScope`**: scope de corutinas ligado al ciclo de vida del ViewModel; se cancela automáticamente si el ViewModel se destruye (no fugas).
- **`launch`**: lanza una coroutine.

### 5.2 `ViewModel` vs `AndroidViewModel`

| | `ViewModel` | `AndroidViewModel` |
|---|---|---|
| ¿Necesita `Context`/`Application`? | no | **sí** (recibe `application`) |
| ¿Para qué en Jaqui? | Quiz, Memoria (lógica pura) | Formulario, Login, Tarjetas (acceden al **DataStore**, que necesita `Context`) |
| ¿Cómo se crea? | `viewModel()` | `viewModel()` también funciona: la factory por defecto detecta que necesita `Application` |

**Pregunta típica:** *¿por qué no pasas el Context como parámetro normal?*
→ `AndroidViewModel` recibe la `Application` (que vive todo el ciclo de vida de la app) evitando **memory leaks** de Contexts de Activity.

### 5.3 Corutinas y funciones `suspend`

- Una **corutina** es una tarea asíncrona que no bloquea el hilo de UI (el "main thread"). Si hicieras IO síncrono en el hilo principal, Android muestra el **ANR** (Application Not Responding).
- **`suspend`**: marca a la función como "puede pausarse sin bloquear". Ejemplos del proyecto: `guardarUsuario()`, `verificarCredenciales()`, `obtenerUsuarios()`, `edit {}`.
- Se llaman **dentro de** `viewModelScope.launch { ... }` o desde otra suspend (como `data.first()`).
- **`delay(1000)`**: pausa *cooperativa* (no bloquea el hilo) → usada en el temporizador y en el delay de 900 ms del Memorice.

### 5.4 `Flow` vs `StateFlow`

- **`Flow<T>`**: stream de valores asíncronos (como un "Observable"). `context.dataStore.data` es un `Flow<Preferences>`.
- **`StateFlow<T>`**: flow que siempre tiene **un valor actual** y puede exponerse a Compose con `collectAsState()`.
- **`map { }`** transforma el flow: `data.map { it[CLAVE] ?: 0 }` → `Flow<Int>`.

---

## 6. Navegación (Navigation Compose)

```kotlin
val navController = rememberNavController()          // 1. controlador recordado

NavHost(navController = navController, startDestination = "inicio") {   // 2. contenedor
    composable("inicio")  { TraductorScreen(onLoginClick = { navController.navigate("login") }) }
    composable("login")   { LoginScreen(viewModel = viewModel(), onLoginExitoso = {
        navController.navigate("menu") { popUpTo("inicio") { inclusive = true } }
    })}
    composable("memoria") { MemoriaScreen(onVolver = { navController.popBackStack() }) }
}
```

- **Rutas**: strings ("login", "menu"...). Cada `composable(route)` define una pantalla del **back stack**.
- **`navigate(ruta)`**: apila una pantalla nueva.
- **`popUpTo("inicio") { inclusive = true }`**: al entrar al menú tras login/registro, se **vacía el historial** → el botón "atrás" no vuelve al formulario de login (típico en apps: una vez logueado, atrás = salir).
- **`popBackStack()`**: retrocede (botón "← Volver" del Memorice).
- Los **callbacks** (`onLoginClick`, `onRegistroExitoso`...) son la regla de oro: las pantallas **no conocen** al `NavController`; quien navega es `AppNavigation`. Así las pantallas son reutilizables y testeables.

---

## 7. ⭐ DataStore: la persistencia del proyecto (tema estrella)

### 7.1 ¿Qué es DataStore?

**DataStore** es la librería oficial de Android para almacenar **pares clave–valor de forma asíncrona**, con una API basada en **Corutinas y Flows**. Es el **sucesor moderno de SharedPreferences**.

- Dependencia (en `gradle/libs.versions.toml` y `app/build.gradle.kts`):
  ```kotlin
  implementation("androidx.datastore:datastore-preferences:1.2.1")
  ```
- Existen dos APIs:
  1. **Preferences DataStore** (la que usamos): pares clave–valor con tipos (`intPreferencesKey`, `stringPreferencesKey`...).
  2. **Proto DataStore**: guarda objetos Protocol Buffers (más tipado, más complejo; no lo usamos).

### 7.2 ¿Por qué DataStore y no SharedPreferences?

| | SharedPreferences | **DataStore** |
|---|---|---|
| API | síncrona (`getString()` bloquea) | **asíncrona** (Flow + `suspend`, nunca bloquea el hilo UI) |
| Lectura de cambios | callbacks `OnSharedPreferenceChangeListener` o polling | **`Flow` reactivo**: la UI se entera sola |
| Type safety | solo primitivas (String, Int, Boolean...) | primitivas + puedes guardar String **JSON** como hicimos |
| Corrupción | puede corromperse si hay escrituras concurrentes | **escritura atómica** (archivo temporal + rename) |
| Hilo | puede usarse en main thread (malo si es mucho IO) | pensado para corutinas |

**Respuesta corta para el profe:** *"Usamos DataStore porque es la recomendación actual de Google: lee y escribe de forma asíncrona con corutinas, no bloquea el hilo principal, reacciona a cambios mediante Flows y garantiza escrituras atómicas."*

### 7.3 Código real de `JaquiDataStore.kt` explicado línea por línea

```kotlin
// 1) El DataStore a nivel de archivo (singleton). DEBE ser top-level y UNO solo
//    por nombre: Android lanza excepción si hay dos DataStores activos del mismo archivo.
private val Context.dataStore by preferencesDataStore(name = "jaqui_preferencias")
//   ^ extension property      ^ delegate: crea y cachea la instancia

data class Usuario(val nombre: String, val password: String)   // modelo guardado

class JaquiDataStore(private val context: Context) {

    companion object {
        private val INDICE_TARJETA = intPreferencesKey("indice_tarjeta")   // clave Int
        private val USUARIOS = stringPreferencesKey("usuarios")            // clave String (JSON)
    }

    // 2) LECTURA reactiva: Flow que emite cada vez que cambian las preferencias
    val indiceTarjeta: Flow<Int> = context.dataStore.data.map { preferencias ->
        preferencias[INDICE_TARJETA] ?: 0     // valor por defecto si no existe
    }

    // 3) ESCRITURA: edit{} es suspend y atómico (todo o nada)
    suspend fun guardarIndiceTarjeta(indice: Int) {
        context.dataStore.edit { preferencias ->
            preferencias[INDICE_TARJETA] = indice
        }
    }

    // 4) Lectura puntual (una sola vez) con first()
    suspend fun obtenerUsuarios(): Map<String, Usuario> {
        val json = context.dataStore.data.first()[USUARIOS]
        return parsearUsuarios(json)
    }

    // 5) Guardar usuario: merge con los existentes → soporta VARIOS usuarios
    suspend fun guardarUsuario(nombre: String, correo: String, password: String) {
        context.dataStore.edit { preferencias ->
            val usuarios = parsearUsuarios(preferencias[USUARIOS]).toMutableMap()
            usuarios[correo] = Usuario(nombre, password)
            preferencias[USUARIOS] = serializarUsuarios(usuarios)
        }
    }

    // 6) Login: comparación en texto plano (demo académica)
    suspend fun verificarCredenciales(correo: String, password: String): Boolean {
        val usuario = obtenerUsuarios()[correo]
        return usuario != null && usuario.password == password
    }
}
```

### 7.4 ¿Cómo se guardan VARIOS usuarios en una sola clave?

Preferences DataStore es clave–valor plano, así que guardamos **un JSON serializado como String** en la clave `usuarios`, con `org.json` (incluido en Android, sin dependencias nuevas):

```json
{
  "ana@correo.com": { "nombre": "Ana", "password": "12345678" },
  "luis@correo.com": { "nombre": "Luis", "password": "turco2026" }
}
```

- **Serializar** (`serializarUsuarios`): `Map` → `JSONObject` → `toString()`.
- **Deserializar** (`parsearUsuarios`): String → `JSONObject` → `Map`, usando `objeto.keys()` (iterador), `getJSONObject(clave)` y `optString("campo")` (devuelve `""` en vez de lanzar excepción si falta el campo).
- Todo dentro de `try/catch` → si el JSON estuviera corrupto, devuelve un map vacío en vez de crashear.

**Pregunta típica:** *¿por qué no guardar cada usuario en su propia clave?*
→ Porque las claves deben conocerse en tiempo de compilación (`stringPreferencesKey("fija")`). Con JSON guardamos un número ilimitado de cuentas dinámicas en una sola clave.

### 7.5 ¿Dónde se guarda el archivo en el dispositivo?

En el **interno de la app** (no necesita permisos):

```
/data/data/com.example.jaqui/files/datastore/jaqui_preferencias.preferencesDataStore
```

- Solo **tu app** puede leer ese directorio (sandbox de Android).
- Los datos **sobreviven** al cierre y reinicio de la app, hasta desinstalarla o "Borrar datos" en Ajustes.
- En un emulador/depuración se puede inspeccionar con *Device Explorer* de Android Studio.

### 7.6 Flujo completo: registrar → login (para exponerlo en la demo)

**Registro** (`FormularioScreen` → `FormularioViewModel`):
1. El usuario escribe nombre, correo, contraseña (mín. 8), confirma contraseña y acepta términos.
2. Al pulsar "Registrarse" → `viewModel.registrar { onRegistroExitoso() }`.
3. `validarFormulario()` revisa todo y setea `FormularioErrores` (cada error se limpia al volver a escribir en el campo).
4. Si es válido → coroutine: `usuarioExiste(correo)` → si existe, error "El correo ya está registrado".
5. Si no existe → `guardarUsuario(...)` escribe el JSON en DataStore.
6. Se ejecuta `onExitoso()` → la pantalla navega a `menu` limpiando el back stack.

**Login** (`LoginScreen` → `LoginViewModel`):
1. Validación de formato (correo válido, contraseña no vacía).
2. Coroutine → `verificarCredenciales(correo.trim().lowercase(), password)` lee el JSON y compara.
3. Correcto → `onExitoso()` → navega a `menu`. Incorrecto → error general: *"El correo o la contraseña no coinciden con ninguna cuenta"*.

**Nota de seguridad (diálogo con el profe):** las contraseñas están **en texto plano porque es una demo académica**. En producción se guarda un **hash con sal** (BCrypt/Argon2), nunca la contraseña en claro; además se usaría HTTPS, Rate-Limiting, etc. Decirlo demuestra que sabes que no es apto para producción.

---

## 8. Registro y login: métodos específicos usados

| Método / API | Qué hace | Dónde |
|---|---|---|
| `Patterns.EMAIL_ADDRESS.matcher(x).matches()` | valida formato de email (API de Android) | ambos ViewModels |
| `PasswordVisualTransformation()` | oculta la contraseña con puntos al escribir | FormularioScreen, LoginScreen |
| `KeyboardOptions(keyboardType = KeyboardType.Password / Email)` | teclado adecuado (email con @, contraseña seguro) | ambos |
| `OutlinedTextField(isError, supportingText)` | muestra el campo en rojo + mensaje de error debajo | ambos |
| `.trim().lowercase()` | normaliza el correo (evita que "Ana@" y "ana@" sean distintos) | antes de guardar/verificar |
| `viewModelScope.launch { }` | ejecuta el acceso a DataStore sin bloquear la UI | `registrar()`, `iniciarSesion()` |
| `AndroidViewModel(application)` | da acceso a `Application`/`Context` para crear `JaquiDataStore` | Formulario, Login, Tarjetas |

---

## 9. Preguntas probables del profesor — y cómo responderlas

**1. ¿Qué patrón arquitectónico usan y por qué?**
MVVM: View (Compose) observa un `StateFlow` del ViewModel; el ViewModel contiene la lógica y el estado; el Model es el DataStore. Beneficios: separación de lógica/UI, estado sobrevive a rotación, testeable.

**2. ¿Qué es un `StateFlow` y por qué no `LiveData`?**
Es un flow de Kotlin con un valor actual mutable/expuesto (`MutableStateFlow` → `StateFlow` con `asStateFlow()`). Se elige porque es **Kotlin-first**, funciona con corutinas, es inmutable por diseño y se conecta a Compose con `collectAsState()`. LiveData es la alternativa antigua (no necesita lifecycle awareness en Compose).

**3. ¿Qué es `collectAsState()`?**
Convierte el `StateFlow` del ViewModel en un `State` de Compose: cada emisión nueva provoca recomposición de las partes que lo usan.

**4. ¿Qué es una corutina y por qué la usan?**
Tarea asíncrona cooperativa que no bloquea el hilo principal. La usamos para leer/escribir el DataStore (IO) sin congelar la UI ni provocar ANR.

**5. ¿Qué es una función `suspend`?**
Una que puede pausarse/reanudarse sin bloquear el hilo. Ej.: `guardarUsuario()`, `edit {}`, `data.first()`. Solo se llama desde corutinas u otra suspend.

**6. ¿Qué es DataStore y por qué en vez de SharedPreferences?**
Ver §7.1–7.2: API asíncrona basada en Flow+corutinas, escrituras atómicas, sin bloquear el hilo principal; SharedPreferences es síncrono y con API de callbacks, considerado legacy.

**7. ¿En qué formato guardan los usuarios y por qué?**
Un String JSON en la clave `usuarios` (serializado con `org.json`), porque DataStore es clave–valor simple y así soportamos N cuentas en una clave.

**8. ¿Dónde queda el archivo? En `/data/data/<paquete>/files/datastore/`. ¿Quién puede leerlo?** Solo tu app (sandbox). ¿Sobrevive a reinicios? Sí; se borra al desinstalar.

**9. ¿Qué pasa si hay dos `preferencesDataStore` con el mismo nombre?** Excepción en tiempo de ejecución ("multiple DataStores active"). Por eso la instancia es `private val` **a nivel de archivo** y única.

**10. ¿Por qué las contraseñas en texto plano?** Es una demo académica. En producción: hash con sal (BCrypt/Argon2), nunca texto claro; y HTTPS en la transmisión.

**11. ¿Cómo evitan registros duplicados?** `usuarioExiste(correo)` compara contra el map leído antes de `guardarUsuario`.

**12. ¿Cómo validan la contraseña?** Obligatoria, mínimo 8 caracteres y que coincida con la confirmación (`confirmarPassword != password` → "Las contraseñas no coinciden"), todo en `validarFormulario()` que setea `FormularioErrores`.

**13. ¿Qué pasa si giro la pantalla?** La `Activity` se recrea, pero el **ViewModel sobrevive** y su `StateFlow` mantiene el estado; Compose se vuelve a componer con `collectAsState()`. El dato persistido además está en el DataStore.

**14. ¿Qué es un `AndroidViewModel`?** Un ViewModel que recibe `application: Application` para acceder a `Context` (aquí, para `JaquiDataStore`) sin generar memory leaks. `viewModel()` de Compose lo crea automáticamente.

**15. ¿Qué es una `data class` y por qué la usan?** Clase de datos con `equals/copy/toString` automáticos. Ideal para estados inmutables: siempre se cambia con `it.copy(...)`.

**16. ¿Qué hace `DisposableEffect` y por qué `shutdown()`?** Ejecuta `onDispose` al salir de la pantalla; se usa para liberar el motor `TextToSpeech` y evitar fugas de memoria/procesos zombis.

**17. ¿Qué diferencia hay entre `LaunchedEffect` y `DisposableEffect`?** El primero corre una coroutine al cambiar su clave (temporizadores, vibración, snackbars); el segundo existe para su limpieza al componer-se destruir.

**18. ¿Por qué los callbacks (`onExitoso`) en vez de pasarle el `NavController` al ViewModel?** Desacoplamiento: el ViewModel no sabe qué es la navegación, solo reporta resultados → pantallas reutilizables y lógica testeable.

**19. ¿Qué es `popUpTo(...) { inclusive = true }`?** Limpia el back stack para que "atrás" después del login no vuelva al formulario.

**20. ¿Cómo funciona la app sin login?** El botón "Jugar como invitado" (`onInvitadoClick`) navega directo al menú; la sesión **no** se persiste: al reiniciar se vuelve a `inicio`.

**21. ¿Qué es Material 3 y qué aporta?** Sistema de diseño de Google: esquemas de color dinámicos (`colorScheme`), componentes (`Button`, `Card`, `Scaffold`) y theming con soporte de accesibilidad.

**22. ¿Cómo manejan errores de validación?** Con un objeto de errores dentro del estado (`FormularioErrores` con `String?` por campo). Cada campo los muestra con `isError` + `supportingText`, y se limpian al escribir de nuevo.

---

## 10. Glosario rápido (repaso de 5 minutos)

| Término | En una frase |
|---|---|
| **Composable** | Función que describe UI; se re-ejecuta (recomposición) al cambiar el estado que observa |
| **Recomposición** | Reactualización de las Composables afectadas por un cambio de estado |
| **StateFlow / MutableStateFlow** | Contenedor de estado observable; el segundo escribe, el primero solo lee |
| **`update { it.copy() }`** | Actualización atómica e inmutable del estado |
| **Corutina** | Tarea asíncrona no bloqueante |
| **`suspend`** | Función que puede pausarse sin bloquear el hilo |
| **`viewModelScope`** | Scope de corutinas que se cancela con el ViewModel |
| **AndroidViewModel** | ViewModel con acceso a `Application`/`Context` |
| **DataStore** | Persistencia clave–valor asíncrona oficial (sucesor de SharedPreferences) |
| **Preferences DataStore** | API de DataStore con claves tipadas (`intPreferencesKey`...) |
| **`edit { }`** | Escritura atómica suspend en DataStore |
| **`data.map { }`** | Flow reactivo de lectura; emite en cada cambio |
| **`org.json` / `JSONObject`** | Librería de Android para serializar el mapa de usuarios |
| **MVVM** | Model–View–ViewModel: UI observa al ViewModel, el ViewModel al modelo |
| **NavHost / composable(route)** | Contenedor de navegación / define una pantalla del back stack |
| **`popUpTo`** | Limpia el historial de navegación |
| **`DisposableEffect`** | Libera recursos (TTS) al salir de la pantalla |
| **`LaunchedEffect`** | Ejecuta una coroutine al cambiar su clave (temporizadores, efectos) |
| **`remember` / `mutableStateOf`** | Estado local que sobrevive a recomposiciones |
| **dp / sp** | Unidad de tamaño / unidad de texto accesible |
| **ANR** | Application Not Responding: app congelada >5 s en el hilo principal |
| **TTS / Haptics** | Text-to-Speech (voz) / retroalimentación por vibración |

---

*Guía de estudio del proyecto Jaqui — cubre arquitectura, métodos de Kotlin y Compose, navegación, corutinas y a fondo el DataStore con registro/login.*
