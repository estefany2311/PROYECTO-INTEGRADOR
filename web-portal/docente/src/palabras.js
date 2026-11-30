// Biblioteca: límite acordado con la app del alumno, que graba hasta 2 minutos.
export const MAXIMO_PALABRAS = 100;

// Igual que el backend: no cuentan los signos sueltos.
export const contarPalabras = (texto) =>
  (texto || "").split(/\s+/).filter((parte) => /[\p{L}\p{N}]/u.test(parte)).length;
