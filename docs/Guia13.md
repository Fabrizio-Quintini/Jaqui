# Guía 13 — Integrando el Recurso Nativo de Cámara 

**Asignatura:** Aplicaciones Móviles **Tema:** Uso de recursos nativos del dispositivo (cámara) **Stack:** Android nativo · Kotlin · Jetpack Compose **Enfoque:** Abrir la cámara del sistema mediante Intent (ACTION_IMAGE_CAPTURE) 

## 1. Objetivo de la guía 

Al terminar esta guía serás capaz de: 

1. Explicar qué es un **recurso nativo** y por qué se integra mediante _Intents_ . 

2. Abrir la **cámara del sistema** desde una app Compose sin programar la cámara desde cero. 

3. Recibir la **foto capturada** y mostrarla en la interfaz. 

4. Conocer la diferencia entre capturar una _miniatura_ y guardar una foto en **resolución completa** . 

**Ejemplo de uso:** en un sistema de estacionamientos, esta funcionalidad serviría, por ejemplo, para **fotografiar el vehículo al momento del ingreso** y dejar registro visual en el ticket. 

## 2. Conceptos clave 

### 2.1 ¿Qué es un "recurso nativo"? 

Los _recursos nativos_ son capacidades del dispositivo (cámara, GPS, acelerómetro, contactos, etc.) que viven **fuera de tu app** . En lugar de reescribirlas, Android te permite **delegar** esa tarea a una app del sistema mediante un Intent. 

### 2.2 ¿Qué es un Intent? 

Un Intent es un **mensaje** que le pide al sistema operativo que realice una acción (o abra otra app). Cuando usas: 

Kotlin Intent(MediaStore.ACTION_IMAGE_CAPTURE) 

le estás diciendo a Android: _"abre la app de cámara para tomar una foto y devuélveme el resultado"_ . 

### 2.3 La API moderna: ActivityResult 

Desde hace varias versiones, Android recomienda usar la API de **ActivityResult** en lugar del antiguo startActivityForResult. En Compose usamos: 

Kotlin rememberLauncherForActivityResult(contract = ...) { resultado -> ... } 

La _contract_ ActivityResultContracts.TakePicturePreview() **usa internamente** el Intent ACTION_IMAGE_CAPTURE y te devuelve un Bitmap (la foto en tamaño reducido). 

### 2.4 ¿Necesito permiso de cámara? 

- **Si solo abres la cámara del sistema con Intent: NO** necesitas el permiso CAMERA. La app de cámara del sistema se encarga de todo. 

- **Si tu app mostrara la cámara "en vivo" (CameraX):** ahí **sí** necesitarías declarar y solicitar el permiso en tiempo de ejecución. 

**Regla de oro:** no declares android.permission.CAMERA en el AndroidManifest.xml si vas a usar la cámara solo mediante Intent. Si lo declaras, Android te exigirá pedirlo en tiempo de ejecución. 

## 3. Paso a paso 

Paso 1 — Crear el proyecto 

En Android Studio: 

1. File `→` New `→` New Project. 

2. Selecciona la plantilla **Empty Activity** . 

3. **Name:** Guia13 · **Package:** cl.duoc.guia13. 

4. **Language:** Kotlin · **Minimum SDK:** API 24. 

5. Clic en **Finish** . 

### Paso 2 — Verificar el build.gradle.kts de la app 

Asegúrate de tener activadas las dependencias de Compose. Tu archivo app/build.gradle.kts debe verse así (fragmento clave): 

