# Modelo entidad-relación (MER)

Yalliq usa **una sola base PostgreSQL en Neon** que comparten los tres backends. Cada tabla tiene **un módulo dueño**: solo ese módulo la crea y la cambia con sus migraciones; los demás módulos la leen (y en pocos casos escriben filas, sin cambiar su estructura).

Fuentes de este diagrama:

| Módulo | Tecnología | Migraciones | Tabla de historial |
|---|---|---|---|
| Admin (Daniela) | Django | `backend/admin/*/models.py` y `*/migrations/` | `django_migrations` |
| Docente (Noemí) | Spring Boot + Flyway | `backend/usuario/docente/src/main/resources/db/migration` (V1 a V26) | `flyway_historial_docente` |
| Estudiante (Karla) | Spring Boot + Flyway | `backend/usuario/estudiante/src/main/resources/db/migration` (V1 a V17) | `flyway_historial_estudiante` |

Las tablas internas de Django (`django_migrations`, `django_session`, `django_content_type`, `django_admin_log`, `auth_permission`, `auth_group` y relacionadas) no se dibujan.

## Dueño de cada tabla

| Tabla | Dueño | Origen |
|---|---|---|
| `usuarios`, `roles`, `permisos`, `rol_permisos` | Admin | app `usuarios` |
| `colegios`, `colegio_docentes` | Admin | app `instituciones` |
| `lecturas`, `recursos_oficiales`, `recursos_lectura` | Admin | app `catalogo` |
| `configuracion_evaluacion`, `historial_configuracion`, `configuracion_ortografia`, `palabras_permitidas`, `reglas_puntuacion`, `reglas_desbloqueo` | Admin | app `configuracion` |
| `grado`, `aula`, `aula_grado` | Docente | V1, V3 |
| `estudiante`, `avatar` | Docente | V2, V4, V5 |
| `asignacion` | Docente | V6, V19, V24 |
| `nivel`, `progreso` | Docente | V7 |
| `grupo`, `grupo_alumno` | Docente | V8 |
| `evaluacion` | Docente | V9 |
| `evidencia` | Docente | V10, V13 a V16, V18, V20 |
| `puntaje_estudiante` | Docente | V12 |
| `historial_calificacion` | Docente | V17 |
| `puntaje_nivel_estudiante` | Docente | V21 |
| `sesion_docente` | Docente | V22 |
| `fragmento_docente` | Docente | V23, V24 |
| `fragmento_pregunta`, `respuesta_pregunta`, `calificacion_preguntas` | Docente | V25 |
| `fragmento_imagen` | Docente | V26 |
| `sesion_estudiante` | Estudiante | V1 |
| `intento_login` | Estudiante | V2 |
| `intento_reto` | Estudiante | V3 |
| `consigna_nivel` | Estudiante | V4 |
| `diccionario_grado` | Estudiante | V5 |
| `evidencia_lectura`, `evidencia_palabra`, `evidencia_resultado_palabra` | Estudiante | V6 a V11 |
| `lectura_base`, `lectura_base_ejercicio` | Estudiante | V11, V12 |
| `banco_ejercicio`, `ejercicio_visto` | Estudiante | V13 |
| `unidad`, `leccion`, `leccion_progreso` | Estudiante | V14 |
| `premio_estudiante` | Estudiante | V15 |
| `reto_escritura` | Estudiante | V16, V17 |

Escrituras cruzadas (sin cambiar la estructura de la tabla):

- El backend estudiante inserta filas en `evidencia` y en `progreso` (tablas del docente) cuando el alumno entrega un reto o desbloquea un nivel.
- El backend docente lee `usuarios` y `roles` para el inicio de sesión, y `recursos_oficiales` y `lecturas` para los libros.
- El backend estudiante lee `reglas_puntuacion`, `reglas_desbloqueo`, `configuracion_evaluacion`, `configuracion_ortografia` y `palabras_permitidas`.

## Convenciones del diagrama

- Los nombres de las entidades llevan el prefijo del módulo dueño en el comentario de su clave primaria: `[ADMIN]`, `[DOCENTE]` o `[ESTUDIANTE]`.
- Línea continua: llave foránea real en la base.
- Línea punteada: relación lógica (se guarda el id, pero sin `FOREIGN KEY`, porque la tabla es de otro módulo o la relación se arma en el código).
- Solo se muestran las columnas principales; los `CHECK` y los valores por defecto están en las migraciones.

## MER principal

