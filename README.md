# Backend Cloro

Backend REST Spring Boot/Kotlin para la app Android Proyecto Cloro.

## Ejecutar y probar

Desde esta carpeta:

```powershell
.\mvnw.cmd spring-boot:run
```

El servidor escucha en el puerto `8080`. Para ejecutar las pruebas:

```powershell
.\mvnw.cmd clean test
```

La app Android usa `http://10.0.2.2:8080/api/v1/` desde el emulador. Para un dispositivo fisico, compila la app indicando la IP local del equipo que ejecuta este backend mediante `-PAPI_BASE_URL=http://<IP>:8080/api/v1/`.

## API

- `GET /api/v1/health`
- `POST /api/v1/auth/login`
- `/api/v1/puntos`: `GET`, `POST`, `PUT /{id}`, `DELETE /{id}`
- `/api/v1/mediciones`: `GET`, `POST`, `PUT /{id}`, `DELETE /{id}`. Una medición vinculada a una acción correctiva no se puede eliminar.
- `/api/v1/acciones`: `GET`, `POST`, `PUT /{medicionId}`, `DELETE /{medicionId}`, `PATCH /{medicionId}/cierre`

Excepto salud e inicio de sesion, las rutas requieren `Authorization: Bearer <token>`.

## Estructura

- `api`: controladores REST, DTO, mapeadores, errores HTTP y autenticacion de solicitudes.
- `application`: casos de uso, reglas de negocio, autorizacion y errores de aplicacion.
- `infrastructure/persistence`: entidades JPA, repositorios y carga de datos iniciales.
- `infrastructure/security`: implementacion en memoria del almacenamiento de sesiones.

La base H2 persistente se almacena localmente en `data/cloro`; no se incluye en el control de versiones.
