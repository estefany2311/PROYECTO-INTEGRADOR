import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { eliminarFragmento, listarFragmentos } from "../api";
import { MAXIMO_PALABRAS, pasaDelMaximo } from "../palabras";
import AsignarFragmento from "./AsignarFragmento";

// Catálogo: los fragmentos que este docente guardó desde la Biblioteca.
const paginas = (f) =>
  f.paginaDesde === f.paginaHasta
    ? `página ${f.paginaDesde}`
    : `páginas ${f.paginaDesde} a ${f.paginaHasta}`;

export default function MisFragmentos() {
  const [fragmentos, setFragmentos] = useState(null);
  const [error, setError] = useState(null);
  const [porEliminar, setPorEliminar] = useState(null); // id que pide confirmación
  const [asignando, setAsignando] = useState(null); // fragmento que se asigna
  const [mensaje, setMensaje] = useState(null);

  useEffect(() => {
    let vigente = true;
    Promise.resolve(listarFragmentos())
      .then((data) => {
        if (vigente) setFragmentos(data || []);
      })
      .catch((e) => {
        if (vigente) setError(e.message);
      });
    return () => {
      vigente = false;
    };
  }, []);

  const eliminar = async (id) => {
    setError(null);
    try {
      await eliminarFragmento(id);
      setFragmentos((lista) => lista.filter((f) => f.id !== id));
    } catch (e) {
      setError(e.message);
    } finally {
      setPorEliminar(null);
    }
  };

  return (
    <section className="panel mis-fragmentos" aria-labelledby="titulo-fragmentos">
      <h2 id="titulo-fragmentos" className="h5 fw-bold mb-1">
        Mis fragmentos
      </h2>
      <p className="text-secondary small">
        Textos que guardaste desde la <Link to="/biblioteca">Biblioteca</Link>. Al asignarlos
        aparecen en <Link to="/tareas">Tareas</Link>.
      </p>

      {mensaje && (
        <div className="alert alert-success" role="status">
          {mensaje}
        </div>
      )}

      {error && (
        <div className="alert alert-danger" role="alert">
          {error}
        </div>
      )}

      {fragmentos?.length === 0 && (
        <p className="text-secondary mb-0">Aún no has guardado ningún fragmento.</p>
      )}

      {fragmentos?.length > 0 && (
        <div className="row g-3">
          {fragmentos.map((f) => (
            <div className="col-md-6 col-xl-4" key={f.id}>
              <article
                className="fragmento-card h-100 d-flex flex-column"
                aria-label={f.titulo}
              >
                <h3 className="h6 fw-bold mb-1">{f.titulo}</h3>
                <p className="text-secondary small mb-2">
                  {f.libroTitulo} · {paginas(f)}
                </p>
                <div className="d-flex flex-wrap gap-2 mb-2">
                  {f.grado && <span className="insignia">{f.grado}.º grado</span>}
                  <span className="tag tag-neutro">{f.tipoReto}</span>
                </div>
                <details className="mb-2">
                  <summary>Ver texto</summary>
                  <p className="fragmento-texto">{f.texto}</p>
                  {f.preguntas?.length > 0 && (
                    <ol className="small mb-0 mt-2">
                      {f.preguntas.map((p) => (
                        <li key={p.id}>
                          {p.enunciado}{" "}
                          <span className="text-secondary">
                            ({p.tipoRespuesta === "audio" ? "audio" : "escrito"})
                          </span>
                        </li>
                      ))}
                    </ol>
                  )}
                </details>

                <div className="mt-auto d-flex flex-wrap gap-2">
                  {pasaDelMaximo(f.tipoReto, f.texto) ? (
                    <span className="small text-danger w-100">
                      Pasa de {MAXIMO_PALABRAS} palabras: no se puede asignar.
                    </span>
                  ) : (
                    <button
                      type="button"
                      className="btn btn-sm btn-primary rounded-pill"
                      aria-label={`Asignar ${f.titulo}`}
                      onClick={() => {
                        setMensaje(null);
                        setAsignando(f);
                      }}
                    >
                      <i className="bi bi-send me-1" aria-hidden="true" />
                      Asignar
                    </button>
                  )}
                  {porEliminar === f.id ? (
                    <div className="d-flex flex-wrap align-items-center gap-2">
                      <span className="small">¿Eliminarlo? Las tareas ya asignadas se conservan.</span>
                      <button
                        type="button"
                        className="btn btn-sm btn-outline-danger rounded-pill"
                        onClick={() => eliminar(f.id)}
                      >
                        Sí, eliminar
                      </button>
                      <button
                        type="button"
                        className="btn btn-sm btn-outline-secondary rounded-pill"
                        onClick={() => setPorEliminar(null)}
                      >
                        No
                      </button>
                    </div>
                  ) : (
                    <button
                      type="button"
                      className="btn btn-sm btn-outline-secondary rounded-pill"
                      aria-label={`Eliminar ${f.titulo}`}
                      onClick={() => setPorEliminar(f.id)}
                    >
                      <i className="bi bi-trash me-1" aria-hidden="true" />
                      Eliminar
                    </button>
                  )}
                </div>
              </article>
            </div>
          ))}
        </div>
      )}

      {asignando && (
        <AsignarFragmento
          fragmento={asignando}
          onCerrar={() => setAsignando(null)}
          onAsignado={(texto) => {
            setAsignando(null);
            setMensaje(texto);
          }}
        />
      )}
    </section>
  );
}
