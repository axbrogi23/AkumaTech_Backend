# AkumaTech - Tienda gamer

Proyecto full-stack compuesto por un frontend React/Vite y una API de autenticación Spring Boot. El repositorio de GitHub separa ambas aplicaciones en ramas:

| Rama | Aplicación |
|---|---|
| [`main`](https://github.com/axbrogi23/AkumaTech_SpringBoot/tree/main) | Frontend React |
| [`backend`](https://github.com/axbrogi23/AkumaTech_Backend.git) | API Spring Boot |

Este README, ubicado en la rama `backend-axel`, explica la arquitectura integrada y cómo ejecutar ambas aplicaciones en desarrollo local.

## Contenido

- [Funcionalidades](#funcionalidades)
- [Arquitectura e integración](#arquitectura-e-integración)
- [Flujos de autenticación y compra](#flujos-de-autenticación-y-compra)
- [Flujo del CRUD de productos](#flujo-del-crud-de-productos)
- [Modelo de datos](#modelo-de-datos)
- [Tecnologías y requisitos](#tecnologías-y-requisitos)
- [Ejecutar el proyecto completo](#ejecutar-el-proyecto-completo)
- [API REST](#api-rest)
- [Documentación interactiva con Swagger](#documentación-interactiva-con-swagger)
- [Crear una cuenta administradora](#crear-una-cuenta-administradora)
- [Probar con Postman](#probar-con-postman)
- [Persistencia y migraciones](#persistencia-y-migraciones)
- [Pruebas](#pruebas)
- [Seguridad y limitaciones](#seguridad-y-limitaciones)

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
- Catálogo de productos con operaciones CRUD; las escrituras requieren administrador.
- Persistencia de usuarios en PostgreSQL y migraciones con Flyway.

## Arquitectura e integración

GitHub renderiza los diagramas Mermaid de este README automáticamente.

```mermaid
flowchart LR
    subgraph Frontend["Frontend - rama main"]
        Browser["Navegador"]
        React["React + Vite<br/>localhost:5173"]
        Session["SesionContext<br/>registro y login"]
        Cart["CarritoContext<br/>catálogo y carrito"]
        Storage[("localStorage<br/>sesión, productos, carrito, pedidos")]
        Browser --> React
        React --> Session
        React --> Cart
        Session --> Storage
        Cart --> Storage
    end

    subgraph Backend["Backend - rama backend-axel"]
        API["Spring Boot<br/>localhost:7778"]
        Security["Spring Security<br/>JWT + roles"]
        AuthController["AuthController"]
        AuthService["AuthService"]
        ProductController["ProductController"]
        ProductService["ProductService"]
        UserRepo["UserRepository"]
        ProductRepo["ProductRepository"]
        Session -->|POST /api/auth/register<br/>POST /api/auth/login| API
        API --> Security
        Security --> AuthController
        Security --> ProductController
        AuthController --> AuthService
        ProductController --> ProductService
        AuthService --> UserRepo
        ProductService --> ProductRepo
        UserRepo --> DB
        ProductRepo --> DB
    end

    DB[("PostgreSQL<br/>localhost:5432/authdb")]
    Cart -.->|"Actualmente localStorage<br/>GET /api/products pendiente de integrar"| ProductController
    REST["Postman / productos.http"] -->|JWT admin para escrituras| API
```

La URL base de la API es `http://localhost:7778/api/auth`. El frontend la lee de `VITE_API_URL`; si no se define, usa esa URL por defecto.

La integración frontend-backend actualmente cubre **registro e inicio de sesión**. El frontend guarda el JWT recibido al iniciar sesión. El frontend todavía carga y modifica su catálogo desde `localStorage`; aún no consume los endpoints de productos. La API de productos puede probarse directamente con Postman: las lecturas son públicas y las escrituras requieren un JWT de administrador.

El backend también expone consulta y desactivación de usuarios para administradores. Los paneles de administración del frontend trabajan con datos locales y no están conectados a esos endpoints. El rol de administrador local del frontend es independiente del campo `admin` de PostgreSQL.

El formulario de registro del frontend envía solamente email y contraseña. El backend devuelve un JWT al registrar, pero el frontend solicita iniciar sesión para establecer la sesión local.

## Flujos de autenticación y compra

### Registro e inicio de sesión

```mermaid
sequenceDiagram
    actor Cliente
    participant React as Frontend React
    participant API as Spring Boot
    participant Auth as AuthService
    participant DB as PostgreSQL
    participant JWT as JwtService

    Cliente->>React: Completa registro o login
    React->>API: POST /api/auth/register o /api/auth/login
    API->>Auth: Validar solicitud
    Auth->>DB: Buscar o guardar usuario
    DB-->>Auth: Usuario y contraseña codificada
    Auth->>Auth: Verificar BCrypt
    Auth->>JWT: Generar token firmado
    JWT-->>Auth: JWT con email y expiración
    Auth-->>API: Respuesta { token }
    API-->>React: HTTP 200 y token
    React->>React: Login guarda sesión y akuma_token
```

En registro, React muestra el resultado y pide iniciar sesión; al iniciar sesión guarda el JWT en `localStorage`. En solicitudes posteriores protegidas, el backend valida el JWT y consulta el rol actual del usuario en PostgreSQL.

### Navegación, catálogo y compra actual

```mermaid
flowchart TD
    Start([Abrir frontend]) --> Load["React carga sesión y datos locales"]
    Load --> Catalog["Catálogo inicial: src/data/productos.js"]
    Catalog --> Persisted{"¿Hay productos guardados<br/>en localStorage?"}
    Persisted -->|Sí| LocalCatalog["Usar catálogo local guardado"]
    Persisted -->|No| InitialCatalog["Usar catálogo inicial"]
    LocalCatalog --> Browse["Ver productos y ofertas"]
    InitialCatalog --> Browse
    Browse --> Add["Agregar producto al carrito"]
    Add --> Cart["Actualizar carrito en localStorage"]
    Cart --> Checkout{"¿Inició sesión?"}
    Checkout -->|No| Login["Ir a login"]
    Checkout -->|Sí| Order["Guardar pedido localmente"]
    Order --> Clear["Vaciar carrito local"]
    ProductAPI["API /api/products"] -.->|"CRUD disponible en backend;<br/>integración con React pendiente"| Browse
```

El catálogo, el carrito y los pedidos todavía se gestionan localmente en el frontend. El CRUD de backend se puede probar con Postman o REST Client.

## Flujo del CRUD de productos

Las lecturas de productos son públicas. Para crear, actualizar o eliminar, el cliente debe enviar un JWT de un usuario activo con `admin = true`.

```mermaid
sequenceDiagram
    actor Admin
    participant Client as Postman / REST Client
    participant Security as Spring Security
    participant JWT as JwtAuthenticationFilter
    participant UserRepo as UserRepository
    participant Controller as ProductController
    participant Service as ProductService
    participant ProductRepo as ProductRepository
    participant DB as PostgreSQL

    Admin->>Client: Enviar GET /api/products
    Client->>Controller: GET catálogo público
    Controller->>Service: findAll()
    Service->>ProductRepo: findAll ordenado por ID
    ProductRepo->>DB: SELECT productos
    DB-->>ProductRepo: Filas de productos
    ProductRepo-->>Service: Entidades
    Service-->>Controller: DTOs
    Controller-->>Client: HTTP 200 + productos

    Admin->>Client: POST, PUT o DELETE con Bearer JWT
    Client->>Security: Solicitud protegida
    Security->>JWT: Validar token y extraer email
    JWT->>UserRepo: Buscar usuario activo
    UserRepo->>DB: Consultar rol admin
    DB-->>Security: ROLE_ADMIN o ROLE_USER
    alt Es administrador
        Security->>Controller: Autorizar operación
        Controller->>Service: Crear, actualizar o eliminar
        Service->>ProductRepo: Persistir cambios
        ProductRepo->>DB: INSERT, UPDATE o DELETE
        DB-->>Client: HTTP 201, 200 o 204
    else No es administrador
        Security-->>Client: HTTP 401 o 403
    end
```

## Modelo de datos

```mermaid
erDiagram
    USERS {
        BIGINT id PK
        VARCHAR username UK
        VARCHAR email UK
        VARCHAR password
        BOOLEAN active
        BOOLEAN admin
    }

    PRODUCTOS {
        BIGINT id PK
        VARCHAR nombre
        BIGINT precio
        VARCHAR imagen
        TEXT descripcion
    }
```

Los productos no tienen relación con usuarios en el esquema actual. `imagen` almacena una URL; el backend no recibe ni almacena archivos de imagen.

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
| Documentación de API | Swagger UI mediante springdoc-openapi 3.2.1 |

Requisitos de desarrollo:

- Docker Desktop con Docker Compose para iniciar el backend y PostgreSQL.
- Node.js y npm compatibles con la versión de Vite declarada en `package.json`.
- Postman es opcional; también está disponible `client.http` para REST Client en VS Code.

## Clonar las aplicaciones

Clona cada rama en una carpeta separada:

```powershell
git clone --branch main --single-branch https://github.com/axbrogi23/AkumaTech_Frontend
git clone --branch main --single-branch https://github.com/axbrogi23/AkumaTech_Backend
```

## Iniciar el backend y PostgreSQL

Docker Compose inicia ambos servicios con valores locales de desarrollo. No necesitas instalar Java, Gradle ni PostgreSQL, ni crear un archivo `.env`.

Desde PowerShell, en la carpeta del backend:

```powershell
docker compose up --build -d
docker compose ps
```

La primera compilación descarga las imágenes y dependencias, así que requiere internet y puede tardar unos minutos. La API queda disponible en `http://localhost:7778`; Compose espera a que PostgreSQL esté listo antes de iniciar el backend. Los puertos se publican solo en `localhost`. Para ver los registros, ejecuta `docker compose logs -f backend` y pulsa `Ctrl+C` para salir de ellos.

Los valores predeterminados son solo para desarrollo local, no para producción. Si quieres personalizarlos, puedes crear un `.env` usando `.env.example`; no es necesario para ejecutar el proyecto.

### Alternativa: iniciar el backend con Gradle

Como alternativa, puedes iniciar todo con Gradle. Esta opción requiere JDK 27 y Docker Desktop. Desde PowerShell, en la raíz del repositorio, ejecuta:

```powershell
.\gradlew.bat bootRun
```

Gradle inicia PostgreSQL en Docker, espera a que esté listo y luego ejecuta el backend en el equipo. Si el backend ya estaba en Docker, Gradle lo detiene para liberar el puerto. No necesitas crear `.env`; si existe, Gradle utiliza sus valores. Pulsa `Ctrl+C` para detener el backend. Para volver al modo completamente Docker, ejecuta `docker compose up -d`.

Para detener los servicios sin borrar los datos:

```powershell
docker compose down
```

Los datos de PostgreSQL permanecen en un volumen. No uses `docker compose down -v` salvo que quieras borrarlos permanentemente. Para reconstruir la imagen después de cambiar código, ejecuta otra vez `docker compose up --build -d`.

### Iniciar el frontend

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

URL base de autenticación: `http://localhost:7778/api/auth`. URL base del catálogo: `http://localhost:7778/api/products`.

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| `POST` | `/api/auth/register` | Público | Registra un usuario y devuelve un JWT. |
| `POST` | `/api/auth/login` | Público | Valida credenciales y devuelve un JWT. |
| `GET` | `/api/auth/users` | Administrador | Devuelve usuarios y su estado activo. |
| `DELETE` | `/api/auth/delete/{email}` | Administrador | Desactiva al usuario sin borrar el registro. |
| `GET` | `/api/products` | Público | Lista el catálogo ordenado por ID. |
| `GET` | `/api/products/{id}` | Público | Devuelve un producto. |
| `POST` | `/api/products` | Administrador | Crea un producto. |
| `PUT` | `/api/products/{id}` | Administrador | Reemplaza los datos de un producto. |
| `DELETE` | `/api/products/{id}` | Administrador | Elimina un producto. |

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

### Documentación interactiva con Swagger

La API está documentada con **Swagger UI** usando `springdoc-openapi` 3.2.1. Con el backend en ejecución quedan disponibles:

| Recurso | URL |
|---|---|
| Swagger UI | `http://localhost:7778/swagger-ui/index.html` |
| Especificación OpenAPI en JSON | `http://localhost:7778/v3/api-docs` |

La interfaz agrupa los endpoints por controlador (`auth-controller` y `product-controller`) e indica para cada uno el método HTTP, la ruta, los parámetros, el cuerpo esperado y los códigos de respuesta.

Las operaciones marcadas como de administrador requieren token: se obtiene con `POST /api/auth/login`, se copia el valor de `token` y se pega en el botón **Authorize** de Swagger UI. El esquema `bearerAuth` agrega automáticamente la cabecera `Authorization: Bearer <token>` a las peticiones que se ejecutan desde la interfaz.

La configuración de título, versión y esquema de seguridad está en `src/main/java/com/akuma/tech/config/OpenApiConfig.java`.

### CRUD de productos

Las rutas de productos usan el prefijo `http://localhost:7778/api/products`. El cuerpo para crear o actualizar un producto es:

```json
{
  "nombre": "Mouse Gamer",
  "precio": 49990,
  "imagen": "https://ejemplo.com/mouse.png",
  "descripcion": "Mouse inalámbrico para gaming."
}
```

`nombre` e `imagen` son obligatorios; `precio` debe ser un entero positivo. `descripcion` puede quedar vacía. La respuesta mantiene los nombres de campos que ya utiliza el frontend: `id`, `nombre`, `precio`, `imagen` y `descripcion`.

| Operación | Solicitud | Respuesta |
|---|---|---|
| Listar | `GET /api/products` | `200 OK`, arreglo de productos |
| Consultar | `GET /api/products/{id}` | `200 OK` o `404 Not Found` |
| Crear | `POST /api/products` | `201 Created` y producto creado |
| Actualizar | `PUT /api/products/{id}` | `200 OK` o `404 Not Found` |
| Eliminar | `DELETE /api/products/{id}` | `204 No Content` o `404 Not Found` |

`POST`, `PUT` y `DELETE` requieren `Authorization: Bearer <JWT>` de un usuario con `admin = true` en PostgreSQL. `DELETE` elimina el producto de forma permanente.

## Crear una cuenta administradora

El registro asigna `admin = false`. Para dar permisos a una cuenta registrada, abre `psql` dentro del contenedor PostgreSQL:

```powershell
docker compose exec postgres psql -U authuser -d authdb
```

En `psql`, marca la cuenta usando su email:

```sql
UPDATE users SET admin = TRUE WHERE email = 'admin@example.com';
SELECT email, admin, active FROM users WHERE email = 'admin@example.com';
```

Comprueba que `UPDATE` indique una fila afectada y que `admin` y `active` sean `true`. Después inicia sesión con esa cuenta y usa el JWT de la respuesta en las solicitudes protegidas, incluidos `POST`, `PUT` y `DELETE` de productos. Si la consulta devuelve cero filas, verifica que el email exista en `authdb`.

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

### Probar el CRUD de productos

Para listar el catálogo, envía `GET http://localhost:7778/api/products`; no requiere token. Para crear, actualizar o eliminar, configura **Authorization → Bearer Token** con el JWT de administrador y usa:

- `POST http://localhost:7778/api/products` para crear, con el JSON de producto mostrado en la sección CRUD.
- `PUT http://localhost:7778/api/products/{id}` para reemplazar los campos de un producto.
- `DELETE http://localhost:7778/api/products/{id}` para eliminarlo.

El archivo [productos.http](./productos.http) incluye solicitudes de REST Client para listar, consultar, crear, actualizar y eliminar productos. Reemplaza el correo y la contraseña de ejemplo del administrador antes de enviar el login. [client.http](./client.http) contiene las solicitudes de autenticación y usuarios.

## Persistencia y migraciones

Los usuarios se guardan en la tabla `users`. El backend almacena identificador, nombre de usuario, email, contraseña codificada, estado activo y el indicador de administrador. El email también se usa como nombre de usuario.

Flyway ejecuta las migraciones en `src/main/resources/db/migration`:

| Archivo | Cambio |
|---|---|
| `V1__Create_user_table.sql` | Crea la tabla inicial de usuarios. |
| `V2__Add_admin_flag.sql` | Agrega el indicador de administrador, inicialmente `false`. |
| `V3__Create_and_seed_product_catalog.sql` | Crea `productos` y carga los 14 productos iniciales del catálogo del frontend. |

La tabla de productos conserva los campos del catálogo frontend: `id`, `nombre`, `precio`, `imagen` y `descripcion`. Los productos se copian de `src/data/productos.js` de la rama `main`; las imágenes que el frontend importaba localmente se sirven mediante URL pública del repositorio. Flyway ejecuta la carga inicial una sola vez; las operaciones posteriores se realizan con la API CRUD.

JPA está configurado con `spring.jpa.hibernate.ddl-auto=update` para desarrollo. Antes de usar en producción, revisa la estrategia de esquema, seguridad, secretos y permisos.

El frontend guarda sesión, token, catálogo, carrito y pedidos en `localStorage`; el catálogo, carrito y pedidos aún no se sincronizan con el backend.

## Pruebas

### Backend

Las pruebas con Gradle son opcionales y requieren JDK 27 en el equipo. No necesitas Java ni ejecutar Gradle para iniciar la aplicación con Docker Compose.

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
- El frontend todavía no consume la API de productos; su catálogo, carrito y pedidos continúan en `localStorage`.
- El backend no ofrece endpoints para carrito ni pedidos.
- `spring.jpa.hibernate.ddl-auto=update` y la configuración actual son para desarrollo; no se deben desplegar sin revisar y endurecer.

## Documentación relacionada

- [README del frontend en la rama `main`](https://github.com/axbrogi23/AkumaTech_SpringBoot/blob/main/README.md)
- [Catálogo original de productos del frontend](https://github.com/axbrogi23/AkumaTech_SpringBoot/blob/main/src/data/productos.js)
