# Yalliq

Plataforma educativa gamificada para que niñas y niños de primaria de escuelas rurales multigrado del Perú mejoren su lectura, su comprensión y su expresión oral, con una app móvil, dos portales web y un servicio de inteligencia artificial que escucha su lectura en voz alta.

![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-Java_21-6DB33F?logo=springboot&logoColor=white)
![FastAPI](https://img.shields.io/badge/FastAPI-Whisper-009688?logo=fastapi&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Neon-4169E1?logo=postgresql&logoColor=white)

---

## Contenido

1. [El problema y la propuesta](#el-problema-y-la-propuesta)
2. [Módulos](#módulos)
3. [Arquitectura](#arquitectura)
4. [Tecnologías](#tecnologías)
5. [Estructura del repositorio](#estructura-del-repositorio)
6. [Funcionalidades de la app](#funcionalidades-de-la-app)
7. [Cómo ejecutarlo](#cómo-ejecutarlo)
8. [Pruebas e integración continua](#pruebas-e-integración-continua)
9. [Documentación](#documentación)
10. [Metodología y equipo](#metodología-y-equipo)
11. [Mejoras futuras](#mejoras-futuras)
12. [Capturas](#capturas)

---

## El problema y la propuesta

En las escuelas rurales multigrado un solo docente atiende a la vez a estudiantes de varios grados. Es difícil escuchar leer en voz alta a cada niño, darle práctica a su medida y llevar el registro de su avance en comprensión lectora y oralidad.

Yalliq propone:

- **Para el estudiante**, una app que convierte la práctica en una aventura: un mapa de niveles, una mascota (el koala), estrellas, racha diaria y premios. El niño lee en voz alta, la IA lo escucha y le devuelve su resultado.
- **Para el docente**, un portal donde arma tareas con libros oficiales del Minedu, escucha las lecturas grabadas, califica y sigue el avance de su aula.
- **Para la administración**, un portal para gestionar cuentas, colegios y las reglas con que se evalúa y se desbloquea cada nivel.

El contenido sigue el área de **Comunicación** del Currículo Nacional del Minedu: sus tres competencias (se comunica oralmente, lee diversos tipos de textos y escribe diversos tipos de textos) y los ciclos de primaria: **III** (1.º y 2.º), **IV** (3.º y 4.º) y **V** (5.º y 6.º). Los ejercicios y los retos de escritura cambian según el ciclo del estudiante.

---

## Módulos

### Administración (Daniela)

Backend en Django y portal web en React.

- Inicio de sesión con JWT, usuarios, roles y permisos.
- Creación de cuentas de docentes.
- Colegios (código modular, región, provincia, distrito) y asignación de docentes a cada colegio.
- Catálogo de lecturas y recursos oficiales.
- Configuración de la evaluación: umbral de precisión de lectura por grado, reglas de ortografía y palabras permitidas, reglas de puntuación por tipo de reto y **reglas de desbloqueo** de niveles (estrellas y puntaje mínimos).
- Reportes por colegio y por aula, mapa de calor, y exportación a Excel y PDF.
- Documentación de la API con Swagger (`/api/docs/`).

### Docente (Noemí)

Backend en Spring Boot y portal web en React.

- Registro de aulas multigrado, estudiantes con avatar y PIN, y grupos.
- **Biblioteca** de libros oficiales del Minedu: ver el PDF, sus páginas y recortar imágenes.
- **Fragmentos**: textos tomados de los libros, con sus imágenes.
- **Tareas** (asignaciones) a un aula o a un grupo, con fecha límite, imágenes y preguntas de comprensión.
- **Evidencias**: escuchar la lectura grabada del estudiante, leer sus textos, aprobar, corregir y comentar.
- **Calificación** de las respuestas a las preguntas (escritas o por voz).
- Dashboard del aula y detalle de cada estudiante (fluidez, escritura, resultados de los retos).
- Documentación de la API con Swagger (`/swagger-ui.html`).

### Estudiante (Karla)

App Android y su backend en Spring Boot.

- Ingreso con código de aula, elección del perfil con avatar y PIN. La cuenta se bloquea por unos minutos tras varios PIN incorrectos.
- App gamificada: mapa de niveles, lecciones, tareas del docente, logros y premios.
- El backend recibe las grabaciones, las envía al servicio de voz, califica la lectura y deja la evidencia para el docente.
- Revisión ortográfica de los textos según el grado.

### IA de voz

Servicio en Python (FastAPI) con **Whisper** (`faster-whisper`, en español).

- Recibe el audio WAV de la lectura y devuelve la transcripción con el tiempo de cada palabra.
- Solo lo llama el backend estudiante. La app nunca habla directamente con él.
- El backend estudiante alinea palabra por palabra lo que el niño leyó con el texto, calcula la **precisión** y la compara con el umbral de su grado que configuró la administración. Con eso asigna puntos y estrellas.

---

## Arquitectura

```mermaid
flowchart LR
    subgraph Clientes
        APP["App móvil Android<br/>Kotlin + Compose"]
        WD["Portal docente<br/>React + Vite"]
        WA["Portal admin<br/>React + Vite"]
    end

    subgraph Servicios
        EST["Backend estudiante<br/>Spring Boot · puerto 8082"]
        DOC["Backend docente<br/>Spring Boot · puerto 8081"]
        ADM["Backend admin<br/>Django · puerto 8000"]
        VOZ["Servicio de voz<br/>FastAPI + Whisper · puerto 8090"]
    end

    DB[("PostgreSQL en Neon<br/>base compartida")]
    AUD[/"Carpeta de audios<br/>compartida"/]

    APP -->|niveles, lecturas, premios| EST
    APP -->|tareas: preguntas e imágenes| DOC
    WD --> DOC
    WA --> ADM
    EST -->|audio WAV| VOZ
    EST --> DB
    DOC --> DB
    ADM --> DB
    EST -->|guarda las grabaciones| AUD
    DOC -->|el docente las escucha| AUD
```

- **Una sola base de datos**, cada módulo dueño de sus tablas. Los backends Spring Boot crean las suyas con Flyway, cada uno con su propia tabla de historial (`flyway_historial_estudiante` y `flyway_historial_docente`). Django crea las del módulo admin con sus migraciones. Las tablas de otro módulo solo se leen.
- La lectura se procesa **en segundo plano**: la app sube la grabación y no espera a Whisper. Si no hay internet, la grabación queda pendiente y se sube sola cuando vuelve la conexión.

---

## Tecnologías

| Módulo | Tecnologías |
|---|---|
| App móvil | Kotlin, Jetpack Compose, Material 3, MVVM, Navigation Compose, Retrofit + Gson, OkHttp, Coroutines, Coil, WorkManager. Android 7.0 o superior (minSdk 24). |
| Backend estudiante | Java 21, Spring Boot 4, Spring Web MVC, Spring Data JPA y JdbcClient, Flyway, Bean Validation, PostgreSQL. |
| Backend docente | Java 21, Spring Boot 4, Spring Web MVC, Spring Data JPA, Flyway, springdoc-openapi (Swagger), Apache PDFBox, Lombok, PostgreSQL. |
| Backend admin | Python, Django, Django REST Framework, Simple JWT, django-cors-headers, drf-spectacular (Swagger), openpyxl y reportlab (reportes), psycopg2. |
| Portales web | React 19, Vite, Bootstrap 5 y Bootstrap Icons. El portal docente usa además React Router y Vitest. |
| IA de voz | Python, FastAPI, Uvicorn, faster-whisper (modelo `small` por defecto). |
| Base de datos | PostgreSQL alojado en Neon. |
| Integración continua | GitHub Actions. |

---

## Estructura del repositorio

```
PROYECTO-INTEGRADOR/
├── .github/workflows/        Integración continua: un flujo por módulo
├── app-movil/                App Android del estudiante (Kotlin + Compose)
├── backend/
│   ├── admin/                Backend de administración (Django)
│   ├── ia/voz/               Servicio de voz a texto (FastAPI + Whisper)
│   └── usuario/
│       ├── docente/          Backend docente (Spring Boot)
│       └── estudiante/       Backend estudiante (Spring Boot)
├── web-portal/
│   ├── admin/                Portal web de administración (React)
│   └── docente/              Portal web del docente (React)
└── docs/capturas/            Capturas de pantalla para este README
```

---

## Funcionalidades de la app

- **Mapa de niveles.** Un camino de niveles de lectura, escritura y oralidad que se desbloquean en orden. Para pasar al siguiente hay que lograr las estrellas y el puntaje mínimos que fija la administración. El koala acompaña y celebra cada avance.
- **Lectura evaluada por IA.** El niño lee un texto de su grado en voz alta. Whisper transcribe la grabación, el backend compara palabra por palabra y la app le muestra su precisión, sus estrellas y las palabras por mejorar. El docente recibe la grabación como evidencia.
- **Escritura.** Retos de escritura según el ciclo, con un mínimo de palabras, contador en pantalla y revisión ortográfica antes de enviar.
- **Tareas.** Pestaña con las tareas del docente: estado, fecha límite, nota, imágenes con zoom y preguntas que se responden escribiendo o con la voz.
- **Ejercicios por ciclo.** Antes y después de cada lectura hay ejercicios armados con el mismo texto y un banco propio: sílabas, escucha y elige, completa, ordena, une pares, arma la oración, dictado, conectores, tildes y conjugación, según el ciclo. Cambian en cada intento y no se repiten en 7 días.
- **Lecciones.** Unidades de práctica por tema que se abren en orden, con estrellas por lección.
- **Mis habilidades.** Una barra de avance por competencia: lectura en voz alta, comprensión, ortografía, vocabulario y más.
- **Racha y premios.** Días seguidos de práctica, hojitas de eucalipto como moneda, tres desafíos diarios con su cofre, insignias por racha y un protector de racha que se compra con hojitas.

---

## Cómo ejecutarlo

### Requisitos

- JDK 21
- Python 3.12 o superior
- Node.js 22
- Android Studio con Android SDK, y un teléfono Android con depuración USB (o un emulador)
- Acceso a la base PostgreSQL del proyecto (Neon)

### Configuración local

Los datos de conexión y las claves no están en el repositorio. Cada integrante crea estos archivos en su computadora, y git los ignora:

| Parte | Archivo | Qué contiene |
|---|---|---|
| Backend estudiante | `backend/usuario/estudiante/src/main/resources/application-local.properties` | Conexión a la base (`spring.datasource.*`) |
| Backend docente | `backend/usuario/docente/src/main/resources/application-local.properties` | Conexión a la base (`spring.datasource.*`) |
| Backend admin | `backend/admin/.env` | `SECRET_KEY`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `DB_HOST`, `DB_PORT`, `DB_SSLMODE` |
| Portales web | `web-portal/admin/.env` y `web-portal/docente/.env` | `VITE_API_URL` (opcional: por defecto apuntan a los puertos locales) |
| App móvil | `app-movil/local.properties` | `api.base.url` (backend estudiante) y `api.docente.url` (backend docente) |
| Servicio de voz | Variables de entorno (opcionales) | `WHISPER_MODELO`, `WHISPER_DISPOSITIVO`, `WHISPER_TIPO` |

### Orden para levantarlo

**1. Servicio de voz (puerto 8090).** La primera transcripción descarga el modelo de Whisper.

```bash
cd backend/ia/voz
python -m venv .venv
.venv\Scripts\activate          # Windows (en Linux o macOS: source .venv/bin/activate)
pip install -r requirements.txt
uvicorn app:app --port 8090
```

**2. Backend estudiante (puerto 8082).** Al iniciar, aplica sus migraciones Flyway.

```bash
cd backend/usuario/estudiante
./mvnw spring-boot:run           # Windows: mvnw.cmd spring-boot:run
```

**3. Backend docente (puerto 8081).**

```bash
cd backend/usuario/docente
./mvnw spring-boot:run           # Windows: mvnw.cmd spring-boot:run
```

**4. Backend admin (puerto 8000).**

```bash
cd backend/admin
python -m venv venv
venv\Scripts\activate            # Windows (en Linux o macOS: source venv/bin/activate)
pip install -r requirements.txt
python manage.py runserver
```

**5. Portales web (Vite usa el puerto 5173, y el 5174 si el primero está ocupado).**

```bash
cd web-portal/docente            # o web-portal/admin
npm install
npm run dev
```

**6. App móvil.** Con el teléfono conectado por USB, se redirigen los puertos de los dos backends que usa la app:

```bash
adb reverse tcp:8082 tcp:8082
adb reverse tcp:8081 tcp:8081
```

Con `adb reverse`, en `app-movil/local.properties` las URL apuntan a `localhost` en esos puertos. En el emulador no hace falta: por defecto la app usa `10.0.2.2`. Luego, desde Android Studio o por consola:

```bash
cd app-movil
./gradlew installDebug           # Windows: gradlew.bat installDebug
```

Si se desconecta el cable, hay que repetir los `adb reverse`.

### Puertos

| Servicio | Puerto |
|---|---|
| Backend admin (Django) | 8000 |
| Backend docente (Spring Boot) | 8081 |
| Backend estudiante (Spring Boot) | 8082 |
| Servicio de voz (FastAPI) | 8090 |
| Portales web (Vite) | 5173 / 5174 |

---

## Pruebas e integración continua

| Módulo | Comando | Qué prueba |
|---|---|---|
| Backend estudiante | `./mvnw test` | Servicios, controladores y contenido de las migraciones (JUnit 5 y Mockito). La prueba que carga la aplicación completa necesita la configuración local de la base. |
| Backend docente | `./mvnw test` | Servicios y controladores (JUnit 5 y Mockito). |
| Backend admin | `python manage.py test` | Pruebas de Django en cada app. |
| Portal docente | `npm test` y `npm run lint` | Componentes con Vitest y Testing Library. |
| Portal admin | `npm run lint` y `npm run build` | Lint y compilación. |
| App móvil | `./gradlew testDebugUnitTest` | ViewModels y lógica (JUnit y corrutinas de prueba). |
| App móvil (en el teléfono) | `./gradlew connectedDebugAndroidTest` | Pantallas con Compose UI Test. |
| Servicio de voz | `pip install -r requirements-dev.txt` y luego `pytest` | API del servicio. |

**GitHub Actions** corre un flujo por módulo en cada push o pull request a `main` que toque su carpeta:

| Flujo | Qué hace |
|---|---|
| `estudiante-api` | `./mvnw -B test` con JDK 21 |
| `docente-api` | `./mvnw -B test` con JDK 21 |
| `admin-api` | `manage.py check`, revisión de migraciones pendientes y `manage.py test` con Python 3.13 |
| `admin-web` y `docente-web` | `npm ci`, lint y build con Node 22 |
| `mobile` | Pruebas unitarias (`testDebugUnitTest`) y compilación del APK (`assembleDebug`) |

---

## Documentación

| Documento | Contenido |
|---|---|
| [Modelo entidad-relación](docs/diagramas/mer.md) | Todas las tablas de la base, sus relaciones y qué módulo es dueño de cada una. |
| [Arquitectura](docs/diagramas/arquitectura.md) | App móvil, portales web, los tres backends con sus puertos, el servicio de voz y la base en Neon. |
| [Diagrama de Gantt](docs/diagramas/gantt.md) | Planificación de los sprints del proyecto. |
| [Guía de despliegue](docs/DESPLIEGUE.md) | Cómo instalar todo en un servidor: requisitos, variables de entorno, Nginx, APK de producción y Docker. |

---

## Metodología y equipo

El proyecto se desarrolló con **Scrum**, en sprints con historias de usuario (US) divididas en tareas (T). Los identificadores aparecen en el código y en los commits.

- **Una rama fija por integrante** durante todo el proyecto: `movil-karla`, `web-noemi` y `admin-daniela`. Al terminar una historia se abre un pull request hacia `main`.
- **Cada integrante es dueña de su módulo y de sus tablas.** Las tablas de las demás solo se leen, y los cambios que cruzan módulos se coordinan antes.
- Commits con prefijos convencionales: `feat`, `fix`, `style`, `docs`.

| Integrante | Rol | Módulo | GitHub |
|---|---|---|---|
| Karla | Scrum Master | Estudiante: app móvil y backend estudiante | [estefany2311](https://github.com/estefany2311) |
| Noemí | Desarrolladora | Docente: backend y portal docente | [noemidelacruz-blip](https://github.com/noemidelacruz-blip) |
| Daniela | Desarrolladora | Administración: backend y portal admin | [danielavila-stack](https://github.com/danielavila-stack) |

---

## Mejoras futuras

- **Koala tutor.** Que el koala, la mascota de la app, guíe al estudiante durante la práctica: le dé pistas cuando se equivoca, le explique por qué y le proponga qué repasar.
- **Respuestas escritas para los grados mayores.** Que en 5.º y 6.º las preguntas de comprensión se respondan también con textos más largos, revisados con la misma ortografía y criterios de su ciclo.

---

## Capturas

### Portal de administración
| Inicio | Catálogo de libros |
|:---:|:---:|
| <img src="docs/capturas/admin-inicio.png" width="420"> | <img src="docs/capturas/admin-catalogo.png" width="420"> |

### Portal docente
| Inicio de sesión | Dashboard del aula |
|:---:|:---:|
| <img src="docs/capturas/docente-login.png" width="420"> | <img src="docs/capturas/docente-dashboard.png" width="420"> |

| Mis fragmentos |
|:---:|
| <img src="docs/capturas/docente-fragmentos.png" width="860"> |

### App móvil del estudiante
| Código de aula | ¿Quién eres? | Mapa de aventura |
|:---:|:---:|:---:|
| <img src="docs/capturas/movil-codigo-aula.png" width="230"> | <img src="docs/capturas/movil-quien-eres.png" width="230"> | <img src="docs/capturas/movil-mapa.png" width="230"> |

| Resultado con IA | Ejercicio | Logros |
|:---:|:---:|:---:|
| <img src="docs/capturas/movil-resultado.png" width="230"> | <img src="docs/capturas/movil-ejercicio.png" width="230"> | <img src="docs/capturas/movil-logros.png" width="230"> |