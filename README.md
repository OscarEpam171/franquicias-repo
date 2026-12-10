# Franquicias API

API reactiva (Spring WebFlux + endpoints funcionales) para administrar franquicias,
sus sucursales y los productos ofertados en cada una, con persistencia en **MongoDB**.

Construida como prueba tecnica Backend. Resuelve los 8 criterios de aceptacion y,
adicionalmente, los puntos extra de: Docker, programacion funcional/reactiva, y los
3 endpoints de actualizacion de nombre (franquicia, sucursal, producto).

---

## Tabla de contenido

1. [Arquitectura y decisiones de diseno](#arquitectura-y-decisiones-de-diseno)
2. [Requisitos previos](#requisitos-previos)
3. [Como ejecutar en local](#como-ejecutar-en-local)
   - [Opcion A: Docker Compose (recomendada)](#opcion-a-docker-compose-recomendada)
   - [Opcion B: Maven Wrapper + Mongo local](#opcion-b-maven-wrapper--mongo-local)
4. [Documentacion interactiva (Swagger)](#documentacion-interactiva-swagger)
5. [Referencia de la API](#referencia-de-la-api)
6. [Ejemplos con curl](#ejemplos-con-curl)
7. [Ejecutar las pruebas](#ejecutar-las-pruebas)
8. [Estructura del proyecto](#estructura-del-proyecto)
9. [Solucion de problemas](#solucion-de-problemas)

---

## Arquitectura y decisiones de diseno

**Modelo de dominio**

```
Franchise (documento raiz en MongoDB)
 └── branches: List<Branch>      (sub-documento embebido)
       └── products: List<Product>  (sub-documento embebido)
```

Una franquicia se modela como un unico documento de MongoDB que embebe sus
sucursales, y cada sucursal embebe sus productos. Esto evita joins/lookups y
encaja de forma natural con la jerarquia franquicia -> sucursal -> producto
descrita en el enunciado.

`Franchise`, `Branch` y `Product` estan implementados como **Java records**
(inmutables), lo cual refuerza un estilo funcional en el modelo de dominio.

**Stack tecnico**

| Capa | Tecnologia | Por que |
|---|---|---|
| Framework | Spring Boot 3.5.x | Requisito del enunciado |
| Web | Spring WebFlux, con **endpoints funcionales** (`RouterFunction`/`HandlerFunction`) en vez de `@RestController` | Punto extra de "programacion funcional, reactiva" |
| Persistencia | MongoDB (driver reactivo, `spring-boot-starter-data-mongodb-reactive`) | Requisito del enunciado (lista de opciones: Redis, MySQL, MongoDB, Dynamo); el modelo anidado franquicia/sucursal/producto es un calce natural para documentos |
| Build | Maven (con **Maven Wrapper**, no requiere tener Maven instalado) | Reproducibilidad |
| Empaquetado | Docker (multi-stage build) + Docker Compose | Punto extra de Docker |
| Documentacion API | springdoc-openapi (Swagger UI) | Facilitar explorar/probar la API |
| Pruebas | JUnit 5, Reactor `StepVerifier`, Mockito, `WebTestClient`, MongoDB embebido (Flapdoodle) | Pruebas de extremo a extremo sin depender de Docker/Mongo real |

**Por que endpoints funcionales en lugar de `@RestController`**

Spring WebFlux soporta dos estilos equivalentes: el anotado (`@RestController`)
y el funcional (`RouterFunction` + `HandlerFunction`), donde las rutas se
componen de forma declarativa como funciones puras `ServerRequest -> Mono<ServerResponse>`.
Se eligio el estilo funcional (ver `config/RouterConfig.java` y
`handler/FranchiseHandler.java`) para cubrir explicitamente el punto extra de
"programacion funcional, reactiva" del enunciado, combinado con el uso
pervasivo de `Mono`/`Flux` (sin ninguna llamada bloqueante) en todas las capas.

**Por que operaciones atomicas de MongoDB en vez de leer-modificar-guardar**

Las mutaciones sobre sucursales/productos (agregar, eliminar, renombrar,
actualizar stock) usan operadores atomicos de MongoDB (`$push`, `$pull`,
`$set` con `arrayFilters`) a traves de `ReactiveMongoTemplate`
(`repository/FranchiseMongoDao.java`), en lugar de cargar todo el documento,
modificarlo en memoria y volver a guardarlo. Esto evita condiciones de
carrera cuando dos peticiones concurrentes modifican la misma franquicia
(por ejemplo, dos ajustes de stock simultaneos sobre el mismo producto).

---

## Requisitos previos

### Opcion A (recomendada): Docker

- [Docker Desktop](https://www.docker.com/products/docker-desktop/) instalado y corriendo (incluye Docker Compose).
- No se necesita Java, Maven ni MongoDB instalados en el equipo: todo corre dentro de contenedores.

### Opcion B: entorno local con Java

- JDK 21 o superior.
- No se necesita tener Maven instalado: el proyecto incluye **Maven Wrapper**
  (`mvnw` / `mvnw.cmd`), que descarga la version correcta de Maven la primera vez que se usa.
- Una instancia de MongoDB accesible (local, en Docker suelto, o remota). Ver detalle abajo.

---

## Como ejecutar en local

Primero, clona el repositorio y entra a la carpeta del proyecto:

```bash
git clone https://github.com/OscarEpam171/franquicias-repo.git
cd franquicias-repo
```

### Opcion A: Docker Compose (recomendada)

Levanta en un solo paso la base de datos MongoDB **y** la API, ya conectadas entre si:

```bash
docker compose up --build
```

- La API queda disponible en `http://localhost:8080`.
- MongoDB queda disponible en `localhost:27017` (por si se quiere inspeccionar con
  `mongosh`, MongoDB Compass, etc.).
- Los datos de Mongo persisten entre reinicios en el volumen nombrado `mongo-data`.

Para detener todo:

```bash
docker compose down
```

Para detener y **borrar tambien los datos** persistidos de Mongo:

```bash
docker compose down -v
```

Para ver logs de la API en vivo:

```bash
docker compose logs -f app
```

### Opcion B: Maven Wrapper + Mongo local

1. **Levantar solo una instancia de MongoDB.** La forma mas simple, incluso sin instalar Mongo:

   ```bash
   docker run -d --name mongo-local -p 27017:27017 mongo:7.0.50
   ```

   (o instalar [MongoDB Community Server](https://www.mongodb.com/try/download/community) y
   dejarlo corriendo en el puerto por defecto `27017`).

2. **Compilar y ejecutar la aplicacion** con el wrapper de Maven (no requiere tener Maven instalado,
   solo JDK 21+):

   - Windows (PowerShell / cmd):
     ```powershell
     .\mvnw.cmd spring-boot:run
     ```
   - Linux / macOS / Git Bash:
     ```bash
     ./mvnw spring-boot:run
     ```

   Por defecto la aplicacion se conecta a `mongodb://localhost:27017/franquicias`
   (ver `src/main/resources/application.yml`). Si Mongo esta en otro host/puerto,
   sobreescribe la variable de entorno antes de levantar la app:

   ```bash
   export SPRING_DATA_MONGODB_URI=mongodb://usuario:clave@host:puerto/franquicias
   ./mvnw spring-boot:run
   ```

3. La API queda disponible en `http://localhost:8080`.

También se puede generar el jar y ejecutarlo directamente:

```bash
./mvnw -DskipTests package
java -jar target/franquicias-api.jar
```

---

## Documentacion interactiva (Swagger)

Con la aplicacion corriendo (cualquiera de las dos opciones):

- Swagger UI: http://localhost:8080/swagger-ui.html
- Especificacion OpenAPI (JSON): http://localhost:8080/api-docs
- Health check: http://localhost:8080/actuator/health

---

## Referencia de la API

URL base: `http://localhost:8080/api/v1/franchises`

| # | Metodo | Ruta | Descripcion | Criterio |
|---|---|---|---|---|
| 1 | `POST` | `/` | Crear una franquicia | #2 |
| 2 | `GET` | `/` | Listar todas las franquicias | utilitario |
| 3 | `GET` | `/{franchiseId}` | Obtener una franquicia | utilitario |
| 4 | `PATCH` | `/{franchiseId}` | Renombrar una franquicia | extra |
| 5 | `POST` | `/{franchiseId}/branches` | Agregar una sucursal a una franquicia | #3 |
| 6 | `PATCH` | `/{franchiseId}/branches/{branchId}` | Renombrar una sucursal | extra |
| 7 | `POST` | `/{franchiseId}/branches/{branchId}/products` | Agregar un producto a una sucursal | #4 |
| 8 | `DELETE` | `/{franchiseId}/branches/{branchId}/products/{productId}` | Eliminar un producto de una sucursal | #5 |
| 9 | `PATCH` | `/{franchiseId}/branches/{branchId}/products/{productId}/stock` | Modificar el stock de un producto | #6 |
| 10 | `PATCH` | `/{franchiseId}/branches/{branchId}/products/{productId}/name` | Renombrar un producto | extra |
| 11 | `GET` | `/{franchiseId}/top-stock-products` | Producto con mas stock por cada sucursal de la franquicia | #7 |

Todas las respuestas de error siguen este formato (HTTP 4xx/5xx):

```json
{
  "timestamp": "2026-12-09T15:30:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "No existe una franquicia con id 'abc'",
  "details": [],
  "path": "/api/v1/franchises/abc"
}
```

---

## Ejemplos con curl

> Los valores `FRANCHISE_ID`, `BRANCH_ID` y `PRODUCT_ID` se obtienen de la
> respuesta JSON de cada paso anterior (campo `id`).

**1. Crear una franquicia**

```bash
curl -i -X POST http://localhost:8080/api/v1/franchises \
  -H "Content-Type: application/json" \
  -d '{"name": "Tiendas La Economica"}'
```

**2. Agregar una sucursal**

```bash
curl -i -X POST http://localhost:8080/api/v1/franchises/FRANCHISE_ID/branches \
  -H "Content-Type: application/json" \
  -d '{"name": "Sucursal Centro"}'
```

**3. Agregar un producto a la sucursal**

```bash
curl -i -X POST http://localhost:8080/api/v1/franchises/FRANCHISE_ID/branches/BRANCH_ID/products \
  -H "Content-Type: application/json" \
  -d '{"name": "Camiseta talla M", "stock": 25}'
```

**4. Eliminar un producto**

```bash
curl -i -X DELETE http://localhost:8080/api/v1/franchises/FRANCHISE_ID/branches/BRANCH_ID/products/PRODUCT_ID
```

**5. Modificar el stock de un producto**

```bash
curl -i -X PATCH http://localhost:8080/api/v1/franchises/FRANCHISE_ID/branches/BRANCH_ID/products/PRODUCT_ID/stock \
  -H "Content-Type: application/json" \
  -d '{"stock": 100}'
```

**6. Producto con mas stock por sucursal, para una franquicia puntual**

```bash
curl -i http://localhost:8080/api/v1/franchises/FRANCHISE_ID/top-stock-products
```

Respuesta de ejemplo (una entrada por cada sucursal de la franquicia):

```json
[
  {
    "branchId": "b1",
    "branchName": "Sucursal Centro",
    "product": { "id": "p1", "name": "Camiseta talla M", "stock": 100 }
  },
  {
    "branchId": "b2",
    "branchName": "Sucursal Norte",
    "product": { "id": "p4", "name": "Pantalon", "stock": 40 }
  }
]
```

**7. Renombrar una franquicia / sucursal / producto (puntos extra)**

```bash
curl -i -X PATCH http://localhost:8080/api/v1/franchises/FRANCHISE_ID \
  -H "Content-Type: application/json" -d '{"name": "Nuevo nombre de franquicia"}'

curl -i -X PATCH http://localhost:8080/api/v1/franchises/FRANCHISE_ID/branches/BRANCH_ID \
  -H "Content-Type: application/json" -d '{"name": "Nuevo nombre de sucursal"}'

curl -i -X PATCH http://localhost:8080/api/v1/franchises/FRANCHISE_ID/branches/BRANCH_ID/products/PRODUCT_ID/name \
  -H "Content-Type: application/json" -d '{"name": "Nuevo nombre de producto"}'
```

**8. Consultar / listar**

```bash
curl -i http://localhost:8080/api/v1/franchises
curl -i http://localhost:8080/api/v1/franchises/FRANCHISE_ID
```

---

## Ejecutar las pruebas

```bash
./mvnw test
```

(en Windows: `.\mvnw.cmd test`)

Las pruebas **no requieren Docker ni una instancia de MongoDB real**: las
pruebas de integracion (`FranchiseHandlerIntegrationTest`) levantan el
contexto completo de Spring con un MongoDB embebido en proceso (Flapdoodle),
ejerciendo el flujo de negocio completo a traves de peticiones HTTP reales
contra las rutas funcionales. Las pruebas unitarias cubren el calculo puro
de "producto con mas stock" (`TopStockCalculatorTest`) y la logica de
orquestacion del servicio con mocks (`FranchiseServiceImplTest`).

---

## Estructura del proyecto

```
src/main/java/com/pruebatecnica/franquicias/
├── FranquiciasApiApplication.java   # Clase principal
├── domain/                          # Modelo de dominio inmutable (records)
│   ├── Franchise.java  Branch.java  Product.java  BranchTopProduct.java
├── dto/
│   ├── request/                     # DTOs de entrada (con validacion jakarta.validation)
│   └── response/                    # DTOs de salida
├── handler/FranchiseHandler.java    # Handlers funcionales (ServerRequest -> Mono<ServerResponse>)
├── config/
│   └── RouterConfig.java            # Definicion de rutas funcionales (RouterFunction)
├── service/
│   ├── FranchiseService.java / FranchiseServiceImpl.java   # Orquestacion + reglas de negocio
│   └── TopStockCalculator.java      # Funcion pura: producto con mas stock por sucursal
├── repository/
│   ├── FranchiseRepository.java     # CRUD basico (ReactiveMongoRepository)
│   └── FranchiseMongoDao.java       # Mutaciones atomicas sobre sub-documentos embebidos
├── exception/                       # Excepciones de dominio + manejador global de errores
└── validation/RequestValidator.java # Validacion manual de DTOs (necesaria en endpoints funcionales)
```

---

## Solucion de problemas

- **`docker compose up` falla porque el puerto 27017 u 8080 ya esta en uso**:
  detener el proceso que lo esta usando, o cambiar el mapeo de puertos en
  `docker-compose.yml` (por ejemplo `"8081:8080"`).
- **Al ejecutar `./mvnw` por primera vez tarda bastante**: es normal, esta
  descargando Maven y todas las dependencias del proyecto; en ejecuciones
  posteriores usa la cache local (`~/.m2`).
- **`./mvnw` falla con un error de version de Java**: verificar que
  `JAVA_HOME` apunte a un JDK 21+ (`java -version`). El proyecto requiere
  Java 21 como minimo (configurado en `pom.xml`).
- **La aplicacion no logra conectarse a MongoDB** (`MongoSocketOpenException`,
  timeouts): confirmar que el contenedor/servicio de Mongo este corriendo y
  que `SPRING_DATA_MONGODB_URI` apunte al host/puerto correctos. Dentro de
  Docker Compose el host es el nombre del servicio (`mongo`), no `localhost`.
