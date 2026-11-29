# Guion para la presentación — Jaqui

Guion slide por slide para `Presentacion_Jaqui.pptx`. No leerlo: usarlo como disparador. Adaptado a la pauta de evaluación, sin microservicios ni Trello.

> **Antes de proyectar:** completar nombres/roles en la slide 1. Tener emulador con APK release, terminal con comandos listos y Android Studio abierto en `C:\Users\saabm\StudioProjects\Jaqui`.

---

## Slide 1 — Portada (15 s)

**Decir:**
> "Buenas. Soy Javi y esta es Jaqui, una app Android nativa para practicar turco jugando. Voy a demostrar el funcionamiento completo, explicar la arquitectura y persistencia, hacer una modificación en vivo, ejecutar pruebas unitarias, explicar el APK firmado y mostrar mi participación técnica en GitHub."

**Corte:** *"Empiezo por la app funcionando."*

---

## Slide 2 — IE 3.1.1: Funcionamiento completo (2 min)

**Objetivo de la pauta:** demostrar funcionamiento completo y validar interacción correcta entre interfaz y capa de datos.

**Acción en emulador:**
1. **Inicio** → mostrar opciones invitado / login / registro.
2. **Registro** → ingresar dato inválido y mostrar validación por campo; luego registrar usuario válido.
3. **Login** → credencial incorrecta y luego correcta; mostrar `popUpTo` al menú.
4. **Tarjetas** → voltear tarjeta, reproducir TTS turco/español, avanzar. Señalar contador "Tarjeta X de 16" y etiqueta "Vocabulario incluido · funciona sin internet".
5. **Quiz** → responder bien/mal, mostrar puntaje y mensaje.
6. **Memoria** → emparejar cartas, mencionar vibración y cronómetro.
7. **Posts (API pública)** → mostrar carga/listado; si hay tiempo, mostrar manejo de error/reintento.

**Decir:**
> "La interfaz está en Jetpack Compose. Cada pantalla observa un `StateFlow` expuesto por su ViewModel con `collectAsState()`. El ViewModel no toca la UI directamente: actualiza estado y la UI se recompone. Cuando hay datos, el ViewModel llama al repositorio; el repositorio responde desde DataStore, catálogo incluido o API externa, y el resultado vuelve como estado a la pantalla."

**Evidencia en código (abrir solo si piden):** `navigation/AppNavigation.kt`, `ui/screens/TarjetasScreen.kt`, `viewmodel/TarjetasViewModel.kt`, `repository/ContenidoRepository.kt`.

**Corte:** *"Ahora explico cómo está organizada esa lógica por dentro."*

---

## Slide 3 — IE 3.1.2: Estructura, lógica y funcionamiento de la capa de datos (1.5 min)

**Objetivo de la pauta:** explicar estructura, lógica y funcionamiento de la capa de datos/persistencia (adaptado: sin microservicios).

**Decir:**
> "Uso MVVM por capas. La View renderiza estado; el ViewModel contiene la lógica y usa corrutinas; el repositorio abstrae el origen de datos; y abajo están DataStore, catálogo incluido y Retrofit para APIs externas."

**Mostrar diagrama/tabla:**

| Capa | Archivo clave | Responsabilidad |
|---|---|---|
| UI | `ui/screens/*.kt` | Renderiza estado, dispara eventos |
| ViewModel | `viewmodel/*ViewModel.kt` | Estado `StateFlow`, validación, lógica |
| Repositorio | `repository/*Repository.kt` | Orquesta datos, devuelve `Result`/estado |
| Modelo | `model/*` | `Palabra`, `UiState`, `VocabularioTransporte` |
| Persistencia local | `data/local/JaquiDataStore.kt` | Usuarios, índice tarjeta, caché palabras |
| API externa | `data/remote/ApiConfig.kt`, `ApiService.kt` | Retrofit: JSONPlaceholder, Google Translate, MyMemory |

**Explicar persistencia:**
> "DataStore guarda tres claves: `usuarios` como JSON, `indice_tarjeta` como Int y `palabras_cache` como JSON. `AuthRepository` registra y verifica credenciales contra DataStore. `ContenidoRepository` entrega el catálogo de `VocabularioTransporte` y guarda copia en caché. `TraduccionRepository` intenta Google Translate, luego MyMemory, y si falla la red usa la copia local. Así la app tiene persistencia local y consumo de APIs externas reales."

**Corte:** *"Con eso claro, voy al cambio en vivo."*

---

## Slide 4 — IE 3.1.3: Modificación en tiempo real (3–4 min, 40%)

**Objetivo de la pauta:** modificar en vivo una funcionalidad que afecta comportamiento de la app y su capa de datos/persistencia, evidenciando dominio técnico.

### Cambio elegido: agregar palabra al vocabulario incluido

**Antes de tocar código, decir:**
> "Voy a modificar una funcionalidad de datos. El catálogo de vocabulario vive en `VocabularioTransporte.kt`. Ese dato lo consume `ContenidoRepository`, se guarda como caché en DataStore y lo muestra la pantalla Tarjetas. También lo cubre una prueba unitaria. Voy a agregar una palabra nueva y validar el efecto completo."

### Paso 1 — Mostrar estado actual
- En app: abrir Tarjetas y mostrar "Tarjeta X de 16" (o el valor actual antes del cambio de demo si preparaste un estado previo). 
- En código: abrir `model/VocabularioTransporte.kt` y mostrar la lista `palabras`.

### Paso 2 — Hacer el cambio en vivo
Agregar:
```kotlin
Palabra("🚕", "Taksi", "Taxi"),
```

**Decir mientras editas:**
> "Estoy modificando el modelo, que es la fuente de datos del catálogo. No toco la UI ni la navegación; la UI ya está preparada para renderizar la lista que entregue el repositorio."

### Paso 3 — Mostrar impacto en prueba
Abrir `ContenidoRepositoryTest.kt` y explicar:
> "Esta prueba esperaba el tamaño anterior. La actualizo para validar el nuevo comportamiento: el repositorio debe entregar el catálogo completo, conservar origen 'vocabulario incluido' y contener Taksi/Taxi."

Ejecutar:
```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "com.example.jaqui.ContenidoRepositoryTest"
```

**Decir:**
> "La prueba pasa en verde. Eso confirma que la capa de datos responde correctamente al cambio."

### Paso 4 — Mostrar impacto en app
Compilar/ejecutar la app y entrar a Tarjetas.
> "Ahora la tarjeta aparece en la UI. El ViewModel pidió las palabras al repositorio, el repositorio leyó el catálogo actualizado, guardó la caché en DataStore y la pantalla se recompuso con el nuevo estado."

**Cierre del IE:**
> "Un cambio pequeño en el modelo impactó la capa de datos, la persistencia local, la UI y la prueba unitaria. Eso demuestra cómo están conectadas las capas."

---

## Slide 5 — IE 3.2.1: Ejecución de prueba unitaria (1.5 min)

**Objetivo:** demostrar ejecución de una prueba unitaria, explicar propósito, implementación y validación.

**Comando:**
```powershell
.\gradlew.bat test
```

O para mostrar una específica:
```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "com.example.jaqui.PostViewModelTest"
```

**Abrir `PostViewModelTest.kt` y explicar:**
> "Propósito: asegurar que `PostViewModel` maneje correctamente carga exitosa y error. Implementación: uso JUnit 5, MockK para simular `PostsRepository`, y `kotlinx-coroutines-test` con `StandardTestDispatcher`. En el caso exitoso, el mock devuelve posts falsos, avanzo corrutinas con `advanceUntilIdle()` y verifico que el estado tenga `cargando=false`, sin error y con los posts. En el caso de error, el mock lanza excepción y verifico que el estado exponga el mensaje de error. El resultado en verde valida que la UI recibirá estados consistentes."

**Mencionar cobertura:**
> "En total el proyecto tiene 8 clases de prueba y 39 pruebas, todas pasando: Auth, Contenido, Formulario, Login, Memoria, Quiz, Post y Example."

---

## Slide 6 — IE 3.2.2: Aporte de las pruebas a seguridad, estabilidad y confiabilidad (1 min)

**Objetivo:** explicar cómo las pruebas unitarias contribuyen a seguridad, estabilidad y confiabilidad.

| Aporte | Ejemplo concreto | Qué previene |
|---|---|---|
| **Seguridad / validación** | `AuthRepositoryTest`: correo duplicado, credenciales inválidas, registro/login correcto. `FormularioViewModelTest`/`LoginViewModelTest`: validan campos. | Cuentas duplicadas, acceso con credenciales incorrectas, datos inválidos entrando al flujo. |
| **Estabilidad** | `QuizViewModelTest`: ignora segunda respuesta, no avanza sin responder, termina correctamente. `MemoriaViewModelTest`: controla cartas, aciertos, bloqueo y victoria. | Estados inconsistentes, crashes lógicos, puntaje corrupto, flujo trabado. |
| **Confiabilidad / regresión** | `ContenidoRepositoryTest`: catálogo, caché, traducción externa y fallback local. `PostViewModelTest`: carga exitosa y error. | Regresiones al cambiar código, fallos silenciosos ante falta de red, respuestas incompletas a la UI. |

**Decir:**
> "Las pruebas no solo revisan que ‘funcione’: fijan el comportamiento esperado. Si mañana cambio un repositorio o ViewModel, `gradlew test` me avisa antes de llegar al APK si rompí seguridad, estabilidad o confiabilidad."

---

## Slide 7 — IE 3.3.1: APK firmado paso a paso (1.5 min)

**Objetivo:** explicar paso a paso el proceso de generación del APK firmado y configuración para publicación.

### Paso a paso

