# GUÍA 15: Detectando errores antes de que ocurran — Testea tu App Móvil

**Institución:** Duoc UC — Escuela de Informática y Telecomunicaciones

**Asignatura:** Desarrollo de Aplicaciones Móviles (`DSY1105`)

**Experiencia de Aprendizaje:** EA3: Desarrolla una aplicación móvil, integrando back end y front end, dejándola disponible para una posterior publicación

**Tiempo:** 2 horas

**Modalidad de Trabajo:** Parejas

**Indicadores de logro:** IL3.2

## Antecedentes generales

Esta actividad busca que implementes pruebas unitarias en una aplicación móvil desarrollada con **Kotlin** y **Jetpack Compose (Material 3)**, validando tanto la lógica de negocio como la interfaz de usuario.

Su propósito es que apliques una estrategia de **testing híbrido**, utilizando **Kotest** para los `ViewModel` y la lógica de repositorio, y **JUnit 5** junto a **Compose UI Test** para validar componentes visuales. Además, deberás incorporar herramientas modernas como **MockK** para simular dependencias y `kotlinx-coroutines-test` para testear comportamientos asincrónicos con corrutinas, todo dentro de una estructura organizada según el patrón arquitectónico **MVVM**.

## Requerimientos para esta actividad

Para el desarrollo de esta actividad deberás disponer de:

* Android Studio actualizado
* Conexión a internet
* Cuenta activa en GitHub
* Cuenta activa en Trello
* Conocimiento básico de `ViewModel` y `Composables`
* Tener una aplicación ya desarrollada (puede ser la de consumo de API REST)

## Actividad

Esta actividad consiste en implementar un conjunto de pruebas unitarias y pruebas de UI sobre la aplicación móvil ya desarrollada, aplicando una estrategia de testing híbrido. Podrán verificar que el código funciona correctamente sin necesidad de ejecutar la app manualmente, utilizando herramientas modernas y actuales del ecosistema de desarrollo Android.

## Parte 1 - Configuración del entorno de pruebas

1. Abrir tu proyecto anterior en Android Studio.
2. Verifica que tengas las siguientes carpetas dentro del módulo `main/`:
   * `ui/` → `screens/`
   * `viewmodel/`
   * `data/` → `model/` y `remote/`
   * `repository/`
3. Crear un Device Manager para poder ejecutar la app.
4. Dentro de `src/test/java/` crearás pruebas para lógica.
5. Dentro de `src/androidTest/java/` crearás pruebas de UI.
6. Ejecutar y ver la app en el dispositivo.

## Parte 2 - Configuración de librerías y dependencias

1. Abre el archivo `build.gradle.kts` (Module :app) y agrega las dependencias actualizadas:

```kotlin
// Kotest
testImplementation("io.kotest:kotest-runner-junit5:5.8.0")
testImplementation("io.kotest:kotest-assertions-core:5.8.0")

// JUnit 5
testImplementation("org.junit.jupiter:junit-jupiter:5.10.0")

// MockK
testImplementation("io.mockk:mockk:1.13.10")

// Compose UI Test
androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.6.2")
debugImplementation("androidx.compose.ui:ui-test-manifest:1.6.2")
```

2. Configura el uso de **JUnit 5** dentro del mismo archivo `build.gradle.kts` (Module :app):

```kotlin
dependencies {
    // Compose UI Test
    androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.6.2")
    debugImplementation("androidx.compose.ui:ui-test-manifest:1.6.2")

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

// Obligatorio para usar JUnit 5
tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
```

**Documentación de apoyo:**