Las 14 tablas centrales del sistema, solo con su clave primaria y las llaves que las unen entre sí (las llaves hacia tablas que no están aquí se omiten).

```mermaid
erDiagram
    colegios {
        bigint id PK "[ADMIN]"
    }
    colegio_docentes {
        bigint id PK "[ADMIN]"
        bigint colegio_id FK
        bigint docente_id FK
    }
    usuarios {
        bigint id PK "[ADMIN] docentes y administradores"
    }
    lecturas {
        bigint id PK "[ADMIN] catalogo"
        bigint creado_por_id FK
    }
    aula {
        bigint id PK "[DOCENTE]"
        bigint docente_id "logica: usuarios"
    }
    estudiante {
        bigint id PK "[DOCENTE]"
        bigint aula_id FK
    }
    nivel {
        smallint id PK "[DOCENTE]"
    }
    progreso {
        bigint id PK "[DOCENTE]"
        bigint estudiante_id FK
        smallint nivel_id FK
    }
    fragmento_docente {
        bigint id PK "[DOCENTE]"
        bigint docente_id "logica: usuarios"
    }
    asignacion {
        bigint id PK "[DOCENTE]"
        bigint lectura_id FK
        bigint fragmento_id FK
        bigint estudiante_id FK
    }
    evidencia {
        bigint id PK "[DOCENTE]"
        bigint estudiante_id FK
        smallint nivel_id FK
    }
    fragmento_pregunta {
        bigint id PK "[DOCENTE]"
        bigint fragmento_id FK
    }
    respuesta_pregunta {
        bigint id PK "[DOCENTE]"
        bigint asignacion_id FK
        bigint pregunta_id FK
    }
    puntaje_nivel_estudiante {
        bigint id PK "[DOCENTE]"
        bigint estudiante_id FK
        smallint nivel_id FK
    }

    colegios ||--o{ colegio_docentes : "tiene"
    usuarios ||--o| colegio_docentes : "trabaja en"
    usuarios |o--o{ lecturas : "crea"
    usuarios ||..o{ aula : "docente dueno"
    usuarios ||..o{ fragmento_docente : "recorta"
    aula ||--o{ estudiante : "agrupa"
    estudiante ||--o{ progreso : "avanza"
    nivel ||--o{ progreso : "en"
    estudiante ||--o{ evidencia : "entrega"
    nivel ||--o{ evidencia : "de"
    estudiante ||--o{ puntaje_nivel_estudiante : "obtiene"
    nivel ||--o{ puntaje_nivel_estudiante : "en"
    estudiante ||--o{ asignacion : "recibe"
    lecturas |o--o{ asignacion : "se asigna"
    fragmento_docente |o--o{ asignacion : "se asigna"
    fragmento_docente ||--o{ fragmento_pregunta : "tiene"
    asignacion ||--o{ respuesta_pregunta : "recibe"
    fragmento_pregunta ||--o{ respuesta_pregunta : "se responde"
```

## MER por módulo

### Módulo Admin (Django)

Las 15 tablas que crea Django con sus columnas; de otros módulos solo aparece la llave de `nivel`, que usa `reglas_desbloqueo`.

