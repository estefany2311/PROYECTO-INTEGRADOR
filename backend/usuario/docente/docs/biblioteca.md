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
- Máximo **100 palabras** solo en `lectura` y `oralidad` (la app graba hasta 2
  minutos). `escritura` no tiene ese tope (hasta 5000 caracteres).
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
