-- Lección interactiva de las lecturas base (Parte 3, pasos A y B).
-- Las adivinanzas no dicen la respuesta en el texto: la respuesta va en un ejercicio de comprensión.
-- Se busca la fila por grado, tipo y orden (el id puede cambiar entre bases).
UPDATE lectura_base
SET texto = 'Tengo cuatro patas, un cuello largo y orejas puntiagudas. Vivo en los Andes y mi lana es muy suave. Cargo bultos en mi espalda y camino por los cerros sin cansarme. Si me molestan mucho, a veces escupo. ¿Quién soy? Ahora escucha otra adivinanza: salgo en el día y me escondo en la noche, doy luz y calor a las plantas y a los animales. ¿Quién soy?'
WHERE grado = 2 AND tipo_reto = 'lectura' AND orden = 1;

-- Ejercicios de cada lectura base. momento: 'antes' de leer o 'despues' (comprensión).
-- opciones van separadas por | y respuesta es una de ellas, escrita igual
CREATE TABLE lectura_base_ejercicio (
    id              BIGSERIAL    PRIMARY KEY,
    lectura_base_id BIGINT       NOT NULL REFERENCES lectura_base (id) ON DELETE CASCADE,
    orden           SMALLINT     NOT NULL CHECK (orden > 0),
    momento         VARCHAR(10)  NOT NULL CHECK (momento IN ('antes', 'despues')),
    tipo            VARCHAR(20)  NOT NULL CHECK (tipo IN ('opcion_multiple')),
    enunciado       VARCHAR(300) NOT NULL,
    opciones        VARCHAR(600) NOT NULL,
    respuesta       VARCHAR(200) NOT NULL,
    UNIQUE (lectura_base_id, momento, orden)
);

