-- Biblioteca: fragmentos de los libros del Minedu que cada docente guarda en su
-- catálogo. El texto es el que el docente revisó, no se vuelve a sacar del PDF.
--
-- libro_id apunta a recursos_oficiales, del módulo Admin. No lleva llave
-- foránea porque esa tabla no es de este módulo (y el CI corre sin ella); por
-- eso también se copia el título del libro.
CREATE TABLE fragmento_docente (
    id            BIGSERIAL    PRIMARY KEY,
    docente_id    BIGINT       NOT NULL,
    libro_id      BIGINT       NOT NULL,
    libro_titulo  VARCHAR(300) NOT NULL,
    pagina_desde  INT          NOT NULL CHECK (pagina_desde >= 1),
    pagina_hasta  INT          NOT NULL,
    titulo        VARCHAR(150) NOT NULL,
    texto         TEXT         NOT NULL,
    tipo_reto     VARCHAR(20)  NOT NULL CHECK (tipo_reto IN ('lectura', 'escritura', 'oralidad')),
    grado         SMALLINT     CHECK (grado BETWEEN 1 AND 6),
    creado_en     TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT chk_fragmento_paginas CHECK (pagina_hasta >= pagina_desde)
);

CREATE INDEX idx_fragmento_docente ON fragmento_docente (docente_id, creado_en DESC);
