// Componente: LibrosOficiales
// Padre: Catalogo
// Recibe (props): recursos (los libros), cargando, puedeCambiar, cambiando (id del libro que se está guardando)
// Avisa al padre con: onCambiarEstado(libro) al presionar «Activar» o «Desactivar»
import { FUENTE_OFICIAL } from "../utils/catalogo";

const mayuscula = (texto) => (texto ? texto.charAt(0).toUpperCase() + texto.slice(1) : "");

// "Comunicación 1 : texto escolar - Primaria multigrado monolingüe" → área, título y subtítulo de la portada
function partesDelTitulo(titulo) {
  const [antes, despues = ""] = titulo.split(":");
  const [nombre, detalle = ""] = despues.split(" - ");
  return {
    area: antes.replace(/\s*\d+\s*$/, "").trim() || "Libro",
    nombre: mayuscula(nombre.trim()) || "Texto escolar",
    detalle: detalle.replace(/monolingüe/i, "").trim(),
  };
}

// El admin entrega los libros: solo los activos le aparecen al docente
export default function LibrosOficiales({ recursos, cargando, puedeCambiar, cambiando, onCambiarEstado }) {
  const activos = recursos.filter((r) => r.activo).length;
  return (
    <div className="card mb-4">
      <div className="card-header d-flex flex-wrap align-items-center gap-2">
        <h2>Libros para los docentes</h2>
        {!cargando && recursos.length > 0 && (
          <span className="badge-soft bs-p">{activos} de {recursos.length} activos</span>
        )}
      </div>
      <div className="card-body">
        {cargando ? (
          <div className="text-center text-secondary py-3">Cargando…</div>
        ) : recursos.length === 0 ? (
          <div className="text-center text-secondary py-3">
            Todavía no hay libros oficiales. Presiona «Actualizar catálogo» para traerlos.
          </div>
        ) : (
          <div className="libros-oficiales">
            {recursos.map((r) => {
              const { area, nombre, detalle } = partesDelTitulo(r.titulo);
              return (
                <div key={r.id} className={r.activo ? "" : "libro-inactivo"}>
                  {/* Portada del libro con el color de su grado */}
                  <div className={`libro-portada libro-grado-${r.grado ?? 0}`} title={r.titulo}>
                    <span className="portada-marco" aria-hidden="true"></span>
                    <span className="portada-lomo" aria-hidden="true"></span>
                    <span className="portada-etiqueta">Minedu</span>
                    <div className="portada-contenido">
                      <div className="portada-serie">{area}</div>
                      <div className="portada-titulo">{nombre}</div>
                      {detalle && <div className="portada-sub">{detalle}</div>}
                      <div className="portada-pie">
                        <div>
                          <div className="portada-numero">{r.grado ? `${r.grado}.°` : "–"}</div>
                          <div className="portada-grado">{r.grado ? "GRADO" : "SIN GRADO"}</div>
                        </div>
                        <i className="bi bi-book" aria-hidden="true"></i>
                      </div>
                    </div>
                  </div>

                  <div className="libro-nombre">{r.grado ? `${area} ${r.grado}.° grado` : area}</div>
                  <div className="d-flex flex-wrap align-items-center gap-2 mt-1">
                    <span className="note">
                      {r.lecturas_importadas === 1 ? "1 lectura sacada" : `${r.lecturas_importadas} lecturas sacadas`}
                    </span>
                    <span className={`badge-soft ${r.activo ? "bs-ok" : "bs-off"}`}>
                      {r.activo ? "Activo" : "Desactivado"}
                    </span>
                  </div>
                  <div className="libro-acciones d-flex gap-2 mt-2">
                    {puedeCambiar && (
                      <button type="button" className="btn btn-light flex-grow-1" disabled={cambiando === r.id}
                        onClick={() => onCambiarEstado(r)}>
                        {cambiando === r.id ? (
                          <span className="spinner-border spinner-border-sm"></span>
                        ) : r.activo ? (
                          <><i className="bi bi-eye-slash me-1"></i>Desactivar</>
                        ) : (
                          <><i className="bi bi-eye me-1"></i>Activar</>
                        )}
                      </button>
                    )}
                    {r.url_pdf && (
                      <a className="btn btn-light" href={r.url_pdf} target="_blank" rel="noreferrer"
                        title="Ver el PDF" aria-label={`Ver el PDF de ${r.titulo}`}>
                        <i className="bi bi-file-earmark-pdf"></i>
                      </a>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        )}
        <div className="note mt-4">Fuente: {FUENTE_OFICIAL}</div>
      </div>
    </div>
  );
}