```mermaid
erDiagram
    roles {
        bigint id PK "[ADMIN]"
        varchar nombre UK "ADMIN, DOCENTE"
    }
    permisos {
        bigint id PK "[ADMIN]"
        varchar modulo
        varchar accion "ver, crear, editar, desactivar"
        varchar codigo UK
        varchar descripcion
    }
    rol_permisos {
        bigint id PK "[ADMIN]"
        bigint rol_id FK
        bigint permiso_id FK
    }
    usuarios {
        bigint id PK "[ADMIN]"
        varchar username UK
        varchar email UK
        varchar password
        varchar first_name
        varchar last_name
        boolean is_active
        boolean is_staff
        boolean is_superuser
        timestamp last_login
        timestamp date_joined
        bigint rol_id FK
    }
    colegios {
        bigint id PK "[ADMIN]"
        varchar codigo_modular UK "7 digitos"
        varchar nombre
        varchar region
        varchar provincia
        varchar distrito
        boolean activo
        timestamp creado_en
        timestamp actualizado_en
    }
    colegio_docentes {
        bigint id PK "[ADMIN]"
        bigint colegio_id FK
        bigint docente_id FK,UK "un colegio por docente"
        timestamp asignado_en
    }
    lecturas {
        bigint id PK "[ADMIN]"
        varchar titulo
        text texto
        varchar tipo_reto "lectura, escritura, oralidad"
        smallint grado "1 a 6"
        varchar dificultad
        boolean activo
        varchar fuente "manual, oficial"
        varchar url_recurso
        bigint docente_id "logica: usuarios"
        bigint creado_por_id FK
        timestamp creado_en
        timestamp actualizado_en
    }
    recursos_oficiales {
        bigint id PK "[ADMIN]"
        varchar uuid UK
        varchar titulo
        text descripcion
        smallint grado
        varchar competencia
        json temas
        varchar url_recurso
        varchar url_pdf
        boolean activo
        bigint lectura_id FK
        timestamp sincronizado_en
    }
    recursos_lectura {
        bigint id PK "[ADMIN]"
        bigint lectura_id FK
        varchar tipo "imagen, audio"
        varchar archivo
        varchar nombre_original
        int tamano
        varchar descripcion
        bigint subido_por_id FK
        timestamp creado_en
    }
    configuracion_evaluacion {
        bigint id PK "[ADMIN]"
        smallint grado UK
        smallint umbral_precision
        numeric tolerancia_pausas
        smallint palabras_por_minuto
        bigint actualizado_por_id FK
        timestamp actualizado_en
    }
    historial_configuracion {
        bigint id PK "[ADMIN]"
        smallint grado
        varchar campo
        varchar valor_anterior
        varchar valor_nuevo
        bigint usuario_id FK
        timestamp fecha
    }
    configuracion_ortografia {
        bigint id PK "[ADMIN]"
        smallint grado UK
        varchar sensibilidad "baja, media, alta"
        boolean ignorar_tildes
        bigint actualizado_por_id FK
        timestamp actualizado_en
    }
    palabras_permitidas {
        bigint id PK "[ADMIN]"
        varchar palabra UK "sin distinguir mayusculas"
        bigint creado_por_id FK
        timestamp creado_en
    }
    reglas_puntuacion {
        bigint id PK "[ADMIN]"
        varchar tipo_reto UK
        smallint puntos
        smallint umbral_1_estrella
        smallint umbral_2_estrellas
        smallint umbral_3_estrellas
        bigint actualizado_por_id FK
        timestamp actualizado_en
    }
    reglas_desbloqueo {
        bigint id PK "[ADMIN]"
        smallint nivel_id UK "logica: nivel"
        smallint estrellas_minimas "0 a 3"
        smallint puntaje_minimo
        bigint actualizado_por_id FK
        timestamp actualizado_en
    }
    nivel {
        smallint id PK "[DOCENTE] solo la llave"
    }

    roles ||--o{ usuarios : "tiene"
    roles ||--o{ rol_permisos : "otorga"
    permisos ||--o{ rol_permisos : "se asigna en"
    colegios ||--o{ colegio_docentes : "tiene"
    usuarios ||--o| colegio_docentes : "trabaja en"
    usuarios |o--o{ lecturas : "crea"
    lecturas |o--o{ recursos_oficiales : "importada de"
    lecturas ||--o{ recursos_lectura : "tiene"
    usuarios |o--o{ recursos_lectura : "sube"
    usuarios |o--o{ configuracion_evaluacion : "actualiza"
    usuarios |o--o{ historial_configuracion : "registra"
    usuarios |o--o{ configuracion_ortografia : "actualiza"
    usuarios |o--o{ palabras_permitidas : "agrega"
    usuarios |o--o{ reglas_puntuacion : "actualiza"
    usuarios |o--o{ reglas_desbloqueo : "actualiza"
    nivel ||..o| reglas_desbloqueo : "regla"
```

### Módulo Docente (Spring Boot)

Las 21 tablas que crea Flyway del backend docente con sus columnas; de otros módulos solo aparecen las llaves de `usuarios`, `lecturas` y `recursos_oficiales`.