* [Guía oficial de Compose Testing](https://developer.android.com/jetpack/compose/testing)
* [Kotest para Kotlin](https://kotest.io/docs/framework/overview.html)

## Parte 3 - Implementación del entorno colaborativo

1. Usa el mismo repositorio anterior.
2. Realiza un primer commit con el mensaje:
   ```text
   Creación de unit test
   ```
3. Crea un tablero en Trello con al menos estas listas:
   * **Por hacer**
   * **En curso**
   * **Finalizado**
4. Asigna tareas reales para esta semana y vincula capturas en el repositorio.

**Guías de apoyo:**

* [Crear repositorio en GitHub](https://docs.github.com/es/repositories/creating-and-managing-repositories/creating-a-new-repository)
* [Crear tablero en Trello](https://trello.com/guide/trello-101)

## Parte 4 - Prueba unitaria con Kotest + MockK

> **Nota importante:** En Kotlin las clases y métodos son `final` por defecto. Para poder heredar y sobrescribir métodos en las pruebas siguientes, asegúrate de marcar `PostViewModel`, `PostRepository` y sus métodos/propiedades correspondientes (`_postList`, `postList`, `fetchPosts()`, `getPosts()`) con los modificadores `open` y `protected` según corresponda.

### 1. Prueba unitaria para `PostViewModel.kt` (`PostViewModelTest.kt`)

Crear el archivo `PostViewModelTest.kt` dentro de `src/test/java/com/example/apirest/`:

```kotlin
package com.example.apirest

import com.example.apirest.data.model.Post
import com.example.apirest.viewmodel.PostViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class PostViewModelTest : StringSpec({

    "postList debe contener los datos esperados después de fetchPosts()" {
        // Creamos una subclase falsa de PostViewModel que sobrescribe el repositorio
        val fakePosts = listOf(
            Post(userId = 1, id = 1, title = "Título 1", body = "Contenido 1"),
            Post(userId = 2, id = 2, title = "Título 2", body = "Contenido 2")
        )

        val testViewModel = object : PostViewModel() {
            override fun fetchPosts() {
                _postList.value = fakePosts
            }
        }

        runTest {
            testViewModel.fetchPosts()
            testViewModel.postList.value shouldContainExactly fakePosts
        }
    }
})
```

### 2. Prueba unitaria para `PostRepository.kt` (`PostRepositoryTest.kt`)

Crear el archivo `PostRepositoryTest.kt` dentro de `src/test/java/com/example/apirest/`:

```kotlin
package com.example.apirest

import com.example.apirest.data.model.Post
import com.example.apirest.data.remote.ApiService
import com.example.apirest.repository.PostRepository
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest

// Creamos una subclase de PostRepository para poder inyectar el ApiService manualmente
class TestablePostRepository(private val testApi: ApiService) : PostRepository() {
    override suspend fun getPosts(): List<Post> {
        return testApi.getPosts()
    }
}

class PostRepositoryTest : StringSpec({

    "getPosts() debe retornar una lista de posts simulada" {
        // 1. Simulamos el resultado de la API
        val fakePosts = listOf(
            Post(userId = 1, id = 1, title = "Título 1", body = "Cuerpo 1"),
            Post(userId = 2, id = 2, title = "Título 2", body = "Cuerpo 2")
        )

        // 2. Creamos un mock de ApiService
        val mockApi = mockk<ApiService>()
        coEvery { mockApi.getPosts() } returns fakePosts

        // 3. Usamos la clase de test inyectando el mock
        val repo = TestablePostRepository(testApi = mockApi)

        // 4. Ejecutamos el test
        runTest {
            val result = repo.getPosts()
            result shouldContainExactly fakePosts
        }
    }
})
```

## Parte 5 - Prueba de UI con JUnit y Compose

### 1. Prueba de UI para `PostScreen.kt` (`PostScreenTest.kt`)

Crear el archivo `PostScreenTest.kt` dentro de `src/androidTest/java/com/example/apirest/`:

```kotlin
package com.example.apirest

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.apirest.data.model.Post
import com.example.apirest.ui.screens.PostScreen
import com.example.apirest.viewmodel.PostViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test

class PostScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun el_titulo_de_post_debe_aparecer_en_pantalla() {
        // Simulamos los datos que el ViewModel entregaría
        val fakePosts = listOf(
            Post(userId = 1, id = 1, title = "Título 1", body = "Contenido 1"),
            Post(userId = 2, id = 2, title = "Título 2", body = "Contenido 2")
        )

        // Subclase falsa de PostViewModel con StateFlow simulado
        val fakeViewModel = object : PostViewModel() {
            override val postList = MutableStateFlow(fakePosts)
        }

        // Renderizamos el PostScreen con el ViewModel falso
        composeRule.setContent {
            PostScreen(viewModel = fakeViewModel)
        }

        // Validamos que los títulos se muestran correctamente en la UI
        composeRule.onNodeWithText("Título: Título 1").assertIsDisplayed()
        composeRule.onNodeWithText("Título: Título 2").assertIsDisplayed()
    }
}
```

## Parte 6 - Ejecución y validación de pruebas

1. Corre los tests desde la vista **"Run Tests"** en Android Studio (haciendo clic derecho sobre el paquete de pruebas y seleccionando `Run 'Tests in ...'` o presionando `Ctrl + Shift + F10`).
2. Revisa que todos los casos pasen correctamente (`BUILD SUCCESSFUL` y todos los tests marcados en verde). En caso contrario, investiga y aplica la solución.
3. **Reflexiona:** ¿qué errores detectaste? ¿qué aprendiste sobre la lógica de tu app?
4. Recuerda apoyar las tareas de **Trello** con capturas de pantalla de la consola de las pruebas unitarias.