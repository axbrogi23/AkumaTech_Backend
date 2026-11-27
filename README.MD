# AkumaTech - Tienda gamer

Proyecto full-stack compuesto por un frontend React/Vite y una API de autenticación Spring Boot. El repositorio de GitHub separa ambas aplicaciones en ramas:

| Rama | Aplicación |
|---|---|
| [`main`](https://github.com/axbrogi23/AkumaTech_SpringBoot/tree/main) | Frontend React |
| [`backend-axel`](https://github.com/axbrogi23/AkumaTech_SpringBoot/tree/backend-axel) | API Spring Boot |

Este README, ubicado en la rama `backend-axel`, explica la arquitectura integrada y cómo ejecutar ambas aplicaciones en desarrollo local.

## Funcionalidades

### Frontend

- Catálogo, ofertas, carrito, descuentos y modalidades de envío.
- Registro e inicio de sesión conectados a la API.
- Historial y reposición de pedidos.
- Paneles de administración para datos locales del navegador.
- Persistencia de sesión, catálogo, carrito y pedidos en `localStorage`.

### Backend

- Registro e inicio de sesión con email y contraseña.
- Contraseñas codificadas con BCrypt.
- Emisión de JWT con expiración de 24 horas.
- Consulta de usuarios y desactivación lógica, protegidas para administradores.
- Persistencia de usuarios en PostgreSQL y migraciones con Flyway.

## Arquitectura e integración

```mermaid
flowchart LR
    Browser[React + Vite<br/>localhost:5173] -->|POST register / login| API[Spring Boot<br/>localhost:7778]
    API --> Auth[AuthController / AuthService]
    Auth --> JWT[JwtService]
    Auth --> Repo[UserRepository]
    Repo --> DB[(PostgreSQL<br/>localhost:5432/authdb)]
    Browser --> Local[localStorage<br/>sesión, catálogo, carrito y pedidos]
    Admin[Postman] -->|GET /users y DELETE /delete/{email}<br/>Bearer JWT de administrador| API
```

La URL base de la API es `http://localhost:7778/api/auth`. El frontend la lee de `VITE_API_URL`; si no se define, usa esa URL por defecto.

La integración frontend-backend actualmente cubre **registro e inicio de sesión**. El frontend guarda el JWT recibido al iniciar sesión. Aunque el backend también expone consulta y desactivación de usuarios para administradores, esas operaciones se prueban directamente con Postman; los paneles del frontend trabajan con datos locales y no están conectados a esos endpoints. El rol de administrador local del frontend es independiente del campo `admin` de PostgreSQL.

El formulario de registro del frontend envía solamente email y contraseña. El backend devuelve un JWT al registrar, pero el frontend solicita iniciar sesión para establecer la sesión local.

## Tecnologías y requisitos

| Área | Tecnología |
|---|---|
| Frontend | React 19, JavaScript, Vite 8 |
| Estado y persistencia frontend | React Context, `localStorage` |
| Pruebas frontend | Vitest, Testing Library, jest-axe |
| Backend | Java 27, Spring Boot 4.1.2 |
| Build backend | Gradle Wrapper 9.9.1 |
| Seguridad | Spring Security, BCrypt, JJWT 0.12.6 |
| Base de datos | PostgreSQL, Spring Data JPA, Flyway |

Requisitos de desarrollo:

- JDK 27.
- Node.js y npm compatibles con la versión de Vite declarada en `package.json`.
- PostgreSQL local en el puerto `5432` (valor predeterminado del backend).
- Postman es opcional; también está disponible `client.http` para REST Client en VS Code.

## Clonar las aplicaciones

Clona cada rama en una carpeta separada:

```powershell
git clone --branch main --single-branch https://github.com/axbrogi23/AkumaTech_SpringBoot.git AkumaTech-frontend
git clone --branch backend-axel --single-branch https://github.com/axbrogi23/AkumaTech_SpringBoot.git AkumaTech-backend
```

## Ejecutar el proyecto completo

Inicia los componentes en este orden: PostgreSQL, backend y frontend. Mantén una terminal abierta para el backend y otra para el frontend.

### 1. Iniciar PostgreSQL en Windows

Desde PowerShell, consulta el servicio instalado:

```powershell
Get-Service *postgres*
```

Si está detenido, inícialo usando el nombre exacto que devolvió el comando:

```powershell
Start-Service -Name "NOMBRE_DEL_SERVICIO"
```

Si ya aparece como `Running`, continúa. El servidor debe aceptar conexiones en `localhost:5432`.

### 2. Crear la base de datos y el usuario

Este paso se realiza una sola vez. Conéctate como administrador a la base administrativa `postgres`:

```powershell
psql -h localhost -p 5432 -U postgres -d postgres
```

En `psql`, crea el rol y la base de datos. Reemplaza el marcador por una contraseña nueva y segura:

```sql
CREATE ROLE authuser WITH LOGIN PASSWORD 'CLAVE_NUEVA';
CREATE DATABASE authdb OWNER authuser;
```

Si el rol o la base ya existen, no vuelvas a ejecutar su comando `CREATE`. Para cambiar la contraseña de un rol existente:

```sql
ALTER ROLE authuser WITH LOGIN PASSWORD 'CLAVE_NUEVA';
```

También puedes ejecutar estas sentencias desde pgAdmin 4 Query Tool conectado a `postgres`. Ejecuta `CREATE DATABASE` como una sentencia independiente. Si PowerShell no reconoce `psql`, usa la ruta completa a `psql.exe` o pgAdmin.

Flyway aplica las migraciones de tablas al iniciar el backend. Registra primero la cuenta que deseas promover a administradora y sigue la sección [Crear una cuenta administradora](#crear-una-cuenta-administradora).

### 3. Configurar e iniciar el backend

Abre PowerShell en la carpeta `AkumaTech-backend`. Configura las variables en esa misma terminal; usa la contraseña del rol PostgreSQL `authuser`:

```powershell
$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://localhost:5432/authdb"
$env:SPRING_DATASOURCE_USERNAME = "authuser"
$env:SPRING_DATASOURCE_PASSWORD = 'CLAVE_DE_AUTHUSER'
$env:SPRING_FLYWAY_URL = "jdbc:postgresql://localhost:5432/authdb"
$env:SPRING_FLYWAY_USER = "authuser"
$env:SPRING_FLYWAY_PASSWORD = 'CLAVE_DE_AUTHUSER'

$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:SECURITY_JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()

.\gradlew.bat bootRun
```

La API queda disponible en `http://localhost:7778`. Deja la terminal abierta. Para detener Spring Boot, pulsa `Ctrl + C`.

`SECURITY_JWT_SECRET` es la clave interna que firma los JWT; no es el token de acceso ni la contraseña de PostgreSQL. El ejemplo genera una nueva clave de desarrollo. Si la clave cambia al reiniciar, inicia sesión otra vez para obtener un token válido. Las variables de PowerShell solo se mantienen en la terminal donde fueron definidas.

### 4. Configurar e iniciar el frontend

Abre otra terminal en `AkumaTech-frontend`, instala dependencias e inicia Vite:

```powershell
npm ci
npm run dev
```

Vite muestra la dirección local, normalmente `http://localhost:5173`. Por defecto, el frontend se conecta a `http://localhost:7778/api/auth`. Para sobrescribirla, crea `.env.local` en la raíz del frontend:

```env
VITE_API_URL=http://localhost:7778/api/auth
```

El backend permite CORS para `localhost` y `127.0.0.1` en los puertos `5173` y `4173`.

## API REST

URL base: `http://localhost:7778/api/auth`

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| `POST` | `/register` | Público | Registra un usuario y devuelve un JWT. |
| `POST` | `/login` | Público | Valida credenciales y devuelve un JWT. |
| `GET` | `/users` | Administrador | Devuelve usuarios y su estado activo. |
| `DELETE` | `/delete/{email}` | Administrador | Desactiva al usuario sin borrar el registro. |

Registro e inicio de sesión reciben:

```json
{
  "email": "usuario@example.com",
  "password": "CONTRASENA_DE_LA_CUENTA"
}
```

Una respuesta satisfactoria de registro o login contiene:

```json
{
  "token": "<jwt>"
}
```

Respuestas habituales:

| Código | Significado |
|---|---|
| `200` | Solicitud completada. |
| `401` | Credenciales de login incorrectas o token ausente/inválido. |
| `403` | Usuario autenticado sin permisos de administrador. |
| `404` | No se encontró un usuario activo para desactivar. |
| `409` | El email ya está registrado. |

## Crear una cuenta administradora

El registro asigna `admin = false`. Para dar permisos a una cuenta registrada, conéctate a `authdb` como administrador PostgreSQL:

```powershell
psql -h localhost -p 5432 -U postgres -d authdb
```

En `psql`, marca la cuenta usando su email:

```sql
UPDATE users SET admin = TRUE WHERE email = 'admin@example.com';
SELECT email, admin, active FROM users WHERE email = 'admin@example.com';
```

Comprueba que `UPDATE` indique una fila afectada y que `admin` y `active` sean `true`. Después inicia sesión con esa cuenta y usa el JWT de la respuesta en las solicitudes protegidas. Si la consulta devuelve cero filas, verifica que el email exista en `authdb`.

## Probar con Postman

Importa [AkumaTech - Autenticacion.postman_collection.json](./AkumaTech%20-%20Autenticacion.postman_collection.json) desde **Import → Files**, o crea estas solicitudes manualmente. La colección contiene valores de ejemplo: sustitúyelos por credenciales de prueba propias y no compartas credenciales ni tokens.

### Iniciar sesión

- Método: `POST`
- URL: `http://localhost:7778/api/auth/login`
- En **Body → raw → JSON**, envía el email y contraseña de una cuenta registrada.

Pulsa **Send** y copia el `token` de la respuesta.

### Obtener usuarios

- Método: `GET`
- URL: `http://localhost:7778/api/auth/users`
- En **Authorization**, selecciona **Bearer Token** y pega el token sin comillas.

Pulsa **Send**. Se requiere un JWT de una cuenta que tenga `admin = true` en PostgreSQL. No confundas el token de acceso con `SECURITY_JWT_SECRET`.

El archivo [client.http](./client.http) contiene ejemplos equivalentes para REST Client en VS Code. Sustituye sus valores de prueba por credenciales locales.

## Persistencia y migraciones

Los usuarios se guardan en la tabla `users`. El backend almacena identificador, nombre de usuario, email, contraseña codificada, estado activo y el indicador de administrador. El email también se usa como nombre de usuario.

Flyway ejecuta las migraciones en `src/main/resources/db/migration`:

| Archivo | Cambio |
|---|---|
| `V1__Create_user_table.sql` | Crea la tabla inicial de usuarios. |
| `V2__Add_admin_flag.sql` | Agrega el indicador de administrador, inicialmente `false`. |

JPA está configurado con `spring.jpa.hibernate.ddl-auto=update` para desarrollo. Antes de usar en producción, revisa la estrategia de esquema, seguridad, secretos y permisos.

El frontend guarda sesión, token, catálogo, carrito y pedidos en `localStorage`; el catálogo, carrito y pedidos aún no se sincronizan con el backend.

## Pruebas

### Backend

Desde `AkumaTech-backend`, configura las variables requeridas para PostgreSQL y ejecuta:

```powershell
.\gradlew.bat test
```

### Frontend

Desde `AkumaTech-frontend`:

```powershell
npm test
npm run lint
npm run build
npm run test:coverage
```

## Seguridad y limitaciones

- No guardes contraseñas, tokens ni secretos reales en el repositorio, archivos de ejemplo o capturas.
- Los valores de ejemplo de Postman y REST Client deben reemplazarse por credenciales locales de prueba.
- Cambiar `SECURITY_JWT_SECRET` invalida los JWT emitidos anteriormente.
- Solo el backend valida el campo `admin` de PostgreSQL para sus endpoints protegidos; el panel administrativo del frontend mantiene su estado local.
- El backend no ofrece endpoints para productos, carrito ni pedidos.
- `spring.jpa.hibernate.ddl-auto=update` y la configuración actual son para desarrollo; no se deben desplegar sin revisar y endurecer.

## Documentación relacionada

- [README del frontend en la rama `main`](https://github.com/axbrogi23/AkumaTech_SpringBoot/blob/main/README.md)
- [Diagrama de arquitectura del frontend](https://github.com/axbrogi23/AkumaTech_SpringBoot/blob/main/diagrama_arquitectura.md)
- [Diagrama de flujo del frontend](https://github.com/axbrogi23/AkumaTech_SpringBoot/blob/main/diagrama_de_flujo.md)