```mermaid
erDiagram
    grado {
        smallint id PK "[DOCENTE]"
        varchar nombre UK
        smallint orden
    }
    aula {
        bigint id PK "[DOCENTE]"
        varchar nombre
        varchar codigo UK "codigo para entrar desde la app"
        bigint docente_id "logica: usuarios"
        timestamp creado_en
    }
    aula_grado {
        bigint aula_id PK,FK "[DOCENTE]"
        smallint grado_id PK,FK
    }
    avatar {
        smallint id PK "[DOCENTE]"
        varchar nombre UK
        varchar url
    }
    estudiante {
        bigint id PK "[DOCENTE]"
        varchar nombres
        varchar apellidos
        bigint aula_id FK
        smallint grado_id FK
        smallint avatar_id FK
        varchar pin_hash
        boolean activo
        timestamp creado_en
    }
    nivel {
        smallint id PK "[DOCENTE]"
        smallint orden UK
        varchar nombre
        varchar tipo_reto "lectura, escritura, oralidad"
        varchar descripcion
        boolean activo
    }
    progreso {
        bigint id PK "[DOCENTE]"
        bigint estudiante_id FK
        smallint nivel_id FK
        varchar estado "bloqueado, desbloqueado, completado"
        int puntos
        timestamp actualizado_en
    }
    grupo {
        bigint id PK "[DOCENTE]"
        bigint aula_id FK
        varchar nombre
        varchar descripcion
        timestamp creado_en
    }
    grupo_alumno {
        bigint grupo_id PK,FK "[DOCENTE]"
        bigint estudiante_id PK,FK
    }
    evaluacion {
        bigint id PK "[DOCENTE]"
        bigint estudiante_id FK
        varchar competencia
        smallint puntaje "0 a 100"
        timestamp evaluado_en
    }
    evidencia {
        bigint id PK "[DOCENTE]"
        bigint estudiante_id FK
        smallint nivel_id FK
        varchar tipo "audio, texto"
        varchar audio_url
        text texto
        text resultado_ia
        text transcripcion
        smallint puntaje_ia
        smallint puntaje_fluidez
        text palabras_marcadas
        varchar estado_revision "pendiente, aprobada, rechazada, corregida"
        smallint calificacion_final
        text motivo_correccion
        text comentario
        timestamp creado_en
        timestamp revisado_en
    }
    historial_calificacion {
        bigint id PK "[DOCENTE]"
        bigint evidencia_id FK
        bigint docente_id "logica: usuarios"
        smallint nota_ia
        smallint nota_docente
        text motivo
        varchar accion "aprobada, corregida"
        timestamp creado_en
    }
    puntaje_estudiante {
        bigint id PK "[DOCENTE]"
        bigint estudiante_id FK,UK
        int puntos
        int estrellas
        timestamp actualizado_en
    }
    puntaje_nivel_estudiante {
        bigint id PK "[DOCENTE]"
        bigint estudiante_id FK
        smallint nivel_id FK
        smallint nota "0 a 100"
        int puntos
        int estrellas "0 a 3"
        timestamp actualizado_en
    }
    sesion_docente {
        bigint id PK "[DOCENTE]"
        bigint docente_id "logica: usuarios"
        char acceso_hash UK
        timestamp acceso_expira
        char refresh_hash UK
        timestamp refresh_expira
        timestamp creado_en
    }
    fragmento_docente {
        bigint id PK "[DOCENTE]"
        bigint docente_id "logica: usuarios"
        bigint libro_id "logica: recursos_oficiales"
        varchar libro_titulo
        int pagina_desde
        int pagina_hasta
        varchar titulo
        text texto
        varchar tipo_reto
        smallint grado
        boolean activo
        timestamp creado_en
    }
    asignacion {
        bigint id PK "[DOCENTE]"
        bigint lectura_id FK "o fragmento_id, solo uno"
        bigint fragmento_id FK
        bigint estudiante_id FK
        timestamp fecha_asignacion
        date fecha_limite
        varchar estado "pendiente, entregada"
        timestamp entregada_en
    }
    fragmento_pregunta {
        bigint id PK "[DOCENTE]"
        bigint fragmento_id FK
        smallint orden "1 a 10"
        varchar enunciado
        varchar tipo_respuesta "texto, audio"
    }
    respuesta_pregunta {
        bigint id PK "[DOCENTE]"
        bigint asignacion_id FK
        bigint pregunta_id FK
        varchar texto "o audio_ruta, solo uno"
        varchar audio_ruta
        timestamp enviada_en
    }
    calificacion_preguntas {
        bigint id PK "[DOCENTE]"
        bigint asignacion_id FK,UK
        smallint nota "0 a 20"
        varchar comentario
        timestamp calificada_en
    }
    fragmento_imagen {
        bigint id PK "[DOCENTE]"
        bigint fragmento_id FK
        smallint orden "1 a 5"
        int pagina
        varchar tamano "pequena, mediana, grande"
        int ancho
        int alto
        bytea datos
    }
    usuarios {
        bigint id PK "[ADMIN] solo la llave"
    }
    lecturas {
        bigint id PK "[ADMIN] solo la llave"
    }
    recursos_oficiales {
        bigint id PK "[ADMIN] solo la llave"
    }

    aula ||--o{ aula_grado : "atiende"
    grado ||--o{ aula_grado : "se dicta en"
    aula ||--o{ estudiante : "agrupa"
    grado ||--o{ estudiante : "cursa"
    avatar |o--o{ estudiante : "elige"
    aula ||--o{ grupo : "tiene"
    grupo ||--o{ grupo_alumno : "incluye"
    estudiante ||--o{ grupo_alumno : "pertenece"
    estudiante ||--o{ progreso : "avanza"
    nivel ||--o{ progreso : "en"
    estudiante ||--o{ evaluacion : "recibe"
    estudiante ||--o{ evidencia : "entrega"
    nivel ||--o{ evidencia : "de"
    evidencia ||--o{ historial_calificacion : "registra"
    estudiante ||--o| puntaje_estudiante : "acumula"
    estudiante ||--o{ puntaje_nivel_estudiante : "obtiene"
    nivel ||--o{ puntaje_nivel_estudiante : "en"
    estudiante ||--o{ asignacion : "recibe"
    lecturas |o--o{ asignacion : "se asigna"
    fragmento_docente |o--o{ asignacion : "se asigna"
    fragmento_docente ||--o{ fragmento_pregunta : "tiene"
    fragmento_docente ||--o{ fragmento_imagen : "tiene"
    asignacion ||--o{ respuesta_pregunta : "recibe"
    fragmento_pregunta ||--o{ respuesta_pregunta : "se responde"
    asignacion ||--o| calificacion_preguntas : "se califica"
    usuarios ||..o{ aula : "docente dueno"
    usuarios ||..o{ sesion_docente : "inicia sesion"
    usuarios ||..o{ fragmento_docente : "recorta"
    usuarios ||..o{ historial_calificacion : "califica"
    recursos_oficiales ||..o{ fragmento_docente : "libro"
```

