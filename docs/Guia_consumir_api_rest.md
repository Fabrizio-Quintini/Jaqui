# GUÍA 14: Consumiendo una API Rest

**Institución:** Duoc UC — Escuela de Informática y Telecomunicaciones  
**Asignatura:** Desarrollo de Aplicaciones Móviles (`DSY1105`)  
**Experiencia de Aprendizaje:** EA3: Desarrolla una aplicación móvil, integrando back end y front end, dejándola disponible para una posterior publicación  
**Tiempo:** 2 horas  
**Modalidad de Trabajo:** Parejas  
**Indicadores de logro:** IL3.1  

---

## Antecedentes generales

Esta actividad busca que implementes el consumo de datos desde una API REST externa, estructurando el proyecto con **Retrofit** y **Jetpack Compose**.

Su propósito es que apliques el patrón arquitectónico **MVVM** y utilices herramientas colaborativas como **GitHub** y **Trello** para gestionar el desarrollo en equipo, promoviendo buenas prácticas de organización, trazabilidad y trabajo colaborativo en entornos de desarrollo móvil profesional.

## Requerimientos para esta actividad

Para el desarrollo de esta actividad deberás disponer de:

- Android Studio actualizado
- Conexión a internet
- Cuenta activa en GitHub
- Cuenta activa en Trello
- Conocimientos de uso de Trello y GitHub

## Actividad

Esta actividad consiste en desarrollar un ejemplo práctico de consumo de datos desde una API REST externa, utilizando Retrofit como cliente HTTP y estructurando el proyecto con Jetpack Compose bajo el patrón arquitectónico MVVM. Implementarán esta solución en Android Studio, siguiendo buenas prácticas de desarrollo moderno. Además, se deben incorporar herramientas colaborativas como GitHub y Trello para organizar las tareas del equipo y garantizar la trazabilidad del trabajo durante toda la experiencia de aprendizaje.

---

## Parte 1 - Configuración del proyecto Compose con MVVM

1. Crear un nuevo proyecto en Android Studio utilizando la plantilla **"Empty Compose Activity"**.
2. Definir el nombre del proyecto según la convención: `AppNombre_GrupoX`.
3. Crear las siguientes carpetas dentro del módulo `main`:
   - `ui/` → `screens/`
   - `viewmodel/`
   - `data/` → `model/` y `remote/`
   - `repository/`
4. Crear un Device Manager para poder ejecutar la app.
5. Ejecutar y ver la app en el dispositivo.

**Guía oficial en Android:**
- [Crear un proyecto en Android Studio](https://developer.android.com/studio/projects/create-project)
- [Configuración de Jetpack Compose](https://developer.android.com/jetpack/compose/setup)

---

## Parte 2 - Configuración de librerías y dependencias

1. Abre el archivo `build.gradle` (app) y agrega las dependencias actualizadas:

```kotlin
// Jetpack Compose y Material 3 (versión 2025)
implementation("androidx.activity:activity-compose:1.9.0")
implementation("androidx.compose.material3:material3:1.3.0")
implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")

// Retrofit y Gson Converter
implementation("com.squareup.retrofit2:retrofit:2.11.0")
implementation("com.squareup.retrofit2:converter-gson:2.11.0")

// Corrutinas para trabajo asincrónico
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0")
```

2. Sincroniza el proyecto y asegúrate de que todas las dependencias se descargan correctamente.

**Documentación de apoyo:**
- [Guía Retrofit](https://square.github.io/retrofit/)
- [Corrutinas en Kotlin](https://kotlinlang.org/docs/coroutines-overview.html)

---

## Parte 3 - Implementación del entorno colaborativo

1. Crea un repositorio privado en GitHub con el mismo nombre del proyecto.
2. Agrega a tu pareja y a tu docente como colaboradores.
3. Realiza un primer commit con el mensaje:
   ```text
   Inicio de proyecto + estructura base para consumo de API REST
   ```
4. Crea un tablero en Trello con al menos estas listas:
   - **Por hacer**
   - **En curso**
   - **Finalizado**
5. Asigna tareas reales para esta semana y vincula capturas en el repositorio.

**Guías de apoyo:**
- [Crear repositorio en GitHub](https://docs.github.com/es/repositories/creating-and-managing-repositories/creating-a-new-repository)
- [Crear tablero en Trello](https://trello.com/guide/trello-101)

---

## Parte 4 - Desarrollo de la funcionalidad con Retrofit y Jetpack Compose

### 1. Permiso de acceso a internet

Asegúrate de otorgar el permiso de acceso a internet de la aplicación en el archivo `AndroidManifest.xml`:

```xml
<!-- Permiso necesario para hacer peticiones HTTP -->
<uses-permission android:name="android.permission.INTERNET" />
```

### 2. Modelo de datos (`Post.kt`)

Crear el archivo `Post.kt` dentro del paquete `data.model`:

```kotlin
package com.example.apirest.data.model

// Esta clase representa un post obtenido desde la API
data class Post(
    val userId: Int,   // ID del usuario que creó el post
    val id: Int,       // ID del post
    val title: String, // Título del post
    val body: String   // Cuerpo o contenido del post
)
```

### 3. Interfaz de servicio (`ApiService.kt`)

Crear la interfaz `ApiService.kt` dentro del paquete `data.remote`:

```kotlin
package com.example.apirest.data.remote

import com.example.apirest.data.model.Post
import retrofit2.http.GET

// Esta interfaz define los endpoints HTTP
interface ApiService {

    // Define una solicitud GET al endpoint /posts
    @GET("/posts")
    suspend fun getPosts(): List<Post>
}
```

### 4. Instancia de Retrofit (`RetrofitInstance.kt`)

Crear `RetrofitInstance.kt` dentro del paquete `data.remote`:

```kotlin
package com.example.apirest.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// Singleton que contiene la configuración de Retrofit
object RetrofitInstance {

    // Se instancia el servicio de la API una sola vez
    val api: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://jsonplaceholder.typicode.com") // URL base de la API
            .addConverterFactory(GsonConverterFactory.create()) // Conversor JSON
            .build()
            .create(ApiService::class.java) // Implementa la interfaz ApiService
    }
}
```

### 5. Repositorio (`PostRepository.kt`)

Crear `PostRepository.kt` dentro del paquete `repository`:

```kotlin
package com.example.apirest.repository

import com.example.apirest.data.model.Post
import com.example.apirest.data.remote.RetrofitInstance

// Este repositorio se encarga de acceder a los datos usando Retrofit
class PostRepository {

    // Función que obtiene los posts desde la API
    suspend fun getPosts(): List<Post> {
        return RetrofitInstance.api.getPosts()
    }
}
```

### 6. ViewModel (`PostViewModel.kt`)

Crear `PostViewModel.kt` dentro del paquete `viewmodel`:

```kotlin
package com.example.apirest.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.apirest.data.model.Post
import com.example.apirest.repository.PostRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// ViewModel que mantiene el estado de los datos obtenidos
class PostViewModel : ViewModel() {

    private val repository = PostRepository()

    // Flujo mutable que contiene la lista de posts
    private val _postList = MutableStateFlow<List<Post>>(emptyList())

    // Flujo público de solo lectura
    val postList: StateFlow<List<Post>> = _postList

    // Se llama automáticamente al iniciar
    init {
        fetchPosts()
    }

    // Función que obtiene los datos en segundo plano
    private fun fetchPosts() {
        viewModelScope.launch {
            try {
                _postList.value = repository.getPosts()
            } catch (e: Exception) {
                println("Error al obtener datos: ${e.localizedMessage}")
            }
        }
    }
}
```

### 7. Pantalla principal (`PostScreen.kt`)

Crear `PostScreen.kt` dentro del paquete `ui.screens`:

```kotlin
package com.example.apirest.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.apirest.viewmodel.PostViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostScreen(viewModel: PostViewModel) {
    // Observamos el flujo de datos del ViewModel
    val posts = viewModel.postList.collectAsState().value

    // Scaffold con TopAppBar
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Listado de Posts") }
            )
        }
    ) { innerPadding ->
        // Aplicamos el padding de seguridad del sistema
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding) // Esto garantiza el uso de edge-to-edge
        ) {
            // Lista de publicaciones
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(all = 16.dp) // Espaciado interior del contenido
            ) {
                items(posts) { post ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(all = 16.dp)) {
                            Text(
                                text = "Título: ${post.title}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = post.body,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}
```

### 8. Actividad principal (`MainActivity.kt`)

Modificar `MainActivity.kt` para que la app se inicie en la pantalla creada:

```kotlin
package com.example.apirest

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat // 👉 Necesario para edge-to-edge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.apirest.ui.screens.PostScreen
import com.example.apirest.ui.theme.ApiRestTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Permite que la app dibuje contenido debajo de las barras del sistema
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Aquí inicia Jetpack Compose
        setContent {
            // Aplicamos el tema Material 3
            ApiRestTheme {
                // Inyectamos el ViewModel
                val postViewModel: com.example.apirest.viewmodel.PostViewModel = viewModel()

                // Llamamos a la pantalla principal y pasamos el ViewModel
                PostScreen(viewModel = postViewModel)
            }
        }
    }
}
```

### 9. Pasos finales y extensión

9. Desarrollar las codificaciones asociadas a la siguiente API Rest pública: [https://jsonplaceholder.typicode.com/](https://jsonplaceholder.typicode.com/). Específicamente a los `posts`.
10. Ejecutar la aplicación y comprobar su funcionamiento.
11. Investiga cómo integrar los otros métodos HTTP (`POST`, `PUT`, `DELETE`) y construye.