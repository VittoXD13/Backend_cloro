# Backend Cloro

Backend REST Spring Boot/Kotlin para la app Android Proyecto Cloro.

## Ejecutar y probar

Desde esta carpeta:

```powershell
if (-not $env:JWT_SECRET) {
    $env:JWT_SECRET = [Environment]::GetEnvironmentVariable("JWT_SECRET", "User")
}
if (-not $env:JWT_SECRET) {
    $env:JWT_SECRET = [guid]::NewGuid().ToString("N") + [guid]::NewGuid().ToString("N")
}
.\mvnw.cmd spring-boot:run
```

Configura un `JWT_SECRET` aleatorio de al menos 32 bytes antes de iniciar el backend. No reutilices el ejemplo de pruebas ni guardes el secreto en Git. Los tokens duran una hora por defecto; `JWT_EXPIRATION_SECONDS` permite cambiarlo (máximo 86400 segundos). El servidor escucha en el puerto `8080`. Para ejecutar las pruebas:

```powershell
.\mvnw.cmd clean test
```

La app Android usa `http://10.0.2.2:8080/api/v1/` desde el emulador. Para un dispositivo fisico, compila la app indicando la IP local del equipo que ejecuta este backend mediante `-PAPI_BASE_URL=http://<IP>:8080/api/v1/`.

## API

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- Especificación OpenAPI: `http://localhost:8080/v3/api-docs`

- `GET /api/v1/health`
- `POST /api/v1/auth/login`
- `/api/v1/puntos`: `GET`, `POST`, `PUT /{id}`, `DELETE /{id}`
- `/api/v1/mediciones`: `GET`, `POST`, `PUT /{id}`, `DELETE /{id}`. Una medición vinculada a una acción correctiva no se puede eliminar.
- `/api/v1/acciones`: `GET`, `POST`, `PUT /{medicionId}`, `DELETE /{medicionId}`, `PATCH /{medicionId}/cierre`

Excepto salud e inicio de sesion, las rutas requieren `Authorization: Bearer <token>`. El token es un JWT HS256 firmado, incluye rol y granjas asignadas y vence después del tiempo configurado. Usa HTTPS en cualquier despliegue; HTTP solo debe utilizarse en desarrollo local.

En Swagger UI, inicia sesión con `POST /api/v1/auth/login`, copia el valor `token` de la respuesta y usa **Authorize** para ingresar el JWT. Las rutas protegidas enviarán automáticamente el encabezado Bearer.

Swagger está habilitado por defecto para desarrollo. En producción puedes deshabilitar la interfaz y el documento con `SWAGGER_ENABLED=false`.

## Estructura

- `api`: controladores REST, DTO, mapeadores, errores HTTP y autenticacion de solicitudes.
- `application`: casos de uso, reglas de negocio, autorizacion y errores de aplicacion.
- `infrastructure/persistence`: entidades JPA, repositorios y carga de datos iniciales.
- `infrastructure/security`: firma y validación de tokens JWT.

La base H2 persistente se almacena localmente en `data/cloro`; no se incluye en el control de versiones.
