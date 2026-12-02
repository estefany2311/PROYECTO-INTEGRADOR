-- Fase 3: unidades de práctica del módulo estudiante, como las secciones de un camino de aventura.
-- La Unidad 1 ("Leo y comprendo") son los 6 niveles de la tabla nivel del módulo docente, que no se tocan;
-- aquí empiezan desde la sección 2. Cada grado tiene 5 unidades por tema de Comunicación con 4 lecciones.
CREATE TABLE unidad (
    id     BIGSERIAL   PRIMARY KEY,
    grado  SMALLINT    NOT NULL CHECK (grado BETWEEN 1 AND 6),
    orden  SMALLINT    NOT NULL CHECK (orden >= 2),
    titulo VARCHAR(80) NOT NULL,
    tema   VARCHAR(40) NOT NULL,
    UNIQUE (grado, orden)
);

CREATE TABLE leccion (
    id                  BIGSERIAL   PRIMARY KEY,
    unidad_id           BIGINT      NOT NULL REFERENCES unidad (id) ON DELETE CASCADE,
    orden               SMALLINT    NOT NULL CHECK (orden > 0),
    titulo              VARCHAR(80) NOT NULL,
    tema                VARCHAR(40) NOT NULL,
    cantidad_ejercicios SMALLINT    NOT NULL DEFAULT 5 CHECK (cantidad_ejercicios BETWEEN 3 AND 10),
    UNIQUE (unidad_id, orden)
);

-- El mejor resultado de cada alumno en cada lección. intentos cambia la semilla de los ejercicios.
-- completada_en: la primera vez que sacó al menos 1 estrella (abre la lección siguiente)
CREATE TABLE leccion_progreso (
    estudiante_id  BIGINT    NOT NULL,
    leccion_id     BIGINT    NOT NULL REFERENCES leccion (id) ON DELETE CASCADE,
    aciertos       SMALLINT  NOT NULL DEFAULT 0 CHECK (aciertos >= 0),
    estrellas      SMALLINT  NOT NULL DEFAULT 0 CHECK (estrellas BETWEEN 0 AND 3),
    intentos       INT       NOT NULL DEFAULT 0,
    completada_en  TIMESTAMP,
    actualizado_en TIMESTAMP NOT NULL DEFAULT now(),
    PRIMARY KEY (estudiante_id, leccion_id)
);

-- Temas por ciclo del Minedu (III: 1.º y 2.º, IV: 3.º y 4.º, V: 5.º y 6.º)
INSERT INTO unidad (grado, orden, titulo, tema)
SELECT g.grado, u.orden, u.titulo, u.tema
FROM generate_series(1, 6) AS g (grado)
JOIN (VALUES
    (3, 2, 'Sílabas', 'silabas'),
    (3, 3, 'Escucho y escribo', 'escucha'),
    (3, 4, 'Mayúscula y punto', 'mayuscula_punto'),
    (3, 5, 'Rimas', 'rima'),
    (3, 6, 'Comprendo lo que leo', 'comprension'),
    (4, 2, 'Plural y género', 'plural_genero'),
    (4, 3, 'Sinónimos y antónimos', 'sinonimos'),
    (4, 4, 'Signos de pregunta y emoción', 'signos'),
    (4, 5, 'Conectores', 'conectores'),
    (4, 6, 'Causa y efecto', 'comprension'),
    (5, 2, 'Verbos', 'verbos'),
    (5, 3, 'Tildes', 'tildes'),
    (5, 4, 'Palabras', 'palabras'),
    (5, 5, 'Conectores', 'conectores'),
    (5, 6, 'Comprensión', 'comprension')
) AS u (ciclo, orden, titulo, tema)
  ON u.ciclo = CASE WHEN g.grado <= 2 THEN 3 WHEN g.grado <= 4 THEN 4 ELSE 5 END;

INSERT INTO leccion (unidad_id, orden, titulo, tema, cantidad_ejercicios)
SELECT un.id, l.orden, l.titulo, un.tema, 5
FROM unidad un
CROSS JOIN (VALUES (1, 'Práctica 1'), (2, 'Práctica 2'), (3, 'Práctica 3'), (4, 'Repaso')) AS l (orden, titulo);
