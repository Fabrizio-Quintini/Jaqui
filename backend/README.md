# Microservicios de Jaqui

Dos servicios HTTP independientes, sin dependencias externas (Node 24 incluye `node:http`, `fetch` y `node:sqlite`).

| Servicio | Puerto | Responsabilidad | Base de datos |
|---|---|---|---|
| `auth-service` | 8080 | Registro e inicio de sesión | `auth-service/data/auth.db` |
| `contenido-service` | 8081 | Vocabulario turco/español y traducciones | `contenido-service/data/contenido.db` |

## Ejecutar

En dos terminales, desde la raíz del repositorio:

```powershell
node backend/auth-service/server.js
node backend/contenido-service/server.js
```

También se puede usar `npm run auth` y `npm run contenido` dentro de `backend/`.

## Endpoints

### auth-service

- `GET /health` → `{ "servicio": "auth-service", "estado": "ok" }`
- `POST /register` → body `{ "nombre": "Ana", "correo": "ana@correo.com", "password": "12345678" }`
- `POST /login` → body `{ "correo": "ana@correo.com", "password": "12345678" }`

Las contraseñas se guardan con `scrypt` + sal, nunca en texto plano.

### contenido-service

- `GET /health`
- `GET /palabras` → lista de palabras
- `GET /traduccion?turco=Kitap` → traducción con campo `fuente` (`base de datos`, `api-externa` o `copia-local`)
- `GET /traduccion?turco=Kitap&forzar=1` → fuerza la consulta a la API externa
- `GET /palabras/actualizar` → refresca todas las traducciones desde la API externa

API externa utilizada: Google Translate (`translate.googleapis.com`, `tr → es`), con MyMemory como respaldo. El campo `proveedor` de la respuesta indica cuál se usó.

## Prueba rápida

```powershell
Invoke-RestMethod http://localhost:8080/health
Invoke-RestMethod http://localhost:8081/health
Invoke-RestMethod http://localhost:8081/palabras
Invoke-RestMethod "http://localhost:8081/traduccion?turco=Kitap&forzar=1"
```

## Desde el emulador de Android

La app usa `http://10.0.2.2:8080` y `http://10.0.2.2:8081` (`10.0.2.2` es el host desde el emulador). Para un dispositivo físico, cambiar las URLs en `ApiConfig.kt` por la IP de la PC en la misma red.