-- Comprensión según el grado: 1.º y 2.º datos del texto y adivinanzas; 3.º y 4.º causa y efecto;
-- 5.º y 6.º inferencias y propósito del texto
INSERT INTO lectura_base_ejercicio (lectura_base_id, orden, momento, tipo, enunciado, opciones, respuesta)
SELECT b.id, v.orden, 'despues', 'opcion_multiple', v.enunciado, v.opciones, v.respuesta
FROM (VALUES
-- 1.º grado
(1, 'lectura', 1, 1, '¿De qué color es Lucho?', 'negro|gris|blanco', 'gris'),
(1, 'lectura', 1, 2, '¿Qué toma Lucho en la mañana?', 'leche|agua|jugo', 'leche'),
(1, 'lectura', 1, 3, '¿Dónde duerme Lucho en la noche?', 'en el techo|en el jardín|a los pies de mi cama', 'a los pies de mi cama'),
(1, 'lectura', 2, 1, '¿A dónde va Rosa con su mamá?', 'al parque|al mercado|a la escuela', 'al mercado'),
(1, 'lectura', 2, 2, '¿Qué olvidaron comprar?', 'el queso|las papas|el pan', 'el pan'),
(1, 'lectura', 2, 3, '¿Dónde está la panadería?', 'en la esquina|en el mercado|muy lejos', 'en la esquina'),
(1, 'oralidad', 1, 1, '¿Cómo se llama la niña?', 'Rosa|Ana|Sofía', 'Ana'),
(1, 'oralidad', 1, 2, '¿Cuál es su color favorito?', 'el rojo|el verde|el azul', 'el azul'),
(1, 'oralidad', 1, 3, '¿Qué quiere ser cuando sea grande?', 'doctora|profesora|bombera', 'doctora'),
(1, 'oralidad', 2, 1, '¿Con quién fue al parque?', 'con su mamá|con su abuelo|con su hermano', 'con su abuelo'),
(1, 'oralidad', 2, 2, '¿Qué pasó de pronto?', 'se perdió|llegó la noche|empezó a llover', 'empezó a llover'),
(1, 'oralidad', 2, 3, '¿Qué tomaron al volver a casa?', 'un chocolate caliente|una limonada|un jugo', 'un chocolate caliente'),
-- 2.º grado
(2, 'lectura', 1, 1, 'Primera adivinanza: tengo lana suave, vivo en los Andes y cargo bultos. ¿Quién soy?', 'el cóndor|la llama|el gato', 'la llama'),
(2, 'lectura', 1, 2, 'Segunda adivinanza: salgo en el día y doy luz y calor. ¿Quién soy?', 'el sol|la luna|la nube', 'el sol'),
(2, 'lectura', 1, 3, '¿Qué hace el animal de la primera adivinanza si lo molestan mucho?', 'canta|vuela|escupe', 'escupe'),
(2, 'lectura', 2, 1, '¿Cuántos limones necesitas?', 'dos|cuatro|seis', 'cuatro'),
(2, 'lectura', 2, 2, '¿Qué debes hacer primero?', 'probar la limonada|agregar el azúcar|pedir ayuda a un adulto para cortar los limones', 'pedir ayuda a un adulto para cortar los limones'),
(2, 'lectura', 2, 3, 'Si la limonada está muy ácida, ¿qué agregas?', 'más azúcar|más limón|más hielo', 'más azúcar'),
(2, 'oralidad', 1, 1, '¿Cuántos años cumplió Sofía?', 'seis|ocho|diez', 'ocho'),
(2, 'oralidad', 1, 2, '¿Qué preparó la mamá?', 'galletas|una gelatina|una torta de chocolate', 'una torta de chocolate'),
(2, 'oralidad', 1, 3, '¿A qué jugaron en la fiesta?', 'a las sillas musicales|a las escondidas|a la pelota', 'a las sillas musicales'),
(2, 'oralidad', 2, 1, '¿Con quién camina a la escuela?', 'con su papá|con su vecino Mateo|con su abuela', 'con su vecino Mateo'),
(2, 'oralidad', 2, 2, '¿Qué hacen en el recreo?', 'duermen un rato|leen cuentos|comen su lonchera y juegan a la pelota', 'comen su lonchera y juegan a la pelota'),
(2, 'oralidad', 2, 3, '¿Quién lo espera a la salida?', 'su mamá|su profesora|su hermano', 'su mamá'),
-- 3.º grado
(3, 'lectura', 1, 1, '¿Por qué Tula sospechó del zorro?', 'porque el zorro era muy pequeño|porque nunca había visto a un zorro comer hierbas|porque llovía mucho', 'porque nunca había visto a un zorro comer hierbas'),
(3, 'lectura', 1, 2, '¿Por qué el zorro se marchó corriendo?', 'porque se asustó de las hermanas de Tula|porque tenía sueño|porque encontró comida', 'porque se asustó de las hermanas de Tula'),
(3, 'lectura', 1, 3, '¿Qué enseña Tula a las vizcachas pequeñas?', 'a correr rápido|a tomar sol|a pensar antes de confiar en las palabras bonitas', 'a pensar antes de confiar en las palabras bonitas'),
(3, 'lectura', 2, 1, '¿Por qué se hacen agujeros en la base de la maceta?', 'para que entre el sol|para que salga el agua|para que pese menos', 'para que salga el agua'),
(3, 'lectura', 2, 2, '¿Cada cuánto tiempo debes regar la planta?', 'cada dos días|cada hora|una vez al mes', 'cada dos días'),
(3, 'lectura', 2, 3, '¿Qué verás aparecer en una semana, más o menos?', 'una flor roja|un fruto|un tallo verde', 'un tallo verde'),
(3, 'oralidad', 1, 1, '¿Por qué las alas del colibrí producen un zumbido?', 'porque son muy grandes|porque se mueven muy rápido|porque el colibrí canta', 'porque se mueven muy rápido'),
(3, 'oralidad', 1, 2, '¿Cómo ayuda el colibrí a que nazcan nuevas plantas?', 'lleva el polen de una flor a otra|come las semillas|riega las flores', 'lleva el polen de una flor a otra'),
(3, 'oralidad', 1, 3, '¿Por qué hay que observarlo en silencio?', 'para escuchar su canto|para que se duerma|para no asustarlo', 'para no asustarlo'),
(3, 'oralidad', 2, 1, '¿Por qué Diego le escribe a su abuela?', 'para pedirle un regalo|para contarle cómo está|para invitarla a la escuela', 'para contarle cómo está'),
(3, 'oralidad', 2, 2, '¿Por qué Diego volvió a intentar montar bicicleta?', 'porque su papá lo animó|porque su abuela se lo pidió|porque nunca se cayó', 'porque su papá lo animó'),
(3, 'oralidad', 2, 3, '¿Qué hizo Diego en la escuela?', 'un dibujo de la chacra|una canción|una maqueta de un río con delfines rosados', 'una maqueta de un río con delfines rosados'),
-- 4.º grado
(4, 'lectura', 1, 1, '¿Por qué los estudiantes crearon la biblioteca?', 'porque muchos compañeros no tenían libros en casa|porque la escuela no tenía patio|porque querían vender libros', 'porque muchos compañeros no tenían libros en casa'),
(4, 'lectura', 1, 2, '¿Por qué el estante tiene techo?', 'para que se vea bonito|para protegerlo de la lluvia|para guardar pelotas', 'para protegerlo de la lluvia'),
(4, 'lectura', 1, 3, 'Según la directora, ¿por qué leer en el recreo es una forma de jugar?', 'porque se lee corriendo|porque hay premios|porque cada historia es una aventura nueva', 'porque cada historia es una aventura nueva'),
(4, 'lectura', 2, 1, '¿Por qué el vapor forma gotas en el cielo?', 'porque el viento lo empuja|porque allá arriba hace más frío|porque hay mucho sol', 'porque allá arriba hace más frío'),
(4, 'lectura', 2, 2, '¿Por qué la basura de un río puede llegar muy lejos?', 'porque viaja con el agua|porque los peces la llevan|porque se evapora', 'porque viaja con el agua'),
(4, 'lectura', 2, 3, '¿Qué hace que las gotas caigan como lluvia?', 'que salga el sol|que el río se seque|que se vuelvan demasiado pesadas', 'que se vuelvan demasiado pesadas'),
(4, 'oralidad', 1, 1, '¿Por qué el cóndor ayuda a mantener limpio el ambiente?', 'porque recoge basura|porque se alimenta de animales muertos|porque come insectos', 'porque se alimenta de animales muertos'),
(4, 'oralidad', 1, 2, '¿Por qué el cóndor casi no mueve las alas al volar?', 'porque aprovecha las corrientes de aire caliente|porque está cansado|porque sus alas son pequeñas', 'porque aprovecha las corrientes de aire caliente'),
(4, 'oralidad', 1, 3, '¿Por qué es importante protegerlo?', 'porque es muy rápido|porque vive en la ciudad|porque quedan pocos cóndores', 'porque quedan pocos cóndores'),
(4, 'oralidad', 2, 1, '¿Por qué debemos cerrar el caño mientras usamos el jabón?', 'porque el agua está fría|porque cada gota que se pierde le hace falta a otra persona|porque el jabón se moja', 'porque cada gota que se pierde le hace falta a otra persona'),
(4, 'oralidad', 2, 2, '¿Qué pasa si cada uno guarda sus papeles al salir?', 'el aula estará lista para la clase siguiente|el recreo será más largo|no habrá tareas', 'el aula estará lista para la clase siguiente'),
(4, 'oralidad', 2, 3, '¿Por qué es bueno cuidar las plantas del jardín?', 'porque se pueden vender|porque así no hay que regarlas|porque dan sombra, limpian el aire y alegran el patio', 'porque dan sombra, limpian el aire y alegran el patio'),
-- 5.º grado
(5, 'lectura', 1, 1, '¿Cuál es el propósito principal del texto?', 'contar un cuento sobre un zorro|explicar qué son las lomas y por qué hay que cuidarlas|vender casas en los cerros', 'explicar qué son las lomas y por qué hay que cuidarlas'),
(5, 'lectura', 1, 2, '¿Qué pasaría con las lomas si no llegara la neblina en invierno?', 'no se cubrirían de plantas|crecerían más flores|se llenarían de agua', 'no se cubrirían de plantas'),
(5, 'lectura', 1, 3, '¿Qué quiere decir el texto con que el desierto respira?', 'que el viento sopla fuerte|que los animales hacen ruido|que cambia y revive con las estaciones', 'que cambia y revive con las estaciones'),
(5, 'lectura', 2, 1, '¿Qué busca el autor con este texto?', 'convencer de que el recreo sea sin pantallas|explicar cómo funciona un celular|contar la historia de una escuela', 'convencer de que el recreo sea sin pantallas'),
(5, 'lectura', 2, 2, 'Cuando dice que el patio se convierte en un salón lleno de islas, ¿qué quiere decir?', 'que el patio se inunda|que cada niño queda aislado con su aparato|que hay muchos juegos nuevos', 'que cada niño queda aislado con su aparato'),
(5, 'lectura', 2, 3, '¿Qué opina el autor sobre la tecnología?', 'que es peligrosa siempre|que debe usarse todo el día|que es útil, pero tiene su momento', 'que es útil, pero tiene su momento'),
(5, 'oralidad', 1, 1, '¿Qué se puede deducir de las plantas que crecieron sin luz?', 'que la luz es necesaria para que crezcan sanas|que no necesitan agua|que crecen mejor en la oscuridad', 'que la luz es necesaria para que crezcan sanas'),
(5, 'oralidad', 1, 2, '¿Por qué el equipo recibió una mención?', 'por construir un volcán|por el orden de sus observaciones|por llegar temprano', 'por el orden de sus observaciones'),
(5, 'oralidad', 1, 3, '¿Qué aprendió quien narra la crónica?', 'que ganar es lo único importante|que los experimentos son aburridos|que la ciencia necesita paciencia y explicar bien', 'que la ciencia necesita paciencia y explicar bien'),
(5, 'oralidad', 2, 1, '¿Cuál es el propósito de este discurso?', 'explicar cómo se fabrica el plástico|convencer de separar la basura|contar un paseo por la ciudad', 'convencer de separar la basura'),
(5, 'oralidad', 2, 2, '¿Cómo responde quien habla a los que dicen que separar quita tiempo?', 'que solo se necesitan unos tachos y costumbre|que tienen razón|que es mejor no reciclar', 'que solo se necesitan unos tachos y costumbre'),
(5, 'oralidad', 2, 3, '¿Qué se puede deducir sobre los recicladores?', 'que no les gusta su trabajo|que fabrican cuadernos|que trabajan más seguros si la basura está separada', 'que trabajan más seguros si la basura está separada'),
-- 6.º grado
(6, 'lectura', 1, 1, '¿Cuál es la intención principal del texto?', 'informar sobre la quinua y su valor|convencer de no comer quinua|narrar una aventura en los Andes', 'informar sobre la quinua y su valor'),
(6, 'lectura', 1, 2, '¿Por qué la quinua fue importante para las comunidades de las montañas?', 'porque se vende muy cara|porque resiste heladas, suelos pobres y poca agua|porque no hay que lavarla', 'porque resiste heladas, suelos pobres y poca agua'),
(6, 'lectura', 1, 3, '¿Qué se puede inferir sobre la saponina?', 'que hace la quinua más dulce|que es un tipo de grano|que protege a la planta, pero hay que quitarla antes de comer', 'que protege a la planta, pero hay que quitarla antes de comer'),
(6, 'lectura', 2, 1, '¿Qué quiere decir el autor al llamar al mar una despensa gigante?', 'que guarda objetos viejos|que nos da mucho alimento|que es un lugar cerrado', 'que nos da mucho alimento'),
(6, 'lectura', 2, 2, '¿Cuál es la postura del autor?', 'que debemos cuidar el mar con acciones diarias|que un niño no puede hacer nada|que el mar es infinito', 'que debemos cuidar el mar con acciones diarias'),
(6, 'lectura', 2, 3, '¿Por qué el plástico puede llegar a nuestros platos?', 'porque se usa para cocinar|porque flota en las ollas|porque los peces confunden sus pedazos con comida', 'porque los peces confunden sus pedazos con comida'),
(6, 'oralidad', 1, 1, '¿Cuál es la postura de quien habla?', 'que se prohíba el celular por completo|que el celular se use solo en momentos planificados|que se use libremente', 'que el celular se use solo en momentos planificados'),
(6, 'oralidad', 1, 2, '¿En qué le da la razón al equipo contrario?', 'en que el celular puede ser una herramienta poderosa|en que distrae poco|en que todos tienen uno', 'en que el celular puede ser una herramienta poderosa'),
(6, 'oralidad', 1, 3, '¿Qué significa que la atención se escapa como agua entre los dedos?', 'que el celular se moja|que los dedos se cansan|que es difícil mantener la concentración', 'que es difícil mantener la concentración'),
(6, 'oralidad', 2, 1, '¿Cuál es el propósito del discurso?', 'enseñar a escribir en castellano|valorar y cuidar las lenguas originarias|contar la historia de un pueblo', 'valorar y cuidar las lenguas originarias'),
(6, 'oralidad', 2, 2, '¿Qué quiere decir que, al desaparecer una lengua, se apaga una biblioteca?', 'que se pierde un saber guardado en la memoria|que cierran una biblioteca|que se queman libros', 'que se pierde un saber guardado en la memoria'),
(6, 'oralidad', 2, 3, '¿Qué demuestra que palabras como cancha o palta vengan del quechua?', 'que el quechua ya no se habla|que son palabras en inglés|que nuestras lenguas están vivas y conversan entre sí', 'que nuestras lenguas están vivas y conversan entre sí')
) AS v (grado, tipo_reto, orden_lectura, orden, enunciado, opciones, respuesta)
JOIN lectura_base b ON b.grado = v.grado AND b.tipo_reto = v.tipo_reto AND b.orden = v.orden_lectura;
