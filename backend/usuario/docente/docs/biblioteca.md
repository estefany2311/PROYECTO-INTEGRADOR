# Biblioteca

El docente lee los libros del Minedu, elige páginas, revisa el texto y lo guarda
en su propio catálogo.

## Rutas (token del docente)

| Método y ruta | Qué hace |
|---|---|
| `GET /api/docente/libros?grado=` | Libros oficiales (filtro opcional) |
| `GET /api/docente/libros/{id}/pdf` | PDF para leerlo en el portal |
| `GET /api/docente/libros/{id}/texto?desde=&hasta=` | Borrador del texto (máximo 10 páginas) |
| `POST /api/docente/fragmentos` | Guarda `{libroId, paginaDesde, paginaHasta, titulo, texto, tipoReto}` |
| `GET /api/docente/fragmentos` | Fragmentos del docente |
| `DELETE /api/docente/fragmentos/{id}` | Elimina uno propio |

## Detalles

- Los libros salen de `recursos_oficiales` (módulo Admin), **solo lectura**.
- El servidor del Minedu obliga a descargar sus PDF y no deja incrustarlos, así
  que este backend los trae una vez y los guarda en
  `~/plataforma-educativa/libros` (`app.biblioteca.directorio`). Solo descarga por
  HTTPS desde `app.biblioteca.servidor`. La primera vez puede tardar.
- Las páginas se cuentan como en el visor de PDF, no como en el libro impreso.
- El texto se saca con Apache PDFBox y es un borrador: en páginas con recuadros
  puede salir mezclado, por eso el docente lo revisa.
- Los fragmentos se guardan en `fragmento_docente` (migración V23). Cada docente
  ve y borra solo los suyos.

## Asignación (acordada con el módulo estudiante)

`POST /api/docente/aulas/{aulaId}/fragmentos/{fragmentoId}/asignaciones` con
**uno** de `estudianteId`, `grupoId` o `gradoId`, y `fechaLimite` opcional.
Responde `{fragmentoId, asignados, yaLoTenian}`. Siempre se crea una fila por
alumno activo.

- Tipos de reto: `lectura`, `escritura` y `oralidad`, para los grados 1 a 6.
- Sin máximo de palabras (solo 5000 caracteres). En `lectura` y `oralidad` el
  portal **recomienda** según el grado del libro, pensando en grabaciones de 5
  minutos: 150, 200, 300, 350, 400 y 450 palabras (1.º a 6.º). La app del alumno
  debe admitir esa duración.
- Eliminar un fragmento ya asignado lo desactiva (`activo = false`).
- El seguimiento (**Tareas**) y la entrega funcionan igual que con las lecturas.

## Tablas que lee el módulo estudiante

`fragmento_docente`

| Columna | Detalle |
|---|---|
| `id` | BIGINT |
| `docente_id` | id de la cuenta del docente |
| `libro_id`, `libro_titulo` | libro de origen |
| `pagina_desde`, `pagina_hasta` | páginas del visor |
| `titulo`, `texto` | texto plano revisado por el docente |
| `tipo_reto` | `lectura`, `escritura` u `oralidad` |
| `grado` | 1 a 6, el mismo id de `estudiante.grado_id` (el grado del libro) |
| `activo` | `true` por defecto |
| `creado_en` | fecha de creación |

`asignacion` (V24): `lectura_id` ahora puede ser nulo y se agrega `fragmento_id`.
La regla `chk_asignacion_origen` exige exactamente uno de los dos.
`fecha_asignacion` se llena siempre: con ella se decide cuál es la más reciente.

Mostrar solo fragmentos con `activo = true`. Un fragmento puede asignarse a un
alumno de otro grado: el grado del fragmento es el del libro.

## Preguntas de un fragmento

El docente separa las preguntas del texto (botón **Convertir en pregunta** o
**Agregar pregunta**), hasta 10. Cada una se responde escribiendo (`texto`) o con
audio (`audio`). El texto del fragmento ya no las incluye, así que la lectura se
compara solo con él.

### Lo que usa la app del alumno (este backend, puerto 8081)

