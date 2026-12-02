import { useEffect, useState } from "react";
import { obtenerImagenFragmento } from "../api";
import ImagenDeBlob from "./ImagenDeBlob";

// Una imagen ya guardada: se descarga con la sesión del docente.
function ImagenGuardada({ fragmentoId, imagen, numero }) {
  const [blob, setBlob] = useState(null);
  const [fallo, setFallo] = useState(false);

  useEffect(() => {
    let vigente = true;
    Promise.resolve(obtenerImagenFragmento(fragmentoId, imagen.id))
      .then((archivo) => {
        if (vigente) setBlob(archivo);
      })
      .catch(() => {
        if (vigente) setFallo(true);
      });
    return () => {
      vigente = false;
    };
  }, [fragmentoId, imagen.id]);

  if (fallo) return <p className="text-danger small">No se pudo cargar la imagen {numero}.</p>;
  if (!blob) return <p className="text-secondary small">Cargando la imagen {numero}…</p>;
  return (
    <ImagenDeBlob
      blob={blob}
      alt={`Imagen ${numero}`}
      className={`imagen-fragmento imagen-${imagen.tamano}`}
    />
  );
}

export default function ImagenesFragmento({ fragmento }) {
  return fragmento.imagenes.map((imagen, i) => (
    <ImagenGuardada key={imagen.id} fragmentoId={fragmento.id} imagen={imagen} numero={i + 1} />
  ));
}
