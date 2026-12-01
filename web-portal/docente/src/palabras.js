// Biblioteca: límite acordado con la app del alumno, que graba hasta 2 minutos.
export const MAXIMO_PALABRAS = 100;

// El máximo es para lo que se graba (lectura y oralidad); escribir no tiene ese tope.
export const pasaDelMaximo = (tipoReto, texto) =>
  tipoReto !== "escritura" && contarPalabras(texto) > MAXIMO_PALABRAS;

// Igual que el backend: no cuentan los signos sueltos.
export const contarPalabras = (texto) =>
  (texto || "").split(/\s+/).filter((parte) => /[\p{L}\p{N}]/u.test(parte)).length;
