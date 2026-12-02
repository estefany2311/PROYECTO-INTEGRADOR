-- Biblioteca: los fragmentos se pueden asignar como tarea. Acordado con el
-- módulo estudiante (Karla), que lee estas tablas directamente.

-- activo: un fragmento que ya se asignó no se borra, se desactiva
ALTER TABLE fragmento_docente
    ADD COLUMN activo BOOLEAN NOT NULL DEFAULT true;

-- los fragmentos asignables son de lectura u oralidad: los de escritura que se
-- guardaron antes quedan desactivados
UPDATE fragmento_docente SET activo = false WHERE tipo_reto = 'escritura';

-- una tarea es de una lectura del catálogo o de un fragmento, nunca de ambos
ALTER TABLE asignacion
    ALTER COLUMN lectura_id DROP NOT NULL,
    ADD COLUMN fragmento_id BIGINT REFERENCES fragmento_docente (id),
    ADD CONSTRAINT chk_asignacion_origen CHECK (num_nonnulls(lectura_id, fragmento_id) = 1);

-- el mismo fragmento no se asigna dos veces al mismo alumno
CREATE UNIQUE INDEX uq_asignacion_fragmento_estudiante
    ON asignacion (fragmento_id, estudiante_id);
