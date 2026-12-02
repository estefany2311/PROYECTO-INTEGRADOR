import { useEffect, useState } from "react";
import Koala from "../components/Koala";
import { listarColegios, listarDocentes, listarLecturas, listarRecursosOficiales, revisarPendientes } from "../api";

const saludoDelDia = () => {
  const hora = new Date().getHours();
  if (hora < 12) return "Buenos días";
  if (hora < 19) return "Buenas tardes";
  return "Buenas noches";
};

const fechaDeHoy = () =>
  new Date().toLocaleDateString("es-PE", { weekday: "long", day: "numeric", month: "long" });

const comoLista = (datos) => (Array.isArray(datos) ? datos : datos?.results ?? []);

// clave: nombre único de la tarjeta · id: pantalla a la que lleva
const TARJETAS = [
  { clave: "colegios", id: "colegios", permiso: "colegios.ver", titulo: "Colegios", icono: "bi-building", tono: "turquesa",
    cargar: () => listarColegios().then((d) => comoLista(d).length) },
  { clave: "docentes", id: "docentes", permiso: "docentes.ver", titulo: "Docentes", icono: "bi-person-badge", tono: "azul",
    cargar: () => listarDocentes().then((d) => comoLista(d).length) },
  { clave: "libros", id: "catalogo", permiso: "catalogo.ver", titulo: "Libros activos", icono: "bi-book", tono: "rosa",
    cargar: () => listarRecursosOficiales().then((d) => {
      const libros = comoLista(d);
      return `${libros.filter((l) => l.activo).length} de ${libros.length}`;
    }) },
  { clave: "lecturas", id: "catalogo", permiso: "catalogo.ver", titulo: "Lecturas de los docentes", icono: "bi-journal-richtext",
    tono: "verde", cargar: () => listarLecturas().then((d) => comoLista(d).length) },
];

// El admin entrega los libros: ya no agrega lecturas (las sacan los docentes)
const ACCESOS = [
  { id: "colegios", permiso: "colegios.crear", texto: "Registrar un colegio", detalle: "Con su código modular y ubicación",
    icono: "bi-building-add" },
  { id: "docentes", permiso: "docentes.crear", texto: "Crear un docente", detalle: "Y asignarlo a su colegio",
    icono: "bi-person-plus" },
  { id: "catalogo", permiso: "catalogo.desactivar", texto: "Activar libros", detalle: "Elige qué libros usan los docentes",
    icono: "bi-book" },
  { id: "configuracion", permiso: "configuracion.editar", texto: "Configurar la evaluación con IA",
    detalle: "Voz, ortografía, puntos y niveles", icono: "bi-sliders" },
  { id: "reportes", permiso: "reportes.ver", texto: "Ver reportes", detalle: "Rendimiento por colegio y mapa de calor",
    icono: "bi-bar-chart" },
];

