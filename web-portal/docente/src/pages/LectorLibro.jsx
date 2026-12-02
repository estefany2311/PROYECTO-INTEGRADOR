import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { listarLibros, obtenerPdfLibro } from "../api";
import EnviarAlCatalogo from "../components/EnviarAlCatalogo";

// Biblioteca: lectura de un libro dentro del portal. El PDF lo entrega el
// backend y se muestra con el visor del navegador, que indica el número de
// página (el que se usará para elegir qué asignar).
export default function LectorLibro() {
  const { libroId } = useParams();
  const [titulo, setTitulo] = useState("");
  const [grado, setGrado] = useState(null);
  const [url, setUrl] = useState(null);
  const [error, setError] = useState(null);
  const [recarga, setRecarga] = useState(0);
  const [enviando, setEnviando] = useState(false);

  // el título es un adorno: si falla, el libro se puede leer igual
  useEffect(() => {
    let vigente = true;
    listarLibros()
      .then((libros) => {
        const libro = (libros || []).find((l) => String(l.id) === String(libroId));
        if (vigente && libro) {
          setTitulo(libro.titulo);
          setGrado(libro.grado);
        }
      })
      .catch(() => {});
    return () => {
      vigente = false;
    };
  }, [libroId]);

  useEffect(() => {
    let vigente = true;
    let creada = null;

    obtenerPdfLibro(libroId)
      .then((archivo) => {
        if (!vigente) return;
        creada = URL.createObjectURL(archivo);
        setUrl(creada);
      })
      .catch((e) => {
        if (vigente) setError(e.message);
      });

    return () => {
      vigente = false;
      if (creada) URL.revokeObjectURL(creada);
    };
  }, [libroId, recarga]);

  const reintentar = () => {
    setError(null);
    setUrl(null);
    setRecarga((n) => n + 1);
  };

  return (
    <div className="biblioteca-page">
      <section className="dashboard-hero" aria-labelledby="titulo-lector">
        <div>
          <Link to="/biblioteca" className="detalle-volver">
            <i className="bi bi-arrow-left" aria-hidden="true" />
            Volver a la Biblioteca
          </Link>
          <h1 id="titulo-lector" className="dashboard-titulo lector-titulo">
            {titulo || "Libro"}
          </h1>
          <p className="dashboard-sub">
            Para elegir páginas usa el número que muestra el visor, no el que
            está impreso en el libro.
          </p>
        </div>
        <div className="dashboard-controles">
          <button
            type="button"
            className="btn btn-primary rounded-pill"
            onClick={() => setEnviando(true)}
            disabled={enviando}
          >
            <i className="bi bi-send me-1" aria-hidden="true" />
            Enviar al catálogo
          </button>
        </div>
      </section>

      {/* va encima del visor para revisar el texto mirando el libro */}
      {enviando && (
        <EnviarAlCatalogo
          libroId={libroId}
          grado={grado}
          onCerrar={() => setEnviando(false)}
        />
      )}

      {error ? (
        <div
          className="alert alert-danger d-flex justify-content-between align-items-center gap-2 flex-wrap"
          role="alert"
        >
          <span>{error}</span>
          <button
            type="button"
            className="btn btn-sm btn-outline-danger rounded-pill"
            onClick={reintentar}
          >
            Reintentar
          </button>
        </div>
      ) : !url ? (
        <div className="panel text-center py-5">
          <span className="spinner-border text-warning" role="status" aria-hidden="true" />
          <p className="text-secondary mt-3 mb-0">
            Abriendo el libro… La primera vez puede tardar alrededor de un minuto.
          </p>
        </div>
      ) : (
        <iframe
          className="lector-visor"
          src={url}
          title={titulo ? `Libro: ${titulo}` : "Libro"}
        />
      )}
    </div>
  );
}