Kotlin plugins { id("com.android.application") id("org.jetbrains.kotlin.plugin.compose") } android { namespace = "cl.duoc.guia13" compileSdk = 37 defaultConfig { applicationId = "cl.duoc.guia13" minSdk = 24 targetSdk = 37 versionCode = 1 versionName = "1.0" } compileOptions { sourceCompatibility = JavaVersion.VERSION_17 targetCompatibility = JavaVersion.VERSION_17 } buildFeatures { compose = true } } dependencies { implementation(platform("androidx.compose:compose-bom:2026.02.01")) implementation("androidx.activity:activity-compose:1.8.2") implementation("androidx.core:core-ktx:1.16.0") implementation("androidx.compose.ui:ui") implementation("androidx.compose.material3:material3") implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4") } 

**Nota sobre versiones de AGP:** a partir del **Android Gradle Plugin 9.0** , el soporte de Kotlin viene **integrado** y **ya no se aplica** el plugin 

org.jetbrains.kotlin.android (aplicarlo produce un error de _"extension 'kotlin' ya registrada"_ ). Si usas una versión anterior (AGP 8.x / Android Studio más 

antiguo), deberás **agregar** la línea id("org.jetbrains.kotlin.android") en plugins. 

Paso 3 — Declarar la _feature_ en el AndroidManifest.xml 

No necesitas permiso, pero es buena práctica declarar que la app **puede** usar cámara (sin que sea obligatoria): 

XML <manifest xmlns:android="http://schemas.android.com/apk/res/android"> <!-- Opcional: la app usa cámara, pero puede funcionar sin ella --> <uses-feature android:name="android.hardware.camera" android:required="false" /> <application ...> <activity android:name=".MainActivity" android:exported="true"> <intent-filter> <action android:name="android.intent.action.MAIN" /> <category android:name="android.intent.category.LAUNCHER" /> </intent-filter> </activity> </application> </manifest> 

Paso 4 — Código completo de MainActivity.kt 

Reemplaza el contenido de MainActivity.kt con lo siguiente: 

Kotlin package cl.duoc.guia13 import android.graphics.Bitmap import android.os.Bundle import androidx.activity.ComponentActivity import androidx.activity.compose.rememberLauncherForActivityResult import androidx.activity.compose.setContent import androidx.activity.result.contract.ActivityResultContracts import androidx.compose.foundation.Image import androidx.compose.foundation.layout.Arrangement import androidx.compose.foundation.layout.Column import androidx.compose.foundation.layout.Spacer 

import androidx.compose.foundation.layout.fillMaxSize import androidx.compose.foundation.layout.fillMaxWidth import androidx.compose.foundation.layout.height import androidx.compose.foundation.layout.padding import androidx.compose.material3.Button import androidx.compose.material3.MaterialTheme import androidx.compose.material3.Scaffold import androidx.compose.material3.Surface import androidx.compose.material3.Text import androidx.compose.material3.TopAppBar import androidx.compose.runtime.Composable import androidx.compose.runtime.getValue import androidx.compose.runtime.mutableStateOf import androidx.compose.runtime.remember import androidx.compose.runtime.setValue import androidx.compose.ui.Alignment import androidx.compose.ui.Modifier import androidx.compose.ui.graphics.asImageBitmap import androidx.compose.ui.unit.dp class MainActivity : ComponentActivity() { override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState) setContent { Guia13Theme { Surface( modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background ) { PantallaCamara() } } } } } @Composable fun PantallaCamara() { // 1. Estado que guarda la foto capturada (null = aún no hay foto) var foto by remember { mutableStateOf<Bitmap?>(null) } // 2. Lanzador que abre la cámara del sistema y recibe el resultado val lanzarCamara = rememberLauncherForActivityResult( contract = ActivityResultContracts.TakePicturePreview() ) { imagen: Bitmap? -> foto = imagen // 3. Al volver, guardamos la foto en el estado } 

Scaffold( topBar = { TopAppBar(title = { Text("Cámara") }) } ) { padding -> Column( modifier = Modifier .fillMaxSize() .padding(padding) .padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center ) { if (foto == null) { Text( text = "Aún no has tomado una foto", style = MaterialTheme.typography.bodyLarge ) } else { Image( bitmap = foto!!.asImageBitmap(), contentDescription = "Foto capturada", modifier = Modifier .fillMaxWidth() .weight(1f) ) } Spacer(modifier = Modifier.height(16.dp)) Button(onClick = { lanzarCamara.launch(null) }) { Text("Tomar foto") } } } } 