export default function Inicio({ nombre, rol, puede = () => true, onNavegar, onNoAutorizado }) {
  const [totales, setTotales] = useState({});
  const [pendientes, setPendientes] = useState(null);   // { pendientes, puntos } o "error"
  const vePendientes = rol === "ADMIN" && puede("reportes.ver");

  const tarjetas = TARJETAS.filter((t) => puede(t.permiso));
  const accesos = ACCESOS.filter((a) => puede(a.permiso));
  const primerNombre = (nombre || "").trim().split(" ")[0] || (rol === "ADMIN" ? "administrador" : "");

  useEffect(() => {
    let activo = true;
    tarjetas.forEach((t) => {
      t.cargar()
        .then((n) => activo && setTotales((actual) => ({ ...actual, [t.clave]: n })))
        .catch((err) => {
          if (!activo) return;
          if (err.estado === 401) onNoAutorizado();
          else setTotales((actual) => ({ ...actual, [t.clave]: "—" }));
        });
    });
    if (vePendientes) {
      revisarPendientes()
        .then((datos) => activo && setPendientes(datos))
        .catch((err) => {
          if (!activo) return;
          if (err.estado === 401) onNoAutorizado();
          else setPendientes("error");
        });
    }
    return () => {
      activo = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  return (
    <section>
      <div className="bienvenida mb-4">
        <div className="bienvenida-texto">
          <span className="bienvenida-chip">
            <i className="bi bi-stars me-1"></i>{saludoDelDia()} · <span className="text-capitalize">{fechaDeHoy()}</span>
          </span>
          <h1>¡Hola, {primerNombre}!</h1>
          <p>
            {rol === "ADMIN"
              ? "Desde aquí entregas los libros a los docentes, registras colegios y docentes, configuras la evaluación con IA y revisas cómo van los alumnos."
              : "Qué bueno verte. Aquí tienes un resumen de lo que puedes consultar en la plataforma."}
          </p>
          {rol && <span className="badge-rol"><i className="bi bi-shield-check me-1"></i>{rol === "ADMIN" ? "Administrador" : rol}</span>}
        </div>
        <div className="bienvenida-koala">
          {/* Consejo del koala: antes era una tarjeta aparte */}
          <div className="burbuja burbuja-consejo">
            <span className="burbuja-titulo">Consejo del koala</span>
            Activa el libro de cada grado para que los docentes saquen de él las lecturas de sus alumnos.
          </div>
          <Koala size={170} saludando className="koala-flota" />
        </div>
      </div>

      {tarjetas.length > 0 && (
        <div className="row g-3 mb-4">
          {tarjetas.map((t) => (
            <div key={t.clave} className="col-sm-6 col-xl-3">
              <button type="button" className={`kpi-card tono-${t.tono}`} onClick={() => onNavegar(t.id)}>
                <span className="kpi-icono"><i className={`bi ${t.icono}`}></i></span>
                <span className="kpi-datos">
                  <span className="kpi-valor">{totales[t.clave] ?? <span className="spinner-border spinner-border-sm"></span>}</span>
                  <span className="kpi-titulo">{t.titulo}</span>
                </span>
                <i className="bi bi-chevron-right kpi-flecha"></i>
              </button>
            </div>
          ))}
        </div>
      )}

      <div className="row g-3">
        <div className="col-lg-7">
          <div className="card h-100">
            <div className="card-header"><h2 className="h6 m-0 fw-semibold">Accesos rápidos</h2></div>
            <div className="card-body d-grid gap-2">
              {accesos.length === 0 && <p className="note m-0">Tu rol no tiene acciones de gestión en este portal.</p>}
              {accesos.map((a) => (
                <button key={a.texto} type="button" className="acceso" onClick={() => onNavegar(a.id)}>
                  <i className={`bi ${a.icono}`}></i>
                  <span>
                    <span className="d-block fw-semibold">{a.texto}</span>
                    <span className="d-block note">{a.detalle}</span>
                  </span>
                  <i className="bi bi-arrow-right ms-auto"></i>
                </button>
              ))}
            </div>
          </div>
        </div>
        {vePendientes && (
          <div className="col-lg-5">
            <div className="card h-100">
              <div className="card-header d-flex align-items-center gap-2">
                <h2 className="h6 m-0 fw-semibold">Pendientes</h2>
                {pendientes && pendientes !== "error" && (
                  <span className={`badge-soft ms-auto ${pendientes.pendientes ? "bs-p" : "bs-ok"}`}>
                    {pendientes.pendientes === 0 ? "Todo al día"
                      : pendientes.pendientes === 1 ? "1 por resolver" : `${pendientes.pendientes} por resolver`}
                  </span>
                )}
              </div>
              <div className="card-body d-grid gap-2">
                {pendientes === null && <div className="text-center text-secondary py-3">Revisando…</div>}
                {pendientes === "error" && <p className="note m-0">No se pudieron revisar los pendientes.</p>}
                {pendientes && pendientes !== "error" && pendientes.puntos.map((p) => (
                  <div key={p.clave} className={`pendiente pendiente-${p.estado}`}>
                    <span className="pendiente-icono">
                      <i className={`bi ${p.estado === "pendiente" ? "bi-exclamation" : "bi-check-lg"}`}></i>
                    </span>
                    <span className="flex-grow-1">
                      <span className="d-block fw-semibold">{p.titulo}</span>
                      <span className="d-block note">{p.detalle}</span>
                    </span>
                    {p.accion && (
                      <button type="button" className="btn btn-sm btn-light" onClick={() => onNavegar(p.pagina)}>
                        {p.accion}
                      </button>
                    )}
                  </div>
                ))}
                {pendientes && pendientes !== "error" && (
                  <p className="note m-0 mt-1">Se revisa cada vez que entras al panel.</p>
                )}
              </div>
            </div>
          </div>
        )}
      </div>
    </section>
  );
}