Con `Authorization: Bearer <token del alumno>`. `asignacionId` es la fila de
`asignacion` del fragmento.

| Método y ruta (`/api/estudiante/asignaciones/{asignacionId}/preguntas`) | Qué hace |
|---|---|
| `GET` | `{asignacionId, titulo, alumno, fechaLimite, abierta, motivoCierre, preguntas: [{preguntaId, orden, enunciado, tipoRespuesta, respuestaTexto, tieneAudio, enviadaEn}], nota, comentario}`. Lista vacía si no hay preguntas |
| `PUT /{preguntaId}/texto` con `{"texto"}` | Responde o corrige (hasta 2000 caracteres) |
| `POST /{preguntaId}/audio` (multipart, campo `audio`) | Responde o corrige con un **WAV** de hasta 5 MB |
| `GET /{preguntaId}/audio` | El audio que envió |

- `409` cuando está cerrada: pasó la fecha límite (se admite hasta el final de
  ese día, hora de Perú) o el docente ya calificó. Sin fecha límite, solo la
  cierra la calificación.
- Responder las preguntas **no** marca la tarea como entregada: eso sigue siendo
  `POST /api/estudiante/asignaciones/{asignacionId}/entregar`.
- Cuenta la hora en que la respuesta llega al servidor (importa en el envío sin
  conexión).

### Docente

En **Tareas**, **Ver respuestas** muestra lo respondido y permite poner **una
nota de 0 a 20** con comentario para todas las preguntas. No usa IA ni da puntos o
estrellas, y no se puede calificar si el alumno no respondió y todavía tiene plazo.
Rutas: `GET .../asignaciones/{id}/preguntas`, `GET .../preguntas/{preguntaId}/audio`
y `PUT .../calificacion-preguntas`.

Tablas (V25): `fragmento_pregunta`, `respuesta_pregunta`, `calificacion_preguntas`.
Los audios se guardan en `~/plataforma-educativa/respuestas`
(`app.respuestas.directorio`) del equipo que ejecuta este backend.

Todavía no hay opción para ampliar la fecha límite de una tarea ya asignada.

## Imágenes de un fragmento

En **Recortar imagen** el docente ve una hoja del libro y encierra un dibujo con
el mouse. Puede poner hasta 5, cada una `pequena`, `mediana` o `grande`. Van
**junto con el texto, arriba de él**, no unidas a una pregunta. El texto sigue
siendo obligatorio y es lo único que se compara con la lectura.

- El recorte lo hace este backend a partir del PDF: no se pueden subir fotos.
  Sale en JPEG de hasta 1000 px de ancho.
- Algunas hojas traen dibujos en JPEG2000; se leen con `jai-imageio-jpeg2000`
  (licencia JJ2000, distinta de la de Apache).
- Se guardan en la base (`fragmento_imagen`, V26), así que se ven aunque cada
  backend corra en una computadora distinta.

Docente: `GET /api/docente/libros/{id}/paginas/{n}/imagen` (la hoja),
`GET .../paginas/{n}/recorte?x=&y=&ancho=&alto=` (vista previa),
`GET /api/docente/fragmentos/{id}/imagenes/{imagenId}`. Al guardar un fragmento
se envía `imagenes: [{pagina, x, y, ancho, alto, tamano}]`; las medidas son
fracciones de la hoja (0 a 1).

### Lo que usa la app del alumno (puerto 8081)

Con `Authorization: Bearer <token del alumno>`.

| Método y ruta | Qué hace |
|---|---|
| `GET /api/estudiante/asignaciones/{asignacionId}/imagenes` | `[{id, orden, pagina, tamano, ancho, alto}]`, ordenadas. Lista vacía si no hay |
| `GET /api/estudiante/asignaciones/{asignacionId}/imagenes/{id}` | La imagen (JPEG) |

La app las muestra arriba del texto, en el orden de `orden`. Como referencia del
tamaño, el portal usa 40 %, 70 % y 100 % del ancho. `ancho` y `alto` (en píxeles)
sirven para reservar el espacio. Ampliar la imagen al tocarla le toca a la app.
