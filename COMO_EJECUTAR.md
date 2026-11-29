# Cómo ejecutar AkumaTech Backend

Este repositorio inicia la API Spring Boot y PostgreSQL juntos con Docker Compose. Para ejecutar el backend no necesitas instalar Java, Gradle, PostgreSQL ni pgAdmin.

## Requisitos

- Docker Desktop instalado y abierto.
- Git para clonar el repositorio.
- Conexión a internet durante la primera compilación.

## Primera ejecución

Clona el repositorio y entra a su carpeta:

```powershell
git clone https://github.com/axbrogi23/AkumaTech_Backend.git AkumaTech_Backend
cd AkumaTech_Backend
```

Inicia el proyecto:

```powershell
docker compose up --build -d
```

Eso construye y levanta el backend y PostgreSQL juntos. No hace falta crear `.env`, copiar contraseñas ni tener un token para iniciar el proyecto. El Compose trae valores predeterminados solo para desarrollo y publica los puertos en `localhost`.

La primera construcción necesita internet y puede tardar unos minutos. Para personalizar la contraseña de la base de datos o la clave JWT, copia opcionalmente `.env.example` como `.env` y edita los valores.

## Alternativa: ejecutar el backend con Gradle

También puedes iniciar el backend con un único comando. Esta opción requiere JDK 27 y Docker Desktop. Desde PowerShell, en la raíz del repositorio, ejecuta:

```powershell
\.\gradlew.bat bootRun
```

Gradle inicia PostgreSQL en Docker, espera a que esté listo y luego ejecuta Spring Boot en el equipo. Si el backend estaba ejecutándose en Docker, lo detiene automáticamente para liberar el puerto `7778`. No necesitas crear `.env`; si existe, Gradle usa sus valores. Pulsa `Ctrl+C` para detener el backend.

Comprueba el estado:

```powershell
docker compose ps
```

Espera a que `postgres` aparezca como `healthy` y `backend` como `running`. La API queda disponible en:

```text
http://localhost:7778
```

Para comprobar la API desde PowerShell:

```powershell
curl.exe http://localhost:7778/api/products
```

## Obtener un token de acceso (opcional)

El token de acceso se obtiene **después** de iniciar el backend, enviando las credenciales de una cuenta a:

```text
POST http://localhost:7778/api/auth/login
```

En Postman, selecciona **Body → raw → JSON** y envía:

```json
{
  "email": "tu-correo",
  "password": "tu-contrasena"
}
```

La respuesta contiene `token`. Si la base de datos de este PC es nueva y todavía no tienes una cuenta, regístrala primero con `POST http://localhost:7778/api/auth/register`. La cuenta creada en otro PC no se copia automáticamente a este; cada instalación tiene su propio volumen de base de datos.

La primera construcción descarga las imágenes de Docker y dependencias de Gradle; puede tardar unos minutos. En siguientes ejecuciones, si las imágenes ya están construidas, basta con:

```powershell
docker compose up -d
```

## Ver logs y detener el proyecto

Ver los logs del backend:

```powershell
docker compose logs -f backend
```

Pulsa `Ctrl+C` para salir de los logs. Esto no detiene los contenedores.

Para detener el proyecto conservando la base de datos:

```powershell
docker compose down
```

Para volver a iniciarlo, ejecuta `docker compose up -d`. Los datos se guardan en un volumen de Docker. **No uses `docker compose down -v`** a menos que quieras borrar permanentemente la base de datos.

Después de cambiar el código del backend, reconstruye e inicia con:

```powershell
docker compose up --build -d
```

## Si un puerto está ocupado

- PostgreSQL se publica en el puerto `5433` del equipo. Si está ocupado, cambia `POSTGRES_PORT` en `.env` a otro puerto libre y ejecuta `docker compose up -d`.
- La API usa el puerto `7778`. Si está ocupado, cambia el puerto de la izquierda en `compose.yaml`, por ejemplo `127.0.0.1:7779:7778`; la URL pasará a ser `http://localhost:7779`.

El frontend no está incluido en este repositorio; estas instrucciones levantan el backend y su base de datos.
