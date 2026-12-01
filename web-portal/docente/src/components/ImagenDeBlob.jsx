import { useEffect, useRef } from "react";

// Muestra una imagen que llegó con fetch (las rutas piden el token, que un
// <img src> no puede enviar) y libera la memoria cuando deja de usarse.
export default function ImagenDeBlob({ blob, alt, ...resto }) {
  const imagen = useRef(null);

  useEffect(() => {
    const url = URL.createObjectURL(blob);
    imagen.current.src = url;
    return () => URL.revokeObjectURL(url);
  }, [blob]);

  return <img ref={imagen} alt={alt} {...resto} />;
}
