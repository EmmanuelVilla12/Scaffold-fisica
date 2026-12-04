# CrediYa

Proyecto de microservicios generado con el
[Scaffold Clean Architecture de Bancolombia](https://github.com/bancolombia/scaffold-clean-architecture) (plugin 5.2.1).

| Carpeta | Contenido |
|---|---|
| `crediya-autenticacion/` | Microservicio de autenticación: registro y consulta de usuarios (HU 1) |
| `crediya-solicitudes/` | Microservicio de solicitudes (pendiente) |
| `docker-compose.yml` | PostgreSQL + microservicio de autenticación |

## Tecnologías

Java 21 · Spring Boot 4 (Web MVC) · Spring Data JPA · PostgreSQL 16 · Lombok · Gradle 9.4.1 · Docker · JUnit 5 + Mockito · ArchUnit

Proyecto generado con:

```bash
gradle cleanArchitecture --package=co.com.crediya --type=imperative --name=crediya-autenticacion-ms --lombok=true --java-version=21
./gradlew generateModel --name=user
./gradlew generateUseCase --name=user
./gradlew generateDrivenAdapter --type=jpa
./gradlew generateEntryPoint --type=restmvc
```

---

## Historia de Usuario 1: Registrar usuarios en el sistema

> Como administrador/asesor del sistema, quiero registrar un nuevo usuario proporcionando sus datos
> personales básicos, incluyendo nombres y apellidos por separado, para mantener un registro claro
> y ordenado de los clientes potenciales.

### Criterios de aceptación y dónde se cumplen

| Criterio | Implementación |
|---|---|
| Registrar nombre, apellido, fecha de nacimiento, dirección, teléfono, correo y salario base | `POST /api/v1/usuarios` → `UsuarioController` → `RegistrarUsuarioUseCase` |
| `nombre`, `apellido`, `email` y `salarioBase` no pueden ser nulos ni vacíos | Validación en `RegistrarUsuarioUseCase` → **400** con el detalle de cada campo |
| El correo no puede estar registrado por otro solicitante | `existsByEmail` en el caso de uso + restricción `uk_usuario_email` en la tabla → **409** |
| Formato de email válido y salario numérico entre 0 y 15.000.000 | Regex de email y rango en el caso de uso; un salario no numérico lo rechaza el manejador global → **400** |
| La información queda guardada permanentemente | Tabla `usuario` en PostgreSQL (volumen de Docker `crediya-pgdata`) |

### Requisitos técnicos

| Requisito | Implementación |
|---|---|
| Arquitectura hexagonal | El dominio (`model`, `usecase`) no depende de Spring ni de JPA; usa los puertos `UsuarioRepository` y `RolRepository`, que implementan los adaptadores JPA |
| Persistencia transaccional | `@Transactional` en `UsuarioRepositoryAdapter.save` (y `readOnly` en las consultas) |
| Logs de traza | `TraceIdFilter` asigna un `traceId` a cada petición; aparece en todos los logs y en el header `X-Trace-Id`. El correo se enmascara en los logs |
| Manejo de excepciones | `GlobalExceptionHandler`: toda excepción se convierte en una respuesta JSON controlada; los errores inesperados devuelven un mensaje genérico sin detalles internos |

Adicional: `GET /api/v1/usuarios` (lista) y `GET /api/v1/usuarios/{id}` (detalle, 404 si no existe).

### Estructura

```
crediya-autenticacion/
├── domain/
│   ├── model/        Usuario, Rol, gateways (puertos), BusinessException, TipoError
│   └── usecase/      RegistrarUsuarioUseCase, ConsultarUsuariosUseCase
├── infrastructure/
│   ├── driven-adapters/jpa-repository/   UsuarioEntity, RolEntity, adaptadores JPA
│   └── entry-points/api-rest/            UsuarioController, DTOs, GlobalExceptionHandler, TraceIdFilter
├── applications/app-service/             MainApplication, configuración (application.yaml)
└── deployment/
    ├── Dockerfile
    ├── db/init.sql                       Esquema de base de datos
    └── postman/                          Colección de Postman
```

### Modelo de base de datos

```mermaid
erDiagram
    ROL ||--o{ USUARIO : tiene
    ROL {
        bigserial id_rol PK
        varchar nombre UK
        varchar descripcion
    }
    USUARIO {
        bigserial id_usuario PK
        varchar nombre
        varchar apellido
        varchar email UK
        varchar documento_identidad
        varchar telefono
        date fecha_nacimiento
        varchar direccion
        bigint id_rol FK
        numeric salario_base
    }
```

Roles iniciales: `ADMIN` (1), `ASESOR` (2), `CLIENTE` (3). Si no se envía `idRol`, el usuario se registra como `CLIENTE`.
El salario tiene además una restricción `CHECK (salario_base BETWEEN 0 AND 15000000)` en la base.

---

## Cómo ejecutarlo

Requisitos: Docker y Java 21.

```bash
# 1. Compilar y ejecutar las pruebas (genera el jar)
cd crediya-autenticacion
./gradlew build

# 2. Levantar PostgreSQL y el microservicio
cd ..
docker compose up -d --build
```

La API queda en `http://localhost:8080`. Para detenerla: `docker compose down`
(agrega `-v` para borrar también los datos).

Para desarrollo sin Docker para la app: `docker compose up -d postgres` y luego `./gradlew bootRun`.

### Conexión a la base de datos

| Host | Puerto | Base | Usuario | Contraseña |
|---|---|---|---|---|
| `localhost` | `5432` | `crediya_autenticacion` | `crediya` | `crediya` |

```bash
docker exec -it crediya-postgres psql -U crediya -d crediya_autenticacion -c "SELECT * FROM usuario"
```

---

## Endpoints

Colección de Postman: `crediya-autenticacion/deployment/postman/crediya-autenticacion.postman_collection.json`

### `POST /api/v1/usuarios`

```json
{
  "nombre": "Carlos",
  "apellido": "Ramírez",
  "email": "carlos.ramirez@correo.com",
  "documentoIdentidad": "1098765432",
  "telefono": "3109876543",
  "fechaNacimiento": "1990-08-15",
  "direccion": "Carrera 45 # 12-34",
  "idRol": 3,
  "salarioBase": 4200000
}
```

`idRol`, `documentoIdentidad`, `telefono`, `fechaNacimiento` y `direccion` son opcionales.

| Caso | Respuesta |
|---|---|
| Datos válidos | **201 Created** + header `Location: /api/v1/usuarios/{id}` + usuario creado |
| Correo ya registrado | **409** `CORREO_YA_REGISTRADO` |
| Campos obligatorios vacíos, email inválido o salario fuera de rango | **400** `DATOS_INVALIDOS` con la lista de errores |
| Salario no numérico o JSON mal formado | **400** `DATOS_INVALIDOS` |
| `idRol` inexistente | **400** `ROL_NO_ENCONTRADO` |
| Error inesperado | **500** `ERROR_INTERNO` con mensaje genérico |

Ejemplo de error:

```json
{
  "timestamp": "2026-12-04T03:03:37.969Z",
  "status": 400,
  "codigo": "DATOS_INVALIDOS",
  "mensaje": "Los datos del usuario no son válidos",
  "detalles": [
    "El campo email no tiene un formato válido",
    "El campo salarioBase debe estar entre 0 y 15000000"
  ],
  "path": "/api/v1/usuarios",
  "traceId": "dad18c8e-35c7-467e-9329-36d63842d7c5"
}
```

### `GET /api/v1/usuarios` y `GET /api/v1/usuarios/{id}`

| Caso | Respuesta |
|---|---|
| Lista | **200** con todos los usuarios ordenados por id (`[]` si no hay) |
| Id existente | **200** con el usuario |
| Id inexistente | **404** `USUARIO_NO_ENCONTRADO` |
| Id no numérico | **400** `DATOS_INVALIDOS` |

---

## Pruebas

```bash
cd crediya-autenticacion
./gradlew test
```

46 pruebas automatizadas (JUnit 5 + Mockito + ArchUnit):

| Módulo | Qué prueba |
|---|---|
| `usecase` | Validaciones, correo duplicado, rol por defecto/inexistente, límites del salario, consultas |
| `api-rest` | Códigos HTTP, formato de errores, JSON inválido, `traceId` |
| `jpa-repository` | Mapeo entidad ↔ dominio, traducción de la restricción de correo único |
| `app-service` | Reglas de arquitectura limpia (ArchUnit) |

## Evidencias

Pruebas hechas en Postman contra el microservicio corriendo en Docker (`docker compose up -d`).
Las imágenes están en la carpeta [`evidencias/`](evidencias/).

### 1. Registro exitoso de un usuario: `POST /api/v1/usuarios` → 201 Created

Se registra con todos sus datos; al no enviar `idRol` queda con el rol `CLIENTE` (3).

![Registro exitoso](evidencias/01-post-registro-201.png)

### 2. Correo ya registrado → 409 Conflict

Criterio: el correo no puede estar registrado por otro solicitante.

![Correo repetido](evidencias/02-post-correo-repetido-409.png)

### 3. Campo obligatorio vacío → 400 Bad Request

Criterio: `nombre`, `apellido`, `email` y `salarioBase` no pueden ser nulos ni vacíos.

![Email vacío](evidencias/03-post-email-vacio-400.png)

### 4. Salario no numérico → 400 Bad Request

Criterio: el salario base debe ser un valor numérico. La excepción de Jackson se maneja y el cliente
recibe un mensaje claro en lugar de un error interno.

![Salario no numérico](evidencias/04-post-salario-no-numerico-400.png)

### 5. Consulta de usuarios: `GET /api/v1/usuarios` → 200 OK

![Lista de usuarios](evidencias/05-get-lista-usuarios-200.png)

### 6. Usuario inexistente: `GET /api/v1/usuarios/{id}` → 404 Not Found

![Usuario no existe](evidencias/06-get-usuario-no-existe-404.png)

### 7. Datos guardados permanentemente en PostgreSQL

Criterio: la información del solicitante queda guardada en la base de datos (tabla `usuario` unida con `rol`).

![Tabla usuario](evidencias/07-base-de-datos-tabla-usuario.png)

### 8. Validación de la arquitectura y pruebas → BUILD SUCCESSFUL

El plugin valida la estructura de capas (`validateStructure`: *The project is valid*) y pasan todas las pruebas.

![Build exitoso](evidencias/08-pruebas-build-successful.png)
