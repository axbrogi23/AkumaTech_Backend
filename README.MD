# AkumaTech - Backend de autenticación

API REST de autenticación y administración de usuarios, desarrollada con Spring Boot, Spring Security y PostgreSQL.

## Funcionalidades

- Registro e inicio de sesión con email y contraseña.
- Contraseñas almacenadas con BCrypt.
- Emisión de JWT con expiración de 24 horas.
- Consulta de usuarios y desactivación lógica, disponibles solo para administradores.
- Migraciones de base de datos gestionadas por Flyway.

El backend solo guarda usuarios. No incluye endpoints para productos, carrito ni pedidos.

## Contenido

- [Funcionalidades](#funcionalidades)
- [Tecnologías y requisitos](#tecnologías-y-requisitos)
- [Iniciar PostgreSQL](#iniciar-postgresql)
- [Configuración de PostgreSQL](#configuración-de-postgresql)
- [Variables de entorno](#variables-de-entorno)
- [Iniciar el backend](#iniciar-el-backend)
- [API](#api)
- [Crear una cuenta administradora](#crear-una-cuenta-administradora)
- [Probar con Postman](#probar-con-postman)
- [Persistencia y migraciones](#persistencia-y-migraciones)
- [Pruebas](#pruebas)
- [Estructura](#estructura)
- [Seguridad y limitaciones](#seguridad-y-limitaciones)

## Tecnologías y requisitos

| Área | Tecnología |
|---|---|
| Backend | Java 27, Spring Boot 4.1.2, Gradle Wrapper 9.9.1 |
| API y seguridad | Spring MVC, Spring Security, BCrypt, JJWT 0.12.6 |
| Base de datos | PostgreSQL, Spring Data JPA, Flyway |

Requisitos para desarrollo local:

- JDK 27.
- PostgreSQL local, puerto `5432`.
- Postman (opcional, para probar la API).

## Iniciar PostgreSQL

En Windows, comprueba el nombre y estado del servicio desde PowerShell:

```powershell
Get-Service *postgres*
```

Si está detenido, inícialo usando el nombre que te haya mostrado el comando:

```powershell
Start-Service -Name "NOMBRE_DEL_SERVICIO"
```

Si el servicio ya está en estado `Running`, continúa con la configuración de la base.

## Configuración de PostgreSQL

La aplicación espera la base `authdb` y el rol `authuser`. Esta configuración se realiza una sola vez. Conéctate como administrador de PostgreSQL a la base `postgres`:

```powershell
psql -h localhost -p 5432 -U postgres -d postgres
```

En `psql`, crea el rol y la base de datos, usando una contraseña nueva y segura:

```sql
CREATE ROLE authuser WITH LOGIN PASSWORD 'CAMBIA_ESTA_CLAVE';
CREATE DATABASE authdb OWNER authuser;
```

Si el rol ya existe, no repitas `CREATE ROLE`; puedes cambiar su contraseña con:

```sql
ALTER ROLE authuser WITH LOGIN PASSWORD 'CAMBIA_ESTA_CLAVE';
```

Si la base ya existe, no repitas `CREATE DATABASE`. Si PowerShell no reconoce `psql`, ejecútalo desde la carpeta `bin` de PostgreSQL o utiliza la ruta completa a `psql.exe`. También puedes ejecutar el SQL desde pgAdmin 4 Query Tool, conectado a la base `postgres`; ejecuta `CREATE DATABASE` como una sentencia independiente.

Para comprobar las bases existentes desde `psql`:

```sql
SELECT datname FROM pg_database ORDER BY datname;
```

## Variables de entorno

`application.properties` no contiene contraseñas. En PowerShell, configura las variables en la misma terminal desde la que ejecutarás Gradle. Reemplaza el marcador por la contraseña del rol `authuser`:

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
```

`SECURITY_JWT_SECRET` es la clave con la que el backend firma los JWT; no es el token que se envía en Postman. El ejemplo genera una clave aleatoria de desarrollo. Si generas una clave distinta al reiniciar, inicia sesión otra vez para obtener un token válido.

## Iniciar el backend

Desde la carpeta del proyecto, en la misma terminal donde configuraste las variables:

```powershell
.\gradlew.bat bootRun
```

La API queda disponible en `http://localhost:7778`. Deja la terminal abierta mientras la utilizas. Para detener Spring Boot, pulsa `Ctrl + C`.

## API

Base URL local: `http://localhost:7778/api/auth`

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| `POST` | `/register` | Público | Registra un usuario y devuelve un JWT. |
| `POST` | `/login` | Público | Valida credenciales y devuelve un JWT. |
| `GET` | `/users` | Solo administrador | Lista `id`, `username`, `email` y `active`. |
| `DELETE` | `/delete/{email}` | Solo administrador | Desactiva al usuario; no borra el registro. |

### Registro y login

Ambos endpoints reciben un JSON como este:

```json
{
  "email": "usuario@example.com",
  "password": "CambiarEstaClave123!"
}
```

Respuesta satisfactoria:

```json
{
  "token": "<jwt>"
}
```

Respuestas habituales:

| Código | Situación |
|---|---|
| `200` | Operación completada y respuesta con token o listado. |
| `401` | Falta un token válido o las credenciales de login no coinciden. |
| `403` | La cuenta autenticada no tiene rol administrador. |
| `404` | No existe un usuario activo con el correo indicado para desactivación. |
| `409` | El correo ya está registrado. |

## Crear una cuenta administradora

El registro crea siempre una cuenta normal. Para promover una cuenta ya registrada, conéctate a `authdb` como administrador de PostgreSQL:

```powershell
psql -h localhost -p 5432 -U postgres -d authdb
```

En `psql`, marca la cuenta:

```sql
UPDATE users SET admin = TRUE WHERE email = 'admin@example.com';
SELECT email, admin, active FROM users WHERE email = 'admin@example.com';
```

La actualización debe indicar `UPDATE 1`; verifica que `admin` y `active` sean `true`. Después inicia sesión en Postman y usa el JWT de la respuesta para las solicitudes protegidas. Si `UPDATE 0` no actualizó filas, comprueba que el email exista en `authdb`.

El endpoint de usuarios devuelve todos los registros, incluidos los desactivados, e indica el estado `active`. Nunca devuelve contraseñas.

## Probar con Postman

Importa [AkumaTech - Autenticacion.postman_collection.json](./AkumaTech%20-%20Autenticacion.postman_collection.json) desde **Import → Files**, o crea las solicitudes manualmente. La colección incluye valores de prueba: reemplázalos por credenciales de desarrollo propias antes de usarla y no compartas contraseñas ni tokens.

### Iniciar sesión

- Método: `POST`
- URL: `http://localhost:7778/api/auth/login`
- En **Body → raw → JSON**:

```json
{
  "email": "admin@example.com",
  "password": "CONTRASENA_DE_LA_CUENTA"
}
```

Pulsa **Send** y copia el valor `token` de la respuesta. Esta es la contraseña de la cuenta de la aplicación, no la contraseña de PostgreSQL.

### Obtener usuarios

- Método: `GET`
- URL: `http://localhost:7778/api/auth/users`
- En **Authorization**, selecciona **Bearer Token** y pega el token obtenido en el login, sin comillas.

Pulsa **Send**. La respuesta esperada es `200 OK`. Para desactivar un usuario, envía `DELETE http://localhost:7778/api/auth/delete/{email}` usando también un token de administrador.

El archivo [client.http](./client.http) contiene solicitudes equivalentes para la extensión REST Client de VS Code. Sustituye sus valores de prueba por credenciales de desarrollo y no compartas tokens.

## Persistencia y migraciones

Los usuarios se guardan en la tabla `users`. El backend almacena identificador, nombre de usuario, correo, contraseña codificada, estado activo y si la cuenta es administradora. Durante el registro, el correo también se asigna como nombre de usuario.

Flyway ejecuta las migraciones en `src/main/resources/db/migration`:

| Archivo | Cambio |
|---|---|
| `V1__Create_user_table.sql` | Crea la tabla inicial de usuarios. |
| `V2__Add_admin_flag.sql` | Agrega el indicador de administrador con valor inicial `false`. |

Los archivos deben seguir la convención `V<N>__<descripcion>.sql`. Flyway aplica las migraciones al iniciar la aplicación. JPA está configurado localmente con `spring.jpa.hibernate.ddl-auto=update`; para producción, utiliza migraciones revisadas y una estrategia de esquema controlada.

## Pruebas

```powershell
.\gradlew.bat test
```

Las pruebas del backend requieren PostgreSQL y las variables de entorno configuradas.

## Estructura

```text
src/
├── main/
│   ├── java/com/akuma/tech/
│   │   ├── TechApplication.java
│   │   └── auth/
│   │       ├── config/
│   │       │   ├── JwtAuthenticationFilter.java
│   │       │   └── SecurityConfig.java
│   │       ├── controller/AuthController.java
│   │       ├── dto/
│   │       │   ├── AuthResponse.java
│   │       │   ├── LoginRequest.java
│   │       │   ├── RegisterRequest.java
│   │       │   └── UserResponse.java
│   │       ├── model/User.java
│   │       ├── repository/UserRepository.java
│   │       └── service/
│   │           ├── AuthService.java
│   │           └── JwtService.java
│   └── resources/
│       ├── application.properties
│       └── db/migration/
│           ├── V1__Create_user_table.sql
│           └── V2__Add_admin_flag.sql
└── test/java/com/akuma/tech/
    ├── TechApplicationTests.java
    └── auth/config/JwtAuthenticationFilterTest.java
```

## Seguridad y limitaciones

- Solo registro y login son públicos. Listado y desactivación requieren JWT válido de una cuenta administradora.
- El rol admin se asigna manualmente en PostgreSQL; no hay endpoint para cambiar roles.
- El backend no implementa API de productos, carrito ni pedidos.
- `spring.jpa.hibernate.ddl-auto=update` es para desarrollo local; no es una estrategia recomendada para producción.
- No guardes contraseñas, tokens ni secretos reales en el repositorio ni los compartas en capturas.
- Antes de desplegar, configura secretos fuera del repositorio, usa HTTPS y revisa CORS y los permisos por endpoint.