### Módulo Estudiante (Spring Boot)

Las 17 tablas que crea Flyway del backend estudiante con sus columnas; de otros módulos solo aparecen las llaves de `estudiante`, `nivel`, `evidencia`, `asignacion`, `fragmento_docente` y `lecturas`.

```mermaid
erDiagram
    sesion_estudiante {
        char token_hash PK "[ESTUDIANTE]"
        bigint estudiante_id "logica: estudiante"
        timestamp creada_en
        timestamp expira_en
    }
    intento_login {
        bigint estudiante_id PK "[ESTUDIANTE] logica: estudiante"
        smallint fallidos
        timestamp bloqueado_hasta
    }
    intento_reto {
        bigint id PK "[ESTUDIANTE]"
        bigint estudiante_id "logica: estudiante"
        smallint nivel_id "logica: nivel"
        int puntos
        smallint estrellas "0 a 3"
        timestamp realizado_en
    }
    consigna_nivel {
        smallint nivel_id PK "[ESTUDIANTE] logica: nivel"
        varchar consigna
        varchar pista
        varchar ilustracion
        smallint palabras_minimas
        timestamp actualizado_en
    }
    reto_escritura {
        bigint id PK "[ESTUDIANTE]"
        smallint ciclo "3, 4, 5"
        varchar tipo "oraciones, carta, cuento..."
        varchar consigna
        varchar pista
        varchar ilustracion
        smallint palabras_minimas
        boolean activo
    }
    diccionario_grado {
        bigint id PK "[ESTUDIANTE]"
        smallint grado "1 a 6"
        varchar palabra
        timestamp creado_en
    }
    lectura_base {
        bigint id PK "[ESTUDIANTE]"
        smallint grado
        varchar tipo_reto "lectura, oralidad"
        smallint orden
        varchar titulo
        text texto
        boolean activo
    }
    lectura_base_ejercicio {
        bigint id PK "[ESTUDIANTE]"
        bigint lectura_base_id FK
        smallint orden
        varchar momento "antes, despues"
        varchar tipo
        varchar enunciado
        varchar opciones
        varchar respuesta
    }
    evidencia_lectura {
        bigint evidencia_id PK "[ESTUDIANTE] logica: evidencia"
        bigint lectura_id "logica: lecturas"
        bigint fragmento_id "logica: fragmento_docente"
        bigint lectura_base_id FK "solo uno de los tres origenes"
        bigint asignacion_id "logica: asignacion"
        text texto_lectura
        int duracion_ms
        int tamano_bytes
        varchar estado_ia "procesando, listo, error"
        text transcripcion
        varchar error_ia
        smallint precision_pct
        smallint correctas
        smallint evaluadas
        smallint cobertura_pct
        smallint umbral_pct
        boolean aprobado
        smallint estrellas
        int puntos
        smallint nivel_desbloqueado
        timestamp procesado_en
        timestamp creado_en
    }
    evidencia_palabra {
        bigint evidencia_id PK "[ESTUDIANTE] logica: evidencia_lectura"
        smallint orden PK
        varchar palabra
        numeric inicio
        numeric fin
        numeric probabilidad
    }
    evidencia_resultado_palabra {
        bigint evidencia_id PK "[ESTUDIANTE] logica: evidencia_lectura"
        smallint orden PK
        varchar esperada
        varchar leida
        varchar tipo "correcta, cambiada, omitida, agregada"
    }
    banco_ejercicio {
        bigint id PK "[ESTUDIANTE]"
        smallint ciclo "3, 4, 5"
        varchar tema
        varchar tipo
        varchar enunciado
        varchar opciones
        varchar respuesta
        boolean activo
    }
    ejercicio_visto {
        bigint estudiante_id PK "[ESTUDIANTE] logica: estudiante"
        varchar clave PK
        timestamp visto_en
    }
    unidad {
        bigint id PK "[ESTUDIANTE]"
        smallint grado
        smallint orden
        varchar titulo
        varchar tema
    }
    leccion {
        bigint id PK "[ESTUDIANTE]"
        bigint unidad_id FK
        smallint orden
        varchar titulo
        varchar tema
        smallint cantidad_ejercicios
    }
    leccion_progreso {
        bigint estudiante_id PK "[ESTUDIANTE] logica: estudiante"
        bigint leccion_id PK,FK
        smallint aciertos
        smallint estrellas
        int intentos
        timestamp completada_en
        timestamp actualizado_en
    }
    premio_estudiante {
        bigint id PK "[ESTUDIANTE]"
        bigint estudiante_id "logica: estudiante"
        varchar tipo "insignia, cofre, protector, protector_usado"
        varchar clave
        int hojas
        timestamp creado_en
    }
    estudiante {
        bigint id PK "[DOCENTE] solo la llave"
    }
    nivel {
        smallint id PK "[DOCENTE] solo la llave"
    }
    evidencia {
        bigint id PK "[DOCENTE] solo la llave"
    }
    asignacion {
        bigint id PK "[DOCENTE] solo la llave"
    }
    fragmento_docente {
        bigint id PK "[DOCENTE] solo la llave"
    }
    lecturas {
        bigint id PK "[ADMIN] solo la llave"
    }

    lectura_base ||--o{ lectura_base_ejercicio : "tiene"
    lectura_base |o--o{ evidencia_lectura : "origen"
    unidad ||--o{ leccion : "contiene"
    leccion ||--o{ leccion_progreso : "registra"
    evidencia ||..o| evidencia_lectura : "detalle de voz"
    evidencia_lectura ||..o{ evidencia_palabra : "palabras de Whisper"
    evidencia_lectura ||..o{ evidencia_resultado_palabra : "comparacion"
    lecturas |o..o{ evidencia_lectura : "origen"
    fragmento_docente |o..o{ evidencia_lectura : "origen"
    asignacion |o..o{ evidencia_lectura : "tarea"
    estudiante ||..o{ sesion_estudiante : "inicia sesion"
    estudiante ||..o| intento_login : "bloqueo por PIN"
    estudiante ||..o{ intento_reto : "intenta"
    nivel ||..o{ intento_reto : "en"
    nivel ||..o| consigna_nivel : "consigna"
    estudiante ||..o{ ejercicio_visto : "ya vio"
    estudiante ||..o{ leccion_progreso : "avanza"
    estudiante ||..o{ premio_estudiante : "gana"
```

## Notas

- `asignacion` apunta a una `lecturas` **o** a un `fragmento_docente`, nunca a los dos (`CHECK num_nonnulls(...) = 1`).
- `evidencia_lectura` amplía una fila de `evidencia` con el resultado de la voz; su origen es una `lecturas`, un `fragmento_docente` o una `lectura_base` (solo uno).
- `respuesta_pregunta` guarda texto **o** la ruta de un audio, nunca los dos. Los audios están en disco, no en la base (ver [DESPLIEGUE.md](../DESPLIEGUE.md#consideraciones)).
- `fragmento_imagen.datos` sí guarda la imagen en la base (`bytea`), hasta 5 por fragmento.
- `reglas_desbloqueo.nivel_id` y `aula.docente_id` no tienen llave foránea a propósito: la tabla referida es de otro módulo y cada uno migra por separado.
