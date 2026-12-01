-- Biblioteca: preguntas de un fragmento, las respuestas de cada alumno y la nota
-- del docente. Las preguntas van separadas del texto para que la IA compare la
-- lectura solo con el texto.
CREATE TABLE fragmento_pregunta (
    id             BIGSERIAL    PRIMARY KEY,
    fragmento_id   BIGINT       NOT NULL REFERENCES fragmento_docente (id) ON DELETE CASCADE,
    orden          SMALLINT     NOT NULL CHECK (orden BETWEEN 1 AND 10),
    enunciado      VARCHAR(500) NOT NULL,
    tipo_respuesta VARCHAR(10)  NOT NULL CHECK (tipo_respuesta IN ('texto', 'audio')),
    CONSTRAINT uq_fragmento_pregunta_orden UNIQUE (fragmento_id, orden)
);

-- una respuesta por tarea y pregunta: escrita o en audio
CREATE TABLE respuesta_pregunta (
    id            BIGSERIAL     PRIMARY KEY,
    asignacion_id BIGINT        NOT NULL REFERENCES asignacion (id) ON DELETE CASCADE,
    pregunta_id   BIGINT        NOT NULL REFERENCES fragmento_pregunta (id) ON DELETE CASCADE,
    texto         VARCHAR(2000),
    audio_ruta    VARCHAR(200),
    enviada_en    TIMESTAMP     NOT NULL DEFAULT now(),
    CONSTRAINT uq_respuesta_tarea_pregunta UNIQUE (asignacion_id, pregunta_id),
    CONSTRAINT chk_respuesta_contenido CHECK (num_nonnulls(texto, audio_ruta) = 1)
);

-- una sola nota de 0 a 20 para todas las preguntas de la tarea
CREATE TABLE calificacion_preguntas (
    id            BIGSERIAL   PRIMARY KEY,
    asignacion_id BIGINT      NOT NULL UNIQUE REFERENCES asignacion (id) ON DELETE CASCADE,
    nota          SMALLINT    NOT NULL CHECK (nota BETWEEN 0 AND 20),
    comentario    VARCHAR(500),
    calificada_en TIMESTAMP   NOT NULL DEFAULT now()
);
