import { useEffect, useState } from "react";
import { cambiarEstadoLibro, listarRecursosOficiales, sincronizarRecursos } from "../api";
import LibrosOficiales from "../components/LibrosOficiales";

// El admin solo entrega los libros: los docentes sacan sus textos desde su portal

export default function Catalogo({ onNoAutorizado, puede = () => true }) {
  const [error, setError] = useState("");
  const [exito, setExito] = useState("");
  const [recursos, setRecursos] = useState([]);
  const [cargandoRecursos, setCargandoRecursos] = useState(true);
  const [recargaRecursos, setRecargaRecursos] = useState(0);
  const [cambiando, setCambiando] = useState(null);
  const [actualizando, setActualizando] = useState(false);

  // T-444: libros oficiales (se vuelven a pedir al actualizar el catálogo o al importar)
  useEffect(() => {
    let activo = true;
    listarRecursosOficiales()
      .then((datos) => activo && setRecursos(Array.isArray(datos) ? datos : datos.results ?? []))
      .catch((err) => {
        if (activo && err.estado === 401) onNoAutorizado();
      })
      .finally(() => activo && setCargandoRecursos(false));
    return () => {
      activo = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [recargaRecursos]);

  useEffect(() => {
    if (!exito) return;
    const t = setTimeout(() => setExito(""), 4000);
    return () => clearTimeout(t);
  }, [exito]);

  // T-444: "Actualizar catálogo" vuelve a leer la Biblioteca Escolar Digital
  const actualizarCatalogo = async () => {
    setActualizando(true);
    setError("");
    try {
      const r = await sincronizarRecursos();
      setExito(`Catálogo actualizado. ${r.resultado}`);
      setCargandoRecursos(true);
      setRecargaRecursos((n) => n + 1);
    } catch (err) {
      if (err.estado === 401) onNoAutorizado();
      else setError(err.datos?.detail ?? err.mensaje ?? "No se pudo actualizar el catálogo.");
    } finally {
      setActualizando(false);
    }
  };

  // Activa o desactiva un libro para los docentes
  const cambiarEstado = async (libro) => {
    setCambiando(libro.id);
    setError("");
    try {
      const actualizado = await cambiarEstadoLibro(libro.id, !libro.activo);
      setRecursos((lista) => lista.map((r) => (r.id === actualizado.id ? actualizado : r)));
      setExito(actualizado.activo
        ? "Libro activado: los docentes ya pueden usarlo."
        : "Libro desactivado: los docentes ya no lo verán.");
    } catch (err) {
      if (err.estado === 401) onNoAutorizado();
      else setError(err.datos?.detail ?? err.mensaje ?? "No se pudo cambiar el estado del libro.");
    } finally {
      setCambiando(null);
    }
  };

  return (
    <section>
      <div className="page-title d-flex flex-wrap justify-content-between align-items-end gap-2 mb-4">
        <div>
          <h1>Catálogo de libros</h1>
          <div className="breadcrumb text-secondary">Contenido / Catálogo</div>
        </div>
        <div className="d-flex flex-wrap gap-2">
          {puede("catalogo.editar") && (
            <button type="button" className="btn btn-primary" onClick={actualizarCatalogo} disabled={actualizando}>
              {actualizando ? (
                <><span className="spinner-border spinner-border-sm me-2"></span>Actualizando…</>
              ) : (
                <><i className="bi bi-arrow-repeat me-1"></i>Actualizar catálogo</>
              )}
            </button>
          )}
        </div>
      </div>

      {error && <div className="alert alert-danger py-2 small">{error}</div>}

      {exito && (
        <div className="alert alert-success py-2 small d-flex gap-2 align-items-center">
          <i className="bi bi-check-circle"></i>{exito}
        </div>
      )}

      <LibrosOficiales
        recursos={recursos}
        cargando={cargandoRecursos}
        puedeCambiar={puede("catalogo.desactivar")}
        cambiando={cambiando}
        onCambiarEstado={cambiarEstado}
      />
    </section>
  );
}