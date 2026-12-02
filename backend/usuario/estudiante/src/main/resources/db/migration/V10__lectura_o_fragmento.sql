-- Fragmentos de libros del Minedu (tabla fragmento_docente del módulo docente, Noemí).
-- Una evidencia de lectura viene de una lectura del catálogo o de un fragmento: siempre uno de los dos.
-- asignacion_id: la tarea del docente que el alumno tenía en pantalla (null si la lectura era del catálogo).
ALTER TABLE evidencia_lectura ALTER COLUMN lectura_id DROP NOT NULL;
ALTER TABLE evidencia_lectura ADD COLUMN fragmento_id  BIGINT;
ALTER TABLE evidencia_lectura ADD COLUMN asignacion_id BIGINT;
ALTER TABLE evidencia_lectura ADD CONSTRAINT ck_evidencia_lectura_origen
    CHECK ((lectura_id IS NULL) <> (fragmento_id IS NULL));

CREATE INDEX idx_evidencia_lectura_fragmento ON evidencia_lectura (fragmento_id);
