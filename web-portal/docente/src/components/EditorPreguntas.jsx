// Biblioteca: las preguntas de un fragmento, una por casilla, y cómo responderá
// el alumno cada una.
export const MAXIMO_PREGUNTAS = 10;

export default function EditorPreguntas({ preguntas, onCambiar }) {
  const editar = (indice, cambio) =>
    onCambiar(preguntas.map((p, i) => (i === indice ? { ...p, ...cambio } : p)));

  return (
    <ol className="preguntas-editor">
      {preguntas.map((pregunta, indice) => (
        <li key={pregunta.clave}>
          <div className="row g-2 align-items-start">
            <div className="col-12 col-md-8">
              <textarea
                className="form-control"
                rows="2"
                maxLength="500"
                aria-label={`Pregunta ${indice + 1}`}
                value={pregunta.enunciado}
                onChange={(ev) => editar(indice, { enunciado: ev.target.value })}
              />
            </div>
            <div className="col-8 col-md-3">
              <select
                className="form-select"
                aria-label={`Cómo responde la pregunta ${indice + 1}`}
                value={pregunta.tipoRespuesta}
                onChange={(ev) => editar(indice, { tipoRespuesta: ev.target.value })}
              >
                <option value="texto">Escrito</option>
                <option value="audio">Audio</option>
              </select>
            </div>
            <div className="col-4 col-md-1">
              <button
                type="button"
                className="btn btn-outline-secondary"
                aria-label={`Quitar la pregunta ${indice + 1}`}
                onClick={() => onCambiar(preguntas.filter((_, i) => i !== indice))}
              >
                <i className="bi bi-trash" aria-hidden="true" />
              </button>
            </div>
          </div>
        </li>
      ))}
    </ol>
  );
}