1. **Generar keystore** (una vez): `keytool -genkeypair ...` genera `release/jaqui-release.jks`.
2. **Guardar credenciales fuera de Git**: `keystore.properties` en la raíz, con `storeFile`, `storePassword`, `keyAlias`, `keyPassword`. Está ignorado por `.gitignore`.
3. **Configurar Gradle** (`app/build.gradle.kts`):
   - Carga `keystore.properties`.
   - Crea `signingConfigs.release` con el JKS.
   - En `buildTypes.release` asigna `signingConfig = signingConfigs.getByName("release")`.
   - Activa `optimization.enable = true` (R8).
4. **Configurar identidad de app**: `applicationId = "com.example.jaqui"`, `versionCode = 1`, `versionName = "1.0"`, `minSdk 24`, `targetSdk 37`.
5. **Generar APK**:
   ```powershell
   .\gradlew.bat assembleRelease
   ```
   Salida: `app/build/outputs/apk/release/app-release.apk`.
6. **Verificar firma**:
   ```powershell
   apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk
   ```
7. **Para publicación real**: proteger keystore/backups, no subir secretos, incrementar `versionCode/versionName`, usar AAB si Play Store lo requiere, y probar release en dispositivo.

**Mostrar evidencia:**
> "El certificado verificado es `CN=Jaqui, OU=Duoc UC, L=Santiago, ST=RM, C=CL`, con SHA-256 `3eb648a7da112302b19549323dfac26470bac1ea037274ab140a6728b99af83b`."

---

## Slide 8 — IE 3.3.2: Participación técnica en GitHub (1 min)

**Objetivo:** exponer participación técnica en el desarrollo, con evidencia en GitHub.

**Decir:**
> "Soy Javi-EP. Mi participación está evidenciada en el historial de GitHub del repositorio `Fabrizio-Quintini/Jaqui`."

**Commits a mostrar (seleccionar 3):**

| Commit | Aporte técnico | Evidencia |
|---|---|---|
| `bfd4e31` | Agregué navegación de retorno y estados de carga/error/reintento en Posts; conecté UI con ViewModel. | `AppNavigation.kt`, `PostScreen.kt`, `PostViewModel.kt`, `PostViewModelTest.kt` |
| `68bc279` | Implementé el cambio de catálogo Taksi/Taxi y actualicé prueba y documentación. | `VocabularioTransporte.kt`, `ContenidoRepositoryTest.kt`, `README.md` |
| `52bfc2c` / `06eb6d5` / `9bd01c1` (elegir según narrativa) | Integración Retrofit/API, ajuste de persistencia local y estabilización de release. | Historial git / GitHub |

**Comando para evidenciar:**
```powershell
git log --author="Javi" --oneline --shortstat
```

**Decir:**
> "Cada commit tiene un alcance técnico concreto. No solo subí archivos: implementé cambios, los validé con compilación/pruebas y dejé evidencia en el repositorio."

---

## Slide 9 — Cierre (20 s)

**Decir:**
> "Mostré la app funcionando, expliqué la arquitectura y persistencia, realicé un cambio en vivo con impacto en datos, UI y pruebas, ejecuté pruebas unitarias, expliqué su aporte a calidad, detallé el APK firmado y mostré mi participación en GitHub. Quedo abierto a preguntas."

---

## Checklist previo

- [ ] Emulador encendido con app instalada.
- [ ] `git log --author="Javi" --oneline -5` listo.
- [ ] `.\gradlew.bat test` verificado antes de presentar.
- [ ] APK release generado y `apksigner verify --print-certs` probado.
- [ ] Tener claro el cambio en vivo: `Taksi/Taxi`.
- [ ] Abrir solo archivos necesarios: `VocabularioTransporte.kt`, `ContenidoRepositoryTest.kt`, `PostViewModelTest.kt`, `app/build.gradle.kts`, `JaquiDataStore.kt`.
- [ ] Si algo falla en vivo, usar la salida ya verificada y explicar el paso con evidencia.

## Preguntas probables

| Pregunta | Respuesta corta |
|---|---|
| ¿Por qué no hay microservicios? | La pauta se adaptó a la arquitectura real del proyecto: persistencia local con DataStore y consumo de APIs externas. |
| ¿Qué modificaste en vivo? | Agregué una palabra al catálogo; impactó modelo, repositorio, caché DataStore, UI de tarjetas y prueba unitaria. |
| ¿Cómo validaste el cambio? | Ejecuté `ContenidoRepositoryTest` y luego mostré la tarjeta en la app. |
| ¿Por qué las pruebas importan? | Previenen regresiones y validan seguridad, estabilidad y confiabilidad antes de generar el APK. |
| ¿Cómo sé que el APK está firmado? | `apksigner verify --print-certs` muestra el certificado y la huella SHA-256. |
| ¿Cuál fue tu aporte? | Commits en GitHub con cambios de UI/estado, pruebas y documentación, validados con build y test. |
