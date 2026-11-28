# Guía 14 — Recursos Nativos en el Juego: Voz (TTS) y Vibración

**Asignatura:** Aplicaciones Móviles **Tema:** Uso de recursos nativos del dispositivo (síntesis de voz y háptica) **Stack:** Android nativo · Kotlin · Jetpack Compose **Enfoque:** Integrar `TextToSpeech` y `Vibrator` en el juego de Memorice de la app Jaqui

## 1. Objetivo de la guía

Al terminar esta guía serás capaz de:

1. Usar el motor de **síntesis de voz** (`TextToSpeech`) del sistema para pronunciar palabras al tocar una carta.

2. Generar **retroalimentación háptica** (vibración) al acertar o fallar un par de cartas.

3. Entender la diferencia entre recursos que **no necesitan permisos** (TTS) y permisos **normales** (`VIBRATE`).

4. Liberar correctamente los recursos nativos para no dejar procesos colgados (`DisposableEffect` + `shutdown()`).

**Ejemplo de uso:** en Jaqui —"Aprende turco jugando"— el Memorice deja de ser solo visual: al tocar una carta, el sistema **pronuncia la palabra en turco** ("Araba", "Kitap"), y cada acierto se **siente** en la mano del jugador. Escuchar la pronunciación es fundamental para aprender idiomas.

## 2. Conceptos clave

### 2.1 TextToSpeech (TTS)

`TextToSpeech` es la clase de Android que convierte **texto en voz** usando el motor de voz del sistema (Google Text-to-Speech, por ejemplo). Es un **recurso nativo clásico**: tu app no "aprende a hablar", simplemente le pide al sistema que hable.

```kotlin
val tts = TextToSpeech(contexto) { estado ->
    if (estado == TextToSpeech.SUCCESS) {
        // el motor está listo para hablar
    }
}
tts.speak("Araba", TextToSpeech.QUEUE_FLUSH, null, "id-unico")
```

**¡Ojo!** El constructor es **asíncrono**: el motor tarda un poco en inicializar. Por eso el `speak()` solo se llama cuando el callback confirma que está listo.

### 2.2 Idiomas disponibles

No todos los dispositivos traen datos de voz para todos los idiomas. Antes de fijar un idioma hay que preguntar:

```kotlin
val disp = tts.isLanguageAvailable(Locale.forLanguageTag("tr")) // turco
if (disp >= TextToSpeech.LANG_AVAILABLE) {
    tts.language = Locale.forLanguageTag("tr")
}
```

En emuladores y celulares básicos es muy común **no** tener datos de turco, así que la guía aplica un *fallback* al español.

### 2.3 Vibración (háptica)

El sistema ofrece dos formas de vibrar:

- **`VibratorManager`** (API 31+): la forma moderna, accede al vibrador por defecto.
- **`Vibrator`** (clásica): sigue funcionando en versiones anteriores.

Para patrones personalizados se usa `VibrationEffect.createWaveform(pausas, índiceRepetición)`, donde el array alterna "espera" y "vibra" en milisegundos.

### 2.4 ¿Necesito permisos?

| Recurso | Permiso | Tipo |
|---|---|---|
| TextToSpeech | Ninguno | — |
| Vibración | `android.permission.VIBRATE` | **Normal** (se otorga solo al instalar; el usuario nunca ve un diálogo) |

**Regla de oro:** los permisos *normales* solo se declaran en el manifest; los *peligrosos* (cámara, micrófono...) además hay que pedirlos en tiempo de ejecución. Vibración es de los fáciles.

## 3. Paso a paso

### Paso 1 — Partir del proyecto Jaqui

Esta guía se integra al **Memorice** existente (`MemoriaScreen.kt`), un tablero de 20 cartas (10 pares turco-español). Cada carta sabe a qué idioma pertenece mediante su propiedad `idioma` (`Idioma.TURCO` o `Idioma.ESPANOL`).

### Paso 2 — Declarar el permiso en AndroidManifest.xml

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <!-- Vibración: permiso "normal", se otorga automáticamente al instalar -->
    <uses-permission android:name="android.permission.VIBRATE" />

    <application ... >
```

No se declara ningún permiso para TTS: no lo necesita.

### Paso 3 — Imports necesarios en MemoriaScreen.kt

```kotlin
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import com.example.jaqui.model.Idioma
import java.util.Locale
```

### Paso 4 — Crear y liberar el motor TTS

Dentro del composable `MemoriaScreen`, junto al estado:

```kotlin
val contexto = LocalContext.current
var tts by remember { mutableStateOf<TextToSpeech?>(null) }
var ttsListo by remember { mutableStateOf(false) }

// Se crea una sola vez y se libera al salir de la pantalla.
DisposableEffect(Unit) {
    val motor = TextToSpeech(contexto) { estadoInit ->
        ttsListo = estadoInit == TextToSpeech.SUCCESS
    }
    tts = motor
    onDispose {
        motor.stop()
        motor.shutdown() // liberar el motor de voz
        tts = null
        ttsListo = false
    }
}
```

### Paso 5 — Función para pronunciar según el idioma de la carta

```kotlin
fun decirPalabra(texto: String, idioma: Idioma) {
    val motor = tts ?: return
    if (!ttsListo) return

    // Idioma según el lado de la carta: turco o español.
    val locale = if (idioma == Idioma.TURCO) {
        Locale.forLanguageTag("tr")
    } else {
        Locale.forLanguageTag("es")
    }
    val disponible = motor.isLanguageAvailable(locale)
    motor.language = if (disponible >= TextToSpeech.LANG_AVAILABLE) {
        locale
    } else {
        // Muchos dispositivos no traen datos de turco: usamos español.
        Locale.forLanguageTag("es")
    }
    // QUEUE_FLUSH: si tocan rápido otra carta, corta el audio anterior.
    motor.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "carta")
}
```

### Paso 6 — Vibrar al acertar y al fallar

```kotlin
val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    val manager =
        contexto.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
    manager.defaultVibrator
} else {
    @Suppress("DEPRECATION")
    contexto.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
}

fun vibrar(patron: LongArray) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createWaveform(patron, -1))
    } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(patron, -1)
    }
}

// Acierto: un pulso corto y fuerte.
LaunchedEffect(estado.aciertos) {
    if (estado.aciertos > 0) {
        vibrar(longArrayOf(0, 120))
    }
}

// Intento fallido: doble pulso más suave.
LaunchedEffect(estado.bloqueado) {
    if (estado.bloqueado) {
        vibrar(longArrayOf(0, 80, 80, 80))
    }
}
```

### Paso 7 — Conectar el TTS al tocar una carta

En el bucle del tablero, el `onClick` de cada carta:

```kotlin
CartaMemoriaItem(
    carta = carta,
    modifier = Modifier.size(anchoCarta, altoCarta),
    onClick = {
        if (!carta.revelada) {
            decirPalabra(carta.texto, carta.idioma)
        }
        viewModel.onCartaClick(carta.id)
    }
)
```

### Paso 8 — Ejecutar la app

1. Conecta un dispositivo o lanza un emulador.

2. Pulsa el botón **Run** ▶.

3. Entra a **Memorice** y toca una carta: el sistema debe pronunciar la palabra.

4. Empareja dos cartas correctas: sentirás **un pulso**. Falla un par: sentirás **dos pulsos**.

## 4. Explicación línea por línea

|**Código**|**Qué hace**|
|---|---|
|`DisposableEffect(Unit) { ... onDispose { motor.shutdown() } }`|Crea el TTS una vez y lo **libera** al salir de la pantalla. Sin `shutdown()`, el motor de voz queda vivo de fondo.|
|`TextToSpeech(contexto) { estadoInit -> ... }`|Constructor **asíncrono**: el callback avisa cuándo el motor está listo.|
|`isLanguageAvailable(locale)`|Pregunta al sistema si hay datos de voz para ese idioma. Devuelve un entero; `LANG_AVAILABLE` o más significa "sí".|
|`Locale.forLanguageTag("tr")` / `("es")`|Códigos de idioma: turco y español. `forLanguageTag` reemplaza al constructor `Locale("tr")`, que está deprecado.|
|`QUEUE_FLUSH`|Si el jugador toca otra carta rápido, **corta** el audio anterior y habla el nuevo.|
|`VibratorManager` (API 31+)|Forma moderna de obtener el vibrador; en versiones menores se usa `Vibrator` clásico.|
|`VibrationEffect.createWaveform(longArrayOf(0, 120), -1)`|Patrón: espera 0 ms, vibra 120 ms. El `-1` significa "no repetir".|
|`LaunchedEffect(estado.aciertos)`|Se dispara **solo cuando cambian los aciertos**: cada acierto = un pulso.|
|`LaunchedEffect(estado.bloqueado)`|`bloqueado` pasa a `true` cuando el par no coincide: doble pulso.|
|`if (!carta.revelada) decirPalabra(...)`|Solo pronuncia si la carta estaba **boca abajo**; no repite el audio al tocar una carta ya descubierta.|

## 5. Puntos importantes (¡memoriza!)

1. **TTS no necesita permisos.** Solo el vibrador requiere `VIBRATE`, y es permiso *normal* (automático).

2. El constructor de `TextToSpeech` es **asíncrono**: nunca llames `speak()` antes de que el callback confirme el estado.

3. **Verifica el idioma con `isLanguageAvailable()`** antes de fijarlo; los dispositivos pueden no tener datos de turco. Ten siempre un *fallback*.

4. **Libera el motor** con `shutdown()` en `onDispose` del `DisposableEffect`. Un TTS sin liberar sigue ocupando memoria y puede mantener un proceso de voz activo.

5. `VibrationEffect` requiere **API 26+** y `VibratorManager` requiere **API 31+**: con `minSdk` menor, siempre usa `Build.VERSION.SDK_INT` para ramificar.

6. En Compose, observa los **cambios de estado** con `LaunchedEffect` para disparar feedback, en vez de meter efectos dentro del ViewModel.

## 6. (Avanzado) Extender la voz a las Tarjetas de vocabulario

El mismo patrón sirve para `TarjetasScreen`: al tocar la tarjeta (que ya gira entre turco y español), basta con pronunciar lo que se muestra:

```kotlin
Card(
    modifier = Modifier
        .fillMaxWidth()
        .clickable {
            mostrarEspanol = !mostrarEspanol
            val texto = if (mostrarEspanol) palabraActual.espanol else palabraActual.turco
            val locale = if (mostrarEspanol) Locale.forLanguageTag("es") else Locale.forLanguageTag("tr")
            decirPalabra(texto, locale)
        }
)
```

Como se repite la lógica de "hablar según locale", lo ideal es extraer un **reutilizable** `rememberTts()` o una clase `Hablador` que envuelva el `TextToSpeech` y pueda vivir en varias pantallas.

**Otro recurso nativo relacionado:** `SpeechRecognizer` (voz a texto) permitiría juegos de **dictado**: la app dice "Kitap" y el jugador elige o escribe la traducción. Requiere el permiso `RECORD_AUDIO` (peligroso, se pide en runtime) — candidato perfecto para una Guía 15.

## 7. Reto / Actividad para el estudiante

1. Agrega un **botón de altavoz** 🔊 en cada carta revelada para volver a escuchar la palabra sin tener que taparla.

2. Cambia el patrón de **victoria final**: cuando `estado.terminado == true`, haz que el móvil vibre un patrón festivo (por ejemplo: `longArrayOf(0, 100, 100, 100, 100, 200)`).

3. Agrega un botón **"Pronunciar par"** que diga la palabra en turco y luego, con un pequeño `delay`, la traducción en español.

4. Investiga y responde: ¿qué diferencia hay entre `QUEUE_FLUSH` y `QUEUE_ADD`? ¿Cuál conviene en este juego y por qué?

5. Investiga: ¿cómo se solicitaría el permiso `RECORD_AUDIO` en tiempo de ejecución para un futuro reconocimiento de voz?

## 8. Referencias

- Documentación oficial de Android: _"Text-to-Speech overview"_ — developer.android.com/guide/topics/txt-tts

- Documentación oficial de Android: _"Haptics"_ — developer.android.com/develop/ui/views/touch-and-input/haptics

- Documentación oficial de Android: _"Vibrator"_ — developer.android.com/reference/android/os/Vibrator

- Documentación de Jetpack Compose: developer.android.com/develop/ui/compose
