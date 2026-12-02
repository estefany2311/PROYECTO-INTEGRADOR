-- Fase 4: hojitas de eucalipto, insignias de racha, cofre de los desafíos del día y protector de racha.
-- Cada premio, compra o uso es una fila; las hojitas del alumno son la suma de "hojas" (las compras restan).
-- La clave es única por alumno: pedir dos veces el mismo premio no lo entrega de nuevo.
--   racha:3, racha:7, racha:15, racha:30   insignias de racha
--   cofre:AAAA-MM-DD                       cofre de los 3 desafíos de ese día
--   protector:AAAA-MM-DD                   compra de un protector (hojas negativas)
--   protector_usado:AAAA-MM-DD             el día sin práctica que cubrió un protector
CREATE TABLE premio_estudiante (
    id            BIGSERIAL   PRIMARY KEY,
    estudiante_id BIGINT      NOT NULL,
    tipo          VARCHAR(20) NOT NULL CHECK (tipo IN ('insignia', 'cofre', 'protector', 'protector_usado')),
    clave         VARCHAR(60) NOT NULL,
    hojas         INT         NOT NULL DEFAULT 0,
    creado_en     TIMESTAMP   NOT NULL DEFAULT now(),
    CONSTRAINT uq_premio_estudiante_clave UNIQUE (estudiante_id, clave)
);

CREATE INDEX idx_premio_estudiante ON premio_estudiante (estudiante_id, tipo);
