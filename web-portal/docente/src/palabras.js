// Biblioteca: cuántas palabras conviene dar para que el alumno alcance a leerlas
// en una grabación de 5 minutos, según el grado del libro. Es una
// recomendación: no impide guardar ni asignar.
const RECOMENDADO_POR_GRADO = { 1: 150, 2: 200, 3: 300, 4: 350, 5: 400, 6: 450 };
const RECOMENDADO_SIN_GRADO = 300;

export const palabrasRecomendadas = (grado) =>
  RECOMENDADO_POR_GRADO[grado] || RECOMENDADO_SIN_GRADO;

// Solo importa en lo que se graba (lectura y oralidad); escribir no tiene tope.
export const superaRecomendado = (tipoReto, texto, grado) =>
  tipoReto !== "escritura" && contarPalabras(texto) > palabrasRecomendadas(grado);

// No cuentan los signos sueltos.
export const contarPalabras = (texto) =>
  (texto || "").split(/\s+/).filter((parte) => /[\p{L}\p{N}]/u.test(parte)).length;
