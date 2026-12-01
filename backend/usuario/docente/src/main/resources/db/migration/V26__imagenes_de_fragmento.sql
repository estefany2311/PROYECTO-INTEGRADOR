-- Biblioteca: imágenes que el docente recorta del libro y que salen junto con el
-- texto del fragmento. Se guardan en la base para que el backend del alumno, que
-- puede estar en otra computadora, también las tenga.
CREATE TABLE fragmento_imagen (
    id           BIGSERIAL   PRIMARY KEY,
    fragmento_id BIGINT      NOT NULL REFERENCES fragmento_docente (id) ON DELETE CASCADE,
    orden        SMALLINT    NOT NULL CHECK (orden BETWEEN 1 AND 5),
    pagina       INT         NOT NULL CHECK (pagina >= 1),
    tamano       VARCHAR(10) NOT NULL CHECK (tamano IN ('pequena', 'mediana', 'grande')),
    ancho        INT         NOT NULL CHECK (ancho > 0),
    alto         INT         NOT NULL CHECK (alto > 0),
    datos        BYTEA       NOT NULL,
    CONSTRAINT uq_fragmento_imagen_orden UNIQUE (fragmento_id, orden)
);
