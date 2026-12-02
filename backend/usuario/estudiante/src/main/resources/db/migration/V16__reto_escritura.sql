-- Retos de escritura según el ciclo del Minedu (III: 1.º y 2.º, IV: 3.º y 4.º, V: 5.º y 6.º).
-- Contenido original. En cada intento sale otro reto del ciclo del alumno.
-- consigna_nivel (V4) no se toca: queda como respaldo si el alumno no tiene grado o esta tabla falla,
-- y el backend docente sigue leyendo de ahí sus palabras mínimas.
-- ilustracion: animal, libro o lapiz (los dibujos que tiene la app).
CREATE TABLE reto_escritura (
    id               BIGSERIAL    PRIMARY KEY,
    ciclo            SMALLINT     NOT NULL CHECK (ciclo IN (3, 4, 5)),
    tipo             VARCHAR(20)  NOT NULL
                     CHECK (tipo IN ('oraciones', 'descripcion', 'experiencia', 'carta', 'opinion', 'noticia',
                                     'carta_formal', 'cuento')),
    consigna         VARCHAR(300) NOT NULL,
    pista            VARCHAR(300),
    ilustracion      VARCHAR(30)  NOT NULL DEFAULT 'lapiz',
    palabras_minimas SMALLINT     NOT NULL CHECK (palabras_minimas BETWEEN 1 AND 300),
    activo           BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE INDEX idx_reto_escritura_ciclo ON reto_escritura (ciclo);

INSERT INTO reto_escritura (ciclo, tipo, consigna, pista, ilustracion, palabras_minimas) VALUES
-- =============================== CICLO III (1.º y 2.º): oraciones, mínimo 15 ===============================
(3, 'oraciones', 'Escribe tres oraciones sobre tu animal favorito.', 'Cuenta cómo es, qué come y dónde vive.', 'animal', 15),
(3, 'oraciones', 'Escribe tres oraciones sobre tu juguete preferido.', 'Di cómo es, de qué color es y a qué juegas con él.', 'lapiz', 15),
(3, 'oraciones', 'Escribe tres oraciones sobre tu familia.', 'Cuenta quiénes son y qué les gusta hacer juntos.', 'lapiz', 15),
(3, 'oraciones', 'Escribe tres oraciones sobre tu comida favorita.', 'Di qué es, quién la prepara y por qué te gusta.', 'lapiz', 15),
(3, 'oraciones', 'Escribe tres oraciones sobre tu escuela.', 'Cuenta cómo es tu salón y qué haces en el recreo.', 'libro', 15),
(3, 'oraciones', 'Escribe tres oraciones sobre lo que ves desde tu ventana.', 'Mira bien: ¿hay árboles, casas, personas o animales?', 'lapiz', 15),
-- =============================== CICLO IV (3.º y 4.º): mínimo 40, con conectores ===============================
(4, 'descripcion', 'Describe un lugar de tu barrio que te guste mucho.', 'Cuenta cómo es, qué se escucha y qué hace la gente allí. Usa conectores como y, además, también, pero.', 'lapiz', 40),
(4, 'descripcion', 'Describe a una persona a quien admiras.', 'Cuenta cómo es por fuera y cómo es su forma de ser. Usa conectores como además, también, porque.', 'lapiz', 40),
(4, 'experiencia', 'Cuenta un paseo o una visita que hiciste con tu familia.', 'Ordena lo que pasó con primero, luego, después y al final.', 'libro', 40),
(4, 'experiencia', 'Cuenta un día en que aprendiste algo nuevo.', 'Di qué aprendiste, quién te ayudó y cómo te sentiste. Usa primero, luego, entonces, por eso.', 'libro', 40),
(4, 'carta', 'Escribe una carta corta a un amigo para invitarlo a jugar.', 'Empieza con un saludo, di cuándo y dónde se verán y despídete. Usa conectores como y, porque, entonces.', 'lapiz', 40),
(4, 'carta', 'Escribe una carta corta a tu abuela o abuelo para contarle cómo te va.', 'Saluda, cuenta dos cosas que hiciste esta semana y despídete con cariño. Usa además, también, pero.', 'lapiz', 40),
-- =============================== CICLO V (5.º y 6.º): mínimo 80, con conectores y tildes ===============================
(5, 'opinion', '¿Los niños deberían tener tareas los fines de semana? Da tu opinión con dos razones.', 'Di qué piensas, explica tu primera razón y luego la segunda. Termina con una conclusión. Usa en primer lugar, además, por lo tanto. Revisa las tildes.', 'lapiz', 80),
(5, 'opinion', '¿Es mejor leer libros impresos o en pantalla? Escribe tu opinión con dos razones.', 'Empieza con tu opinión, da dos razones con ejemplos y cierra con una conclusión. Usa porque, sin embargo, en conclusión. Revisa las tildes.', 'lapiz', 80),
(5, 'noticia', 'Escribe una noticia breve sobre algo que pasó en tu escuela.', 'Responde qué pasó, quiénes participaron, cuándo, dónde y por qué. Ponle un título. Usa conectores y revisa las tildes.', 'libro', 80),
(5, 'noticia', 'Escribe una noticia breve sobre una campaña para cuidar el agua en tu comunidad.', 'Ponle un título y responde qué, quién, cuándo, dónde y por qué. Usa además, por eso, finalmente. Revisa las tildes.', 'libro', 80),
(5, 'carta_formal', 'Escribe una carta formal al alcalde de tu distrito para pedir más áreas verdes.', 'Usa un saludo formal (Señor alcalde:), explica el problema, da dos razones y despídete con respeto (Atentamente). Revisa las tildes.', 'lapiz', 80),
(5, 'carta_formal', 'Escribe una carta formal a la directora de tu escuela para proponer una feria de lectura.', 'Saluda con respeto, explica tu propuesta y por qué sería útil, y despídete (Atentamente). Usa además, por lo tanto. Revisa las tildes.', 'lapiz', 80),
(5, 'cuento', 'Escribe un cuento sobre un objeto que un día empieza a hablar.', 'Organízalo en inicio (quién y dónde), nudo (el problema) y desenlace (cómo termina). Usa de pronto, entonces, finalmente. Revisa las tildes.', 'libro', 80),
(5, 'cuento', 'Escribe un cuento sobre un viaje por los Andes que no salió como esperabas.', 'Ten un inicio, un nudo con un problema y un desenlace. Usa conectores como al principio, sin embargo, al final. Revisa las tildes.', 'libro', 80);
