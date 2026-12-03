# Arquitectura de Yalliq

Yalliq tiene tres clientes (dos portales web y la app móvil), tres backends independientes, un servicio de voz a texto y una sola base PostgreSQL en Neon.

## Diagrama general

```mermaid
flowchart LR
    subgraph Clientes
        APP["App móvil del estudiante<br/>Android · Kotlin + Jetpack Compose<br/>Retrofit · minSdk 24"]
        WADM["Portal de administración<br/>React 19 + Vite 8 + Bootstrap 5"]
        WDOC["Portal docente<br/>React 19 + Vite 8 + Bootstrap 5"]
    end

    subgraph Backends
        ADM["Backend Admin<br/>Django 6.1 + Django REST Framework<br/>JWT (SimpleJWT) · puerto 8000"]
        DOC["Backend Docente<br/>Spring Boot 4.0 · Java 21<br/>JPA + Flyway · puerto 8081"]
        EST["Backend Estudiante<br/>Spring Boot 4.1 · Java 21<br/>JdbcClient + Flyway · puerto 8082"]
    end

    VOZ["Servicio de voz<br/>FastAPI + faster-whisper<br/>puerto 8090"]

    DISCO[("Carpeta de audios<br/>~/plataforma-educativa")]
    DB[("PostgreSQL en Neon<br/>base plataforma_educativa")]
    MINEDU["Biblioteca Escolar Digital<br/>(Minedu, API pública)"]

    WADM -- "HTTPS /api · JWT" --> ADM
    WDOC -- "HTTPS /api/auth, /api/docente" --> DOC
    APP -- "/api/estudiante<br/>login con PIN, retos, grabaciones" --> EST
    APP -- "/api/estudiante<br/>mapa, tareas, preguntas, imágenes" --> DOC

    EST -- "POST /transcribir<br/>(audio WAV)" --> VOZ

    ADM -- "SQL" --> DB
    DOC -- "SQL" --> DB
    EST -- "SQL" --> DB

    EST -- "guarda grabaciones" --> DISCO
    DOC -- "lee grabaciones,<br/>guarda respuestas y libros" --> DISCO

    ADM -- "sincroniza recursos oficiales" --> MINEDU
    DOC -- "descarga PDF de libros" --> MINEDU
```

## Piezas

| Pieza | Carpeta | Tecnología | Puerto | Responsable |
|---|---|---|---|---|
| App móvil del estudiante | `app-movil/` | Android, Kotlin, Jetpack Compose, Retrofit | (cliente) | Karla |
| Portal de administración | `web-portal/admin/` | React 19, Vite 8, Bootstrap 5 | 5174 en desarrollo | Daniela |
| Portal docente | `web-portal/docente/` | React 19, Vite 8, Bootstrap 5 | 5173 en desarrollo | Noemí |
| Backend Admin | `backend/admin/` | Django 6.1, Django REST Framework, SimpleJWT, drf-spectacular | 8000 | Daniela |
| Backend Docente | `backend/usuario/docente/` | Spring Boot 4.0, Java 21, Spring Data JPA, Flyway, springdoc | 8081 | Noemí |
| Backend Estudiante | `backend/usuario/estudiante/` | Spring Boot 4.1, Java 21, JdbcClient, Flyway | 8082 | Karla |
| Servicio de voz | `backend/ia/voz/` | Python, FastAPI, Uvicorn, faster-whisper | 8090 | Karla |
| Base de datos | (Neon) | PostgreSQL administrado | 5432 | Todo el equipo |

## Cómo se comunican

- **Portal admin → Backend Admin (Django).** Colegios, docentes, roles y permisos, catálogo de lecturas, recursos oficiales y las reglas de evaluación (voz, ortografía, puntuación y desbloqueo). Inicio de sesión con JWT.
- **Portal docente → Backend Docente.** Aulas, estudiantes, grupos, fragmentos de libros con preguntas e imágenes, asignación de tareas, revisión y calificación de evidencias. El docente inicia sesión con la cuenta que creó el admin (tabla `usuarios`).
- **App móvil → dos backends.**
  - Backend Estudiante (`api.base.url`): ingreso con código de aula y PIN, niveles, lecciones, retos de lectura, escritura y oralidad, grabaciones, premios.
  - Backend Docente (`api.docente.url`): mapa de niveles, tareas asignadas, preguntas de la tarea, imágenes del fragmento y comentarios del docente.
- **Backend Estudiante → Servicio de voz.** Envía la grabación a `POST /transcribir` y recibe las palabras con sus tiempos. Luego compara lo leído con el texto esperado y calcula precisión, estrellas y puntos. Este servicio solo lo usa el backend estudiante; no se expone a internet.
- **Base compartida.** Cada backend crea y migra **solo sus tablas** (Django con sus migraciones; los Spring Boot con Flyway y una tabla de historial propia). Las tablas de otros módulos se leen. Detalle en [mer.md](mer.md).
- **Carpeta de audios compartida.** El backend estudiante guarda las grabaciones y el backend docente las lee para que el docente las escuche. Ambos deben apuntar a la misma carpeta.

## Flujo de una grabación

```mermaid
sequenceDiagram
    autonumber
    participant A as App móvil
    participant E as Backend Estudiante (8082)
    participant F as Carpeta de audios
    participant V as Servicio de voz (8090)
    participant B as PostgreSQL (Neon)
    participant D as Portal docente / Backend Docente (8081)

    A->>E: POST grabación (WAV, hasta 12 MB)
    E->>F: guarda el archivo
    E->>B: inserta evidencia y evidencia_lectura (estado procesando)
    E-->>A: id de la evidencia (sigue procesando)
    E->>V: POST /transcribir (en segundo plano)
    V-->>E: palabras con inicio, fin y probabilidad
    E->>B: guarda palabras, precisión, estrellas y puntos
    A->>E: GET /evidencias/{id}/estado y /resultado
    E-->>A: estrellas, puntos y nivel desbloqueado
    D->>B: lista evidencias pendientes
    D->>F: reproduce el audio
    D->>B: aprueba o corrige la nota
```

## Despliegue

Cómo poner todo esto en un servidor: [DESPLIEGUE.md](../DESPLIEGUE.md).