Paso 5 — Ejecutar la app 

1. Conecta un dispositivo o lanza un emulador. 

2. Pulsa el botón **Run** ▶ . 

3. Pulsa **"Tomar foto"** , captura con la cámara y confirma. 

4. La foto debería aparecer dentro de tu app. 

## 4. Explicación línea por línea 

|**Código**|**Qué hace**|
|---|---|
|var foto by remember {<br>mutableStateOf<Bitmap?>(null) }|Crea un estado reactivo que guarda la foto. Al<br>cambiar, Compose**redibuja**la UI.|
|rememberLauncherForActivityResult(..<br>.)|Crea el lanzador que abrirá la cámara. Solo se<br>crea una vez (porremember).|
|ActivityResultContracts.TakePictureP<br>review()|La_contract_que internamente lanza<br>ACTION_IMAGE_CAPTUREy devuelve un<br>Bitmap.|
|{ imagen: Bitmap? -> foto = imagen }|_Callback_que se ejecuta cuando el usuario<br>termina de tomar la foto.|
|lanzarCamara.launch(null)|Dispara el lanzador. Elnulles porque esta<br>contract no necesita datos de entrada.|
|foto!!.asImageBitmap()|Convierte elBitmapde Android en un<br>ImageBitmapde Compose para mostrarlo.|
|.weight(1f)|Hace que la imagen ocupe el espacio<br>disponible, dejando el botón abajo.|



## 5. Puntos importantes (¡memoriza!) 

1. **No programas la cámara** : la app de cámara del sistema hace el trabajo por ti. 

2. **Sin permiso CAMERA** al usar Intent. Declararlo innecesariamente te obliga a pedirlo en runtime. 

3. TakePicturePreview() devuelve una **miniatura** (Bitmap). Es la opción más simple. 

4. El resultado llega **asíncrono** : la foto aparece solo después de que el usuario confirma la captura. 

5. Maneja el caso foto == null (cuando el usuario **cancela** la cámara, el callback recibe null). 

## 6. (Avanzado) Guardar la foto en resolución completa 

La miniatura sirve para mostrar, pero pierde calidad. Si necesitas **guardar la foto completa** en el almacenamiento de la app, debes: 

1. Crear un archivo vacío en el almacenamiento interno de la app. 

2. Generar un Uri mediante **FileProvider** . 

3. Usar la contract ActivityResultContracts.TakePicture() (que devuelve Boolean). 

4. Conceder permiso de escritura a la app de cámara con Intent.FLAG_GRANT_WRITE_URI_PERMISSION. 

#### **Esquema resumido:** 

Kotlin // 1. Crear el archivo donde se guardará la foto val file = File.createTempFile("foto_", ".jpg", filesDir) // 2. Obtener el URI "seguro" con FileProvider val uri = FileProvider.getUriForFile( this, "${packageName}.fileprovider", file ) // 3. Lanzar la cámara pasándole el URI de destino val lanzar = rememberLauncherForActivityResult( contract = ActivityResultContracts.TakePicture() ) { guardada -> if (guardada) { /* mostrar/guardar file */ } } lanzar.launch(uri) 

Esto requiere agregar el FileProvider al manifest y una carpeta res/xml/file_paths.xml. Lo veremos con detalle en una guía posterior. 

## 7. Reto / Actividad para el estudiante 

1. Agrega un Text que muestre el **tamaño** de la foto capturada (foto?.width × foto?.height). 

2. Agrega un segundo Button **"Eliminar foto"** que vuelva a poner foto = null. 

3. Deshabilita el botón **"Tomar foto"** mientras ya exista una foto (enabled = foto == null). 

4. Investiga y responde: ¿qué diferencia hay entre TakePicturePreview() y TakePicture()? 

## 8. Referencias 

- Documentación oficial de Android: _"Taking photos"_ — developer.android.com/training/camera/photobasics 

- Guía de ActivityResult: developer.android.com/training/basics/intents/result 

- Documentación de Jetpack Compose: developer.android.com/develop/ui/compose 

