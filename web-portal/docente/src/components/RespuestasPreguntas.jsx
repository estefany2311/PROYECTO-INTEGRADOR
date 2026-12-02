import { useEffect, useState } from "react";
import {
  calificarPreguntas,
  descargarAudioRespuesta,
  obtenerRespuestas,
} from "../api";
import { formatearFechaLimite } from "../fechaLimite";

// Biblioteca: las respuestas de un alumno y la nota (0 a 20) de sus preguntas.
export default function RespuestasPreguntas({ aulaId, asignacionId, onCerrar, onCalificada }) {
  const [datos, setDatos] = useState(null);
  const [nota, setNota] = useState("");
  const [comentario, setComentario] = useState("");
  const [error, setError] = useState(null);
  const [guardando, setGuardando] = useState(false);

  useEffect(() => {
    let vigente = true;
    obtenerRespuestas(aulaId, asignacionId)
      .then((r) => {
        if (!vigente) return;
        setDatos(r);
        setNota(r.nota ?? "");
        setComentario(r.comentario ?? "");
      })
      .catch((e) => {
        if (vigente) setError(e.message);
      });
    return () => {
      vigente = false;
    };
  }, [aulaId, asignacionId]);

  const calificar = async (ev) => {
    ev.preventDefault();
    const numero = Number(nota);
    if (nota === "" || !Number.isInteger(numero) || numero < 0 || numero > 20) {
      setError("Escribe una nota entera de 0 a 20.");
      return;
    }
    setError(null);
    setGuardando(true);
    try {
      const r = await calificarPreguntas(aulaId, asignacionId, {
        nota: numero,
        comentario: comentario.trim(),
      });
      setDatos(r);
      onCalificada();
    } catch (e) {
      setError(e.message);
    } finally {
      setGuardando(false);
    }
  };

  return (
    <div className="modal d-block" tabIndex="-1" role="dialog" aria-label="Respuestas del alumno">
      <div className="modal-dialog modal-dialog-centered modal-dialog-scrollable modal-lg">
        <div className="modal-content border-0 rounded-4">
          <div className="modal-header border-0">
            <div>
              <h2 className="modal-title h5 fw-bold">{datos?.titulo || "Respuestas"}</h2>
              {datos && (
                <div className="text-secondary small">
                  {datos.alumno} · {formatearFechaLimite(datos.fechaLimite)} ·{" "}
                  {datos.abierta ? "Todavía puede responder o corregir" : datos.motivoCierre}
                </div>
              )}
            </div>
            <button type="button" className="btn-close" aria-label="Cerrar" onClick={onCerrar} />
          </div>

          <div className="modal-body">
            {error && <div className="alert alert-danger">{error}</div>}
            {!datos && !error && <p className="text-secondary">Cargando respuestas…</p>}

            {datos && (
              <>
                <ol className="respuestas-lista">
                  {datos.preguntas.map((p) => (
                    <li key={p.preguntaId}>
                      <p className="fw-semibold mb-1">{p.enunciado}</p>
                      {p.respuestaTexto && <p className="respuesta-texto">{p.respuestaTexto}</p>}
                      {p.tieneAudio && (
                        <AudioRespuesta
                          aulaId={aulaId}
                          asignacionId={asignacionId}
                          pregunta={p}
                        />
                      )}
                      {!p.respuestaTexto && !p.tieneAudio && (
                        <p className="text-secondary small mb-0">
                          Sin respuesta ({p.tipoRespuesta === "audio" ? "audio" : "escrito"}).
                        </p>
                      )}
                    </li>
                  ))}
                </ol>

                <form onSubmit={calificar} noValidate>
                  <div className="row g-2">
                    <div className="col-md-3">
                      <label htmlFor="nota-preguntas" className="form-label fw-semibold">
                        Nota (0 a 20)
                      </label>
                      <input
                        id="nota-preguntas"
                        type="number"
                        min="0"
                        max="20"
                        step="1"
                        className="form-control"
                        value={nota}
                        onChange={(ev) => setNota(ev.target.value)}
                      />
                    </div>
                    <div className="col-md-9">
                      <label htmlFor="comentario-preguntas" className="form-label fw-semibold">
                        Comentario <span className="text-secondary fw-normal">(opcional)</span>
                      </label>
                      <textarea
                        id="comentario-preguntas"
                        className="form-control"
                        rows="2"
                        maxLength="500"
                        value={comentario}
                        onChange={(ev) => setComentario(ev.target.value)}
                      />
                    </div>
                  </div>
                  <div className="form-text mb-2">
                    Al calificar, el alumno ya no podrá cambiar sus respuestas.
                  </div>
                  <button type="submit" className="btn btn-primary" disabled={guardando}>
                    {guardando ? "Guardando…" : "Guardar nota"}
                  </button>
                  {datos.nota != null && (
                    <span className="ms-3 text-success" role="status">
                      Nota guardada: {datos.nota}/20
                    </span>
                  )}
                </form>
              </>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}

// el audio exige el token: se descarga y se reproduce desde un blob
function AudioRespuesta({ aulaId, asignacionId, pregunta }) {
  const [url, setUrl] = useState(null);
  const [error, setError] = useState(null);

  useEffect(
    () => () => {
      if (url) URL.revokeObjectURL(url);
    },
    [url]
  );

  const cargar = async () => {
    setError(null);
    try {
      const audio = await descargarAudioRespuesta(aulaId, asignacionId, pregunta.preguntaId);
      setUrl(URL.createObjectURL(audio));
    } catch (e) {
      setError(e.message);
    }
  };

  if (url) return <audio controls autoPlay src={url} />;
  return (
    <>
      <button type="button" className="btn btn-sm btn-outline-primary rounded-pill" onClick={cargar}>
        <i className="bi bi-play-fill me-1" aria-hidden="true" />
        Escuchar respuesta
      </button>
      {error && <span className="text-danger small ms-2">{error}</span>}
    </>
  );
}
