# Guía para iniciar AkumaTech Backend y presentarlo

Docker Compose inicia PostgreSQL y el backend Spring Boot juntos. No necesitas instalar Java, Gradle ni PostgreSQL en el equipo donde ejecutarás la presentación.

## 1. Comprobar los requisitos

- Docker Desktop instalado y en ejecución (incluye Docker Compose).
- Postman para la demostración de la API (opcional).

En PowerShell, desde la carpeta del repositorio, comprueba Docker:

```powershell
docker --version
docker compose version
```

Si el puerto local `5433` está ocupado, crea un `.env` opcional desde `.env.example` y cambia `POSTGRES_PORT` por un puerto libre.

## 2. Iniciar todo con Docker

```powershell
docker compose up --build -d
docker compose ps
```

La primera vez Docker construye la imagen del backend y descarga dependencias, así que puede tardar unos minutos y requiere internet. Espera a que `postgres` aparezca como `healthy` y `backend` como `running`. La API queda disponible en `http://localhost:7778`.

Para ver el arranque del backend:

```powershell
docker compose logs -f backend
```

Pulsa **Ctrl+C** para salir de los logs; esto no detiene los contenedores.

```powershell
docker compose down
```

`docker compose down` detiene la aplicación y la base de datos, pero conserva los datos en un volumen. Para volver a iniciar, ejecuta `docker compose up -d`. Para reconstruir el backend después de cambiar código, usa `docker compose up --build -d`. No uses `docker compose down -v` salvo que quieras borrar permanentemente los datos.

## 3. Asegurar que haya un administrador para la demo

Las solicitudes para listar y consultar productos son públicas. Crear, actualizar y eliminar requieren una cuenta activa con `admin = true`.

Si ya tienes una cuenta administradora en el volumen local, usa su correo y contraseña en Postman. Para promover una cuenta registrada sin instalar pgAdmin, abre otra terminal en la carpeta del proyecto y entra a PostgreSQL dentro del contenedor:

```powershell
docker compose exec postgres psql -U authuser -d authdb
```

En `psql`, ejecuta:

```sql
SELECT email, admin, active
FROM users
WHERE email = 'CORREO_DE_LA_CUENTA';
```

Si la cuenta ya existe y necesitas habilitarla para la presentación:

```sql
UPDATE users
SET admin = TRUE, active = TRUE
WHERE email = 'CORREO_DE_LA_CUENTA';
```

Comprueba que la consulta afectó una fila y que `admin` y `active` aparecen como `true`. Si no existe ninguna cuenta, primero registra una mediante `POST http://localhost:7778/api/auth/register` con un correo y contraseña de prueba; luego promuévela con el `UPDATE` anterior.

Para salir de `psql`, escribe `\q`. No necesitas instalar ni configurar PostgreSQL o pgAdmin en el host.

## 4. Importar y configurar la colección de Postman

1. En Postman, selecciona **Import → Files**.
2. Importa `AkumaTech - Productos.postman_collection.json`.
3. Abre las variables de la colección y configura:
   - `baseUrl`: `http://localhost:7778/api`
   - `adminEmail`: el correo de la cuenta administradora
   - `adminPassword`: la contraseña de esa cuenta
   - `productId`: un ID existente para probar la consulta individual
4. No exportes ni compartas la colección mientras contenga la contraseña o el token.

## 5. Demostrar los productos

Ejecuta estas solicitudes de la colección en orden:

1. **Listar productos** — `GET /products`; no requiere token.
2. **Obtener producto por ID** — `GET /products/{{productId}}`; no requiere token.
3. **Iniciar sesión como administrador** — obtiene el JWT y lo guarda automáticamente como `token`.
4. **Crear producto** — `POST /products`; requiere administrador. Guarda el ID devuelto como `createdProductId`.
5. **Obtener producto creado** — consulta el producto recién creado.
6. **Actualizar producto creado** — `PUT /products/{{createdProductId}}`; requiere administrador.
7. **Eliminar producto creado** — `DELETE /products/{{createdProductId}}`; requiere administrador y elimina el registro permanentemente.

La colección espera `201 Created` al crear y `204 No Content` al eliminar. Para repetir la demostración después de eliminar, ejecuta de nuevo **Crear producto** antes de actualizar o eliminar.

## Si algo falla

- **Error de contraseña de PostgreSQL / SQL State 28P01:** cambiar `POSTGRES_PASSWORD` después de crear el volumen no cambia la contraseña dentro de la base ya inicializada. Conserva el valor original o restablécelo en la base.
- **Docker no inicia o el puerto local está ocupado:** comprueba que Docker Desktop esté en ejecución. Si `5433` está ocupado, crea `.env` desde `.env.example`, cambia `POSTGRES_PORT` y vuelve a ejecutar `docker compose up -d`.
- **La base no aparece como `healthy`:** consulta `docker compose logs postgres`.
- **Respuesta 401 al iniciar sesión:** comprueba el correo y la contraseña de la cuenta.
- **Respuesta 403 al crear, actualizar o eliminar:** inicia sesión con una cuenta activa que tenga `admin = true` y vuelve a ejecutar la solicitud de login para obtener un token nuevo.
- **El puerto 7778 ya está ocupado:** detén el backend que ocupa el puerto o cambia el puerto publicado en `compose.yaml`.
