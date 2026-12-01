import { useState } from "react";
import { Link } from "react-router-dom";
import { guardarFragmento, obtenerTextoLibro } from "../api";
import { MAXIMO_PALABRAS, contarPalabras, pasaDelMaximo } from "../palabras";

// Biblioteca: del libro al catálogo en dos momentos: elegir las páginas y
// revisar el texto antes de guardarlo.
const MAXIMO_PAGINAS = 10;
const MAXIMO_TEXTO = 5000;

const TIPOS = [
  { valor: "lectura", texto: "Lectura" },
  { valor: "escritura", texto: "Escritura" },
  { valor: "oralidad", texto: "Oralidad" },
];

const errorDePaginas = (desde, hasta) => {
  const a = Number(desde);
  const b = Number(hasta);
  if (!Number.isInteger(a) || !Number.isInteger(b) || a < 1 || b < 1) {
    return "Escribe los números de página.";
  }
  if (b < a) return "La última página no puede ser menor que la primera.";
  if (b - a + 1 > MAXIMO_PAGINAS) {
    return `Puedes elegir hasta ${MAXIMO_PAGINAS} páginas a la vez.`;
  }
  return null;
};

export default function EnviarAlCatalogo({ libroId, onCerrar }) {
  const [desde, setDesde] = useState("");
  const [hasta, setHasta] = useState("");
  const [borrador, setBorrador] = useState(null); // { desde, hasta, aviso }
  const [texto, setTexto] = useState("");
  const [titulo, setTitulo] = useState("");
  const [tipoReto, setTipoReto] = useState("lectura");
  const [ocupado, setOcupado] = useState(false);
  const [error, setError] = useState(null);
  const [guardado, setGuardado] = useState(null);

  const palabras = contarPalabras(texto);
  const demasiadoLargo = pasaDelMaximo(tipoReto, texto);
  const seEscribe = tipoReto === "escritura";

  const sacarTexto = async (ev) => {
    ev.preventDefault();
    // si solo escribe la primera, se entiende una sola página
    const ultima = hasta || desde;
    const problema = errorDePaginas(desde, ultima);
    if (problema) {
      setError(problema);
      return;
    }
    setError(null);
    setGuardado(null);
    setOcupado(true);
    try {
      const r = await obtenerTextoLibro(libroId, Number(desde), Number(ultima));
      setBorrador({ desde: r.desde, hasta: r.hasta, aviso: r.aviso });
      setTexto(r.texto);
    } catch (e) {
      setError(e.message);
    } finally {
      setOcupado(false);
    }
  };

  const guardar = async (ev) => {
    ev.preventDefault();
    if (!titulo.trim()) {
      setError("Escribe un título.");
      return;
    }
    if (!texto.trim()) {
      setError("El texto no puede quedar vacío.");
      return;
    }
    if (texto.length > MAXIMO_TEXTO) {
      setError(`El texto no puede superar los ${MAXIMO_TEXTO} caracteres. Recórtalo.`);
      return;
    }
    if (demasiadoLargo) {
      setError(`El texto tiene ${palabras} palabras: el máximo es ${MAXIMO_PALABRAS}. Recórtalo.`);
      return;
    }
    setError(null);
    setOcupado(true);
    try {
      const fragmento = await guardarFragmento({
        libroId: Number(libroId),
        paginaDesde: borrador.desde,
        paginaHasta: borrador.hasta,
        titulo: titulo.trim(),
        texto: texto.trim(),
        tipoReto,
      });
      setGuardado(fragmento.titulo);
      setBorrador(null);
      setTexto("");
      setTitulo("");
    } catch (e) {
      setError(e.message);
    } finally {
      setOcupado(false);
    }
  };

  return (
    <section className="panel enviar-panel" aria-labelledby="titulo-enviar">
      <div className="d-flex justify-content-between align-items-start gap-2">
        <h2 id="titulo-enviar" className="h5 fw-bold">
          Enviar al catálogo
        </h2>
        <button type="button" className="btn-close" aria-label="Cerrar" onClick={onCerrar} />
      </div>

      {guardado && (
        <div className="alert alert-success" role="status">
          «{guardado}» quedó en tu catálogo. <Link to="/catalogo">Ver mi catálogo</Link>
        </div>
      )}
      {error && (
        <div className="alert alert-danger" role="alert">
          {error}
        </div>
      )}

      <form className="row g-2 align-items-end" onSubmit={sacarTexto} noValidate>
        <div className="col-6 col-md-3">
          <label htmlFor="pagina-desde" className="form-label fw-semibold">
            Desde la página
          </label>
          <input
            id="pagina-desde"
            type="number"
            min="1"
            className="form-control"
            value={desde}
            onChange={(ev) => setDesde(ev.target.value)}
          />
        </div>
        <div className="col-6 col-md-3">
          <label htmlFor="pagina-hasta" className="form-label fw-semibold">
            Hasta la página
          </label>
          <input
            id="pagina-hasta"
            type="number"
            min="1"
            className="form-control"
            placeholder="La misma"
            value={hasta}
            onChange={(ev) => setHasta(ev.target.value)}
          />
        </div>
        <div className="col-12 col-md-auto">
          <button type="submit" className="btn btn-outline-primary rounded-pill" disabled={ocupado}>
            {ocupado && !borrador ? "Sacando el texto…" : "Sacar el texto"}
          </button>
        </div>
        <div className="col-12 form-text">
          Usa el número que muestra el visor. Hasta {MAXIMO_PAGINAS} páginas.
        </div>
      </form>

      {borrador && (
        <form className="mt-3" onSubmit={guardar} noValidate>
          {borrador.aviso && <div className="alert alert-warning">{borrador.aviso}</div>}

          <label htmlFor="texto-fragmento" className="form-label fw-semibold">
            {seEscribe
              ? "Revisa el texto: deja lo que verá tu alumno para escribir"
              : "Revisa el texto: deja solo lo que leerá tu alumno"}
          </label>
          <textarea
            id="texto-fragmento"
            className="form-control"
            rows="9"
            value={texto}
            onChange={(ev) => setTexto(ev.target.value)}
          />
          <div className={`form-text ${demasiadoLargo ? "text-danger fw-semibold" : ""}`}>
            {seEscribe
              ? `${palabras} ${palabras === 1 ? "palabra" : "palabras"}`
              : `${palabras} de ${MAXIMO_PALABRAS} palabras`}
            {demasiadoLargo ? ": recorta el texto para poder guardarlo" : ""}
          </div>

          <div className="row g-2 mt-1">
            <div className="col-md-8">
              <label htmlFor="titulo-fragmento" className="form-label fw-semibold">
                Título
              </label>
              <input
                id="titulo-fragmento"
                className="form-control"
                maxLength="150"
                value={titulo}
                onChange={(ev) => setTitulo(ev.target.value)}
              />
            </div>
            <div className="col-md-4">
              <label htmlFor="tipo-fragmento" className="form-label fw-semibold">
                Tipo de reto
              </label>
              <select
                id="tipo-fragmento"
                className="form-select"
                value={tipoReto}
                onChange={(ev) => setTipoReto(ev.target.value)}
              >
                {TIPOS.map((t) => (
                  <option key={t.valor} value={t.valor}>
                    {t.texto}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <button type="submit" className="btn btn-primary rounded-pill mt-3" disabled={ocupado}>
            {ocupado ? "Guardando…" : "Guardar en mi catálogo"}
          </button>
        </form>
      )}
    </section>
  );
}
