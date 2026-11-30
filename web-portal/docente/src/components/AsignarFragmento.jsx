import { useEffect, useState } from "react";
import {
  asignarFragmento,
  listarAulas,
  listarEstudiantes,
  listarGrupos,
} from "../api";
import { obtenerAulaSeleccionada } from "../aulaSeleccionada";
import { hoyISO } from "../fechaLimite";

// Biblioteca: asigna un fragmento a un alumno, a un grupo o a un grado del aula.
const DESTINOS = [
  { valor: "estudiante", texto: "Un alumno", campo: "estudianteId" },
  { valor: "grupo", texto: "Un grupo", campo: "grupoId" },
  { valor: "grado", texto: "Un grado", campo: "gradoId" },
];

const textoAlumnos = (n) => `${n} ${n === 1 ? "alumno" : "alumnos"}`;

const resumen = ({ asignados, yaLoTenian }) => {
  if (asignados === 0) return `Ya lo tenían todos (${textoAlumnos(yaLoTenian)}).`;
  const extra = yaLoTenian > 0 ? `; ${yaLoTenian} ya lo tenían` : "";
  return `Tarea asignada a ${textoAlumnos(asignados)}${extra}.`;
};

export default function AsignarFragmento({ fragmento, onCerrar, onAsignado }) {
  const [aulas, setAulas] = useState(null);
  const [aulaId, setAulaId] = useState("");
  const [alumnos, setAlumnos] = useState([]);
  const [grupos, setGrupos] = useState([]);
  const [destino, setDestino] = useState("estudiante");
  const [cargadas, setCargadas] = useState(false); // alumnos y grupos del aula
  const [elegido, setElegido] = useState("");
  const [fechaLimite, setFechaLimite] = useState("");
  const [error, setError] = useState(null);
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    let vigente = true;
    listarAulas()
      .then((data) => {
        if (!vigente) return;
        setAulas(data);
        const guardada = obtenerAulaSeleccionada();
        const inicial = data.find((a) => String(a.id) === String(guardada)) || data[0];
        if (inicial) setAulaId(String(inicial.id));
      })
      .catch((e) => {
        if (vigente) setError(e.message);
      });
    return () => {
      vigente = false;
    };
  }, []);

  useEffect(() => {
    if (!aulaId) return;
    let vigente = true;
    Promise.all([listarEstudiantes(aulaId), listarGrupos(aulaId)])
      .then(([listaAlumnos, listaGrupos]) => {
        if (!vigente) return;
        setAlumnos(listaAlumnos || []);
        setGrupos(listaGrupos || []);
        setCargadas(true);
      })
      .catch((e) => {
        if (vigente) setError(e.message);
      });
    return () => {
      vigente = false;
    };
  }, [aulaId]);

  const aula = aulas?.find((a) => String(a.id) === String(aulaId));
  const opciones = {
    estudiante: alumnos
      .filter((a) => a.activo)
      .map((a) => ({ id: a.id, texto: `${a.nombres} ${a.apellidos} · ${a.gradoNombre}` })),
    grupo: grupos.map((g) => ({ id: g.id, texto: g.nombre })),
    grado: (aula?.grados || []).map((g) => ({ id: g.id, texto: g.nombre })),
  }[destino];

  const cambiarAula = (id) => {
    setAulaId(id);
    setAlumnos([]);
    setGrupos([]);
    setCargadas(false);
    setElegido("");
    setError(null);
  };

  const asignar = async (ev) => {
    ev.preventDefault();
    if (!elegido) {
      setError("Elige quién recibirá la tarea.");
      return;
    }
    setError(null);
    setEnviando(true);
    try {
      const { campo } = DESTINOS.find((d) => d.valor === destino);
      const respuesta = await asignarFragmento(aulaId, fragmento.id, {
        [campo]: Number(elegido),
        ...(fechaLimite ? { fechaLimite } : {}),
      });
      onAsignado(`«${fragmento.titulo}»: ${resumen(respuesta)}`);
    } catch (e) {
      setError(e.message);
      setEnviando(false);
    }
  };

  return (
    <div className="modal d-block" tabIndex="-1" role="dialog" aria-label="Asignar fragmento">
      <div className="modal-dialog modal-dialog-centered">
        <form className="modal-content border-0 rounded-4" onSubmit={asignar} noValidate>
          <div className="modal-header border-0">
            <h2 className="modal-title h5 fw-bold">Asignar «{fragmento.titulo}»</h2>
            <button type="button" className="btn-close" aria-label="Cerrar" onClick={onCerrar} />
          </div>

          <div className="modal-body">
            {error && <div className="alert alert-danger">{error}</div>}

            {aulas?.length === 0 ? (
              <p className="mb-0">Primero registra un aula en «Mis aulas».</p>
            ) : (
              <>
                <label htmlFor="aula-fragmento" className="form-label fw-semibold">Aula</label>
                <select
                  id="aula-fragmento"
                  className="form-select mb-3"
                  value={aulaId}
                  onChange={(ev) => cambiarAula(ev.target.value)}
                >
                  {(aulas || []).map((a) => (
                    <option key={a.id} value={a.id}>{a.nombre}</option>
                  ))}
                </select>

                <fieldset className="mb-3">
                  <legend className="form-label fw-semibold fs-6">Asignar a</legend>
                  {DESTINOS.map((d) => (
                    <div className="form-check form-check-inline" key={d.valor}>
                      <input
                        className="form-check-input"
                        type="radio"
                        name="destino-fragmento"
                        id={`destino-${d.valor}`}
                        checked={destino === d.valor}
                        onChange={() => {
                          setDestino(d.valor);
                          setElegido("");
                        }}
                      />
                      <label className="form-check-label" htmlFor={`destino-${d.valor}`}>
                        {d.texto}
                      </label>
                    </div>
                  ))}
                </fieldset>

                <label htmlFor="elegido-fragmento" className="form-label fw-semibold">
                  {DESTINOS.find((d) => d.valor === destino).texto}
                </label>
                <select
                  id="elegido-fragmento"
                  className="form-select"
                  value={elegido}
                  onChange={(ev) => setElegido(ev.target.value)}
                >
                  <option value="">Selecciona</option>
                  {opciones.map((o) => (
                    <option key={o.id} value={o.id}>{o.texto}</option>
                  ))}
                </select>
                {cargadas && opciones.length === 0 && (
                  <div className="form-text text-danger">
                    {destino === "estudiante" &&
                      "Esta aula no tiene alumnos activos. Créalos o reactívalos en «Alumnos»."}
                    {destino === "grupo" && "Esta aula no tiene grupos. Créalos en «Grupos»."}
                    {destino === "grado" && "Esta aula no tiene grados registrados."}
                  </div>
                )}

                <label htmlFor="fecha-fragmento" className="form-label fw-semibold mt-3">
                  Fecha límite <span className="text-secondary fw-normal">(opcional)</span>
                </label>
                <input
                  id="fecha-fragmento"
                  type="date"
                  className="form-control"
                  min={hoyISO()}
                  value={fechaLimite}
                  onChange={(ev) => setFechaLimite(ev.target.value)}
                />
              </>
            )}
          </div>

          <div className="modal-footer border-0">
            <button type="button" className="btn btn-outline-secondary rounded-pill" onClick={onCerrar}>
              Cancelar
            </button>
            <button type="submit" className="btn btn-primary" disabled={enviando || !aulaId}>
              {enviando ? "Asignando…" : "Asignar tarea"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
