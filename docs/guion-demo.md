# Guion de demostración en vivo — Jaqui

Guion operativo para la presentación. Ajustado a la pauta, sin microservicios ni Trello. Duración sugerida: 8–10 min.

> **Regla:** no leer. Cada bloque tiene objetivo, acción y frase clave.

---

## 0. Preparación previa (2 min)

- [ ] Emulador encendido, app instalada (release o debug según conveniencia de demo).
- [ ] Android Studio abierto en el proyecto.
- [ ] Terminal lista en `C:\Users\saabm\StudioProjects\Jaqui`.
- [ ] Comandos listos:
  ```powershell
  .\gradlew.bat :app:testDebugUnitTest --tests "com.example.jaqui.ContenidoRepositoryTest"
  .\gradlew.bat test
  .\gradlew.bat assembleRelease
  ```
- [ ] `apksigner` ubicado o comando listo.
- [ ] Archivos abiertos: `VocabularioTransporte.kt`, `ContenidoRepositoryTest.kt`, `PostViewModelTest.kt`, `app/build.gradle.kts`, `JaquiDataStore.kt`.
- [ ] GitHub o `git log --author="Javi" --oneline -5` listo.

---

## 1. IE 3.1.1 — Funcionamiento completo (2 min)

**Objetivo:** demostrar app completa e interacción UI ↔ capa de datos.

1. **Inicio**: mostrar pantalla inicial.
   > "La app inicia en TraductorScreen, con opciones para invitado, login y registro."
2. **Registro**: ingresar datos inválidos, mostrar errores; registrar usuario válido.
   > "FormularioViewModel valida campos y AuthRepository guarda el usuario en DataStore."
3. **Login**: probar credencial mala y luego correcta.
   > "La validación pasa por ViewModel y repositorio; al éxito navega al menú con popUpTo para limpiar el back stack."
4. **Tarjetas**: voltear, reproducir audio, navegar.
   > "Tarjetas consume el catálogo desde ContenidoRepository. El estado viene en StateFlow y la UI se recompone."
5. **Quiz**: responder una correcta y una incorrecta.
   > "QuizViewModel controla puntaje, opciones y avance."
6. **Memoria**: emparejar un par.
   > "Memoria usa estado, TTS y vibración del dispositivo."
7. **Posts**: abrir listado.
   > "Esta pantalla consume una API externa real con Retrofit; el ViewModel expone carga, datos o error."

**Corte:** *"Ya vimos la app funcionando; ahora muestro cómo se estructura por dentro."*

---

## 2. IE 3.1.2 — Estructura y persistencia (1 min)

**Objetivo:** explicar arquitectura y funcionamiento de datos/persistencia.

Abrir `JaquiDataStore.kt`, `ContenidoRepository.kt`, `ApiConfig.kt`.

> "La arquitectura es MVVM. UI en Compose, ViewModels con StateFlow, repositorios como intermediarios y fuentes de datos locales/externas. DataStore persiste usuarios, índice de tarjeta y caché. El catálogo vive en `VocabularioTransporte`. Las APIs externas se consumen con Retrofit. No hay servidores propios; la persistencia es local y las integraciones externas son JSONPlaceholder y traducción."

**Corte:** *"Ahora voy a modificar una funcionalidad en vivo."*

---

## 3. IE 3.1.3 — Cambio en tiempo real (3 min, 40%)

**Objetivo:** modificar funcionalidad y evidenciar impacto en comportamiento y datos.

### A. Estado previo
- Entrar a Tarjetas y señalar cantidad actual.
- Abrir `VocabularioTransporte.kt`.

> "Voy a agregar la palabra Taksi/Taxi al catálogo incluido."

### B. Cambio
Editar `VocabularioTransporte.kt`:
```kotlin
Palabra("🚕", "Taksi", "Taxi"),
```

> "Cambio el modelo de datos; este catálogo es usado por el repositorio y termina en la UI."

### C. Validación por prueba
Abrir `ContenidoRepositoryTest.kt`, ajustar/mostrar expectativa si corresponde.

Ejecutar:
```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "com.example.jaqui.ContenidoRepositoryTest"
```

> "La prueba confirma que el repositorio entrega el catálogo actualizado y contiene Taksi/Taxi. Valido la capa de datos antes de ir a la UI."

### D. Validación en app
Ejecutar app, abrir Tarjetas, navegar hasta la nueva palabra.

> "La UI refleja el cambio porque el ViewModel obtuvo el nuevo estado desde el repositorio. La caché local también se actualiza al cargar el catálogo."

**Corte:** *"El cambio afectó modelo, repositorio, persistencia local, prueba y UI."*

---

## 4. IE 3.2.1 — Prueba unitaria (1 min)

**Objetivo:** ejecutar y explicar una prueba.

Ejecutar:
```powershell
.\gradlew.bat test
```

Abrir `PostViewModelTest.kt`.

> "Esta prueba verifica dos escenarios: carga exitosa y error. Mockeo el repositorio con MockK, ejecuto el ViewModel, avanzo corrutinas con `advanceUntilIdle()` y verifico el `PostUiState`. El resultado verde indica que el ViewModel entrega estados correctos a la UI."

**Dato:** 39 pruebas, 8 clases, 0 fallos.

---

## 5. IE 3.2.2 — Seguridad, estabilidad y confiabilidad (45 s)

**Objetivo:** explicar aporte de pruebas.

> "Seguridad: Auth y formularios evitan registros duplicados y credenciales/datos inválidos. Estabilidad: Quiz y Memoria prueban reglas de juego y evitan estados inconsistentes. Confiabilidad: Contenido y Post prueban respuestas correctas, caché/fallback y manejo de errores. Así evitamos regresiones antes de generar el APK."

---

## 6. IE 3.3.1 — APK firmado (1 min)

**Objetivo:** explicar generación del APK firmado.

Abrir `app/build.gradle.kts`.

> "El proceso es: keystore generado con keytool; credenciales en `keystore.properties`, fuera de Git; `signingConfigs.release` en Gradle; `buildTypes.release` usa esa firma y habilita optimización; se genera con `assembleRelease`; se verifica con `apksigner verify --print-certs`."

Comando de evidencia:
```powershell
apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk
```

> "La salida muestra el certificado CN=Jaqui y la huella SHA-256. Para publicación se debe proteger el keystore, no exponer secretos y subir versionCode/versionName."

---

## 7. IE 3.3.2 — Participación técnica en GitHub (45 s)

**Objetivo:** mostrar aporte personal.

Ejecutar:
```powershell
git log --author="Javi" --oneline -5
```

> "Soy Javi-EP. Mis commits muestran aportes concretos: navegación/estados de Posts, integración de datos y correcciones, y el cambio de vocabulario con prueba y documentación. Cada cambio lo validé con compilación y pruebas."

**Seleccionar 2-3 commits y explicar qué tocó cada uno.**

---

## 8. Cierre (15 s)

> "Demostré funcionamiento completo, arquitectura y persistencia, cambio en vivo con impacto real, pruebas unitarias, APK firmado y mi participación en GitHub. Quedo atento a preguntas."

---

## Respaldo si algo falla

- **No compila en vivo**: mostrar el cambio ya hecho y la última ejecución verde de test/build.
- **Falla internet en Posts**: mostrar estado de error/reintento; explicar que es API externa y la app maneja el fallo.
- **Pregunta por microservicios/Trello**: "La entrega se centró en la arquitectura real del proyecto y en evidencia GitHub; no se incluyeron microservicios ni Trello."
- **Pregunta por BD**: "La persistencia evaluada está en DataStore local y el catálogo incluido; el cambio en vivo impacta esa capa y la UI."