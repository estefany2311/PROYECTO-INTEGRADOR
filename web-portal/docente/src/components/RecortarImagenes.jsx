import { useEffect, useRef, useState } from "react";
import { obtenerHojaLibro, obtenerRecorte } from "../api";
import ImagenDeBlob from "./ImagenDeBlob";
import { TAMANOS } from "../tamanosImagen";

// Biblioteca: el docente marca con el mouse un dibujo de la hoja del libro. Las
// imágenes salen junto con el texto que ve el alumno.
export const MAXIMO_IMAGENES = 5;
// igual que el backend: menos que esto suele ser un clic sin querer
const LADO_MINIMO = 0.02;

const entre0y1 = (n) => Math.min(1, Math.max(0, n));
const redondear = (n) => Math.round(n * 10000) / 10000;

// el rectángulo entre dos esquinas, en fracciones de la hoja
const rectangulo = (a, b) => ({
  x: redondear(Math.min(a.x, b.x)),
  y: redondear(Math.min(a.y, b.y)),
  ancho: redondear(Math.abs(b.x - a.x)),
  alto: redondear(Math.abs(b.y - a.y)),
});

const porcentaje = (n) => `${n * 100}%`;

export default function RecortarImagenes({ libroId, paginaInicial, imagenes, onCambiar }) {
  const [abierto, setAbierto] = useState(false);
  const [numero, setNumero] = useState(String(paginaInicial)); // lo que está escrito
  const [hoja, setHoja] = useState(null); // { pagina, blob }
  const [marca, setMarca] = useState(null);
  const [vista, setVista] = useState(null); // { pagina, medidas, blob }
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState(null);
  const lienzo = useRef(null);
  const soltarEventos = useRef(null);
  // si llega tarde la respuesta de un pedido anterior, se ignora
  const pedido = useRef(0);
  const siguienteClave = useRef(1);

  useEffect(() => () => soltarEventos.current?.(), []);

  const limpiarMarca = () => {
    setMarca(null);
    setVista(null);
  };

  const verHoja = async (valor) => {
    const pagina = Number(valor);
    if (!Number.isInteger(pagina) || pagina < 1) {
      setError("Escribe el número de la hoja.");
      return;
    }
    const mio = ++pedido.current;
    setError(null);
    limpiarMarca();
    setHoja(null);
    setCargando(true);
    try {
      const blob = await obtenerHojaLibro(libroId, pagina);
      if (mio === pedido.current) setHoja({ pagina, blob });
    } catch (e) {
      if (mio === pedido.current) setError(e.message);
    } finally {
      if (mio === pedido.current) setCargando(false);
    }
  };

  const abrir = () => {
    if (imagenes.length >= MAXIMO_IMAGENES) {
      setError(`Puedes poner hasta ${MAXIMO_IMAGENES} imágenes.`);
      return;
    }
    setAbierto(true);
    setNumero(String(paginaInicial));
    verHoja(paginaInicial);
  };

  const cerrar = () => {
    pedido.current++;
    setAbierto(false);
    setHoja(null);
    setCargando(false);
    setError(null);
    limpiarMarca();
  };

  const verRecorte = async (medidas, pagina) => {
    const mio = ++pedido.current;
    try {
      const blob = await obtenerRecorte(libroId, pagina, medidas);
      if (mio === pedido.current) setVista({ pagina, medidas, blob });
    } catch (e) {
      if (mio === pedido.current) setError(e.message);
    }
  };

  const empezarMarca = (ev) => {
    if (ev.button !== 0) return;
    ev.preventDefault();
    const caja = lienzo.current.getBoundingClientRect();
    if (!caja.width || !caja.height) return;
    const punto = (e) => ({
      x: entre0y1((e.clientX - caja.left) / caja.width),
      y: entre0y1((e.clientY - caja.top) / caja.height),
    });
    const inicio = punto(ev);
    const { pagina } = hoja;
    setError(null);
    setVista(null);
    pedido.current++;

    const mover = (e) => setMarca(rectangulo(inicio, punto(e)));
    const soltar = (e) => {
      soltarEventos.current?.();
      const medidas = rectangulo(inicio, punto(e));
      if (medidas.ancho < LADO_MINIMO || medidas.alto < LADO_MINIMO) {
        setMarca(null);
        setError("Mantén apretado el mouse y arrastra para encerrar el dibujo.");
        return;
      }
      setMarca(medidas);
      verRecorte(medidas, pagina);
    };
    // se escucha en toda la ventana: el mouse puede soltarse fuera de la hoja
    soltarEventos.current = () => {
      window.removeEventListener("mousemove", mover);
      window.removeEventListener("mouseup", soltar);
      soltarEventos.current = null;
    };
    window.addEventListener("mousemove", mover);
    window.addEventListener("mouseup", soltar);
  };

  const agregar = () => {
    onCambiar([
      ...imagenes,
      {
        clave: siguienteClave.current++,
        pagina: vista.pagina,
        ...vista.medidas,
        tamano: "mediana",
        blob: vista.blob,
      },
    ]);
    cerrar();
  };

  const cambiarTamano = (clave, tamano) =>
    onCambiar(imagenes.map((i) => (i.clave === clave ? { ...i, tamano } : i)));

  const subir = (posicion) => {
    const lista = [...imagenes];
    [lista[posicion - 1], lista[posicion]] = [lista[posicion], lista[posicion - 1]];
    onCambiar(lista);
  };

  const quitar = (clave) => {
    setError(null);
    onCambiar(imagenes.filter((i) => i.clave !== clave));
  };

  return (
    <fieldset className="mb-3">
      <legend className="form-label fw-semibold fs-6 mb-1">
        Imágenes <span className="text-secondary fw-normal">(opcional)</span>
      </legend>
      <div className="form-text mb-2">
        Recorta los dibujos del libro. Tu alumno los verá arriba del texto.
      </div>

      {imagenes.length > 0 && (
        <ol className="imagenes-lista">
          {imagenes.map((imagen, posicion) => (
            <li key={imagen.clave}>
              <ImagenDeBlob
                blob={imagen.blob}
                alt={`Imagen ${posicion + 1}, de la hoja ${imagen.pagina}`}
                className="imagen-miniatura"
              />
              <div className="d-flex flex-wrap align-items-center gap-2">
                <select
                  className="form-select form-select-sm w-auto"
                  aria-label={`Tamaño de la imagen ${posicion + 1}`}
                  value={imagen.tamano}
                  onChange={(ev) => cambiarTamano(imagen.clave, ev.target.value)}
                >
                  {TAMANOS.map((t) => (
                    <option key={t.valor} value={t.valor}>
                      {t.texto}
                    </option>
                  ))}
                </select>
                {posicion > 0 && (
                  <button
                    type="button"
                    className="btn btn-sm btn-outline-secondary rounded-pill"
                    aria-label={`Subir la imagen ${posicion + 1}`}
                    onClick={() => subir(posicion)}
                  >
                    <i className="bi bi-arrow-up" aria-hidden="true" />
                  </button>
                )}
                <button
                  type="button"
                  className="btn btn-sm btn-outline-secondary rounded-pill"
                  aria-label={`Quitar la imagen ${posicion + 1}`}
                  onClick={() => quitar(imagen.clave)}
                >
                  Quitar
                </button>
              </div>
            </li>
          ))}
        </ol>
      )}

      {error && (
        <div className="alert alert-danger py-2" role="alert">
          {error}
        </div>
      )}

      {!abierto ? (
        <button
          type="button"
          className="btn btn-sm btn-outline-primary rounded-pill"
          onClick={abrir}
        >
          <i className="bi bi-crop me-1" aria-hidden="true" />
          Recortar imagen
        </button>
      ) : (
        <div className="recortador">
          <div className="d-flex flex-wrap align-items-center gap-2 mb-2">
            <label htmlFor="pagina-recorte" className="fw-semibold small">
              Hoja
            </label>
            <input
              id="pagina-recorte"
              type="number"
              min="1"
              className="form-control form-control-sm recortador-pagina"
              value={numero}
              onChange={(ev) => setNumero(ev.target.value)}
              onKeyDown={(ev) => {
                // Enter no debe guardar el fragmento
                if (ev.key === "Enter") {
                  ev.preventDefault();
                  verHoja(numero);
                }
              }}
            />
            <button
              type="button"
              className="btn btn-sm btn-outline-secondary rounded-pill"
              onClick={() => verHoja(numero)}
            >
              Ver esa hoja
            </button>
            <button
              type="button"
              className="btn btn-sm btn-link text-secondary ms-auto"
              onClick={cerrar}
            >
              Cancelar el recorte
            </button>
          </div>

          {cargando && (
            <p className="text-secondary small" role="status">
              Preparando la hoja… La primera vez puede tardar alrededor de un minuto.
            </p>
          )}

          {/* la vista previa va al lado de la hoja para no tener que bajar */}
          <div className="recortador-cuerpo">
            {hoja && (
              <div>
                <p className="small mb-2">
                  Mantén apretado el mouse y arrastra para encerrar el dibujo.
                </p>
                <div
                  ref={lienzo}
                  className="recortador-lienzo"
                  data-testid="lienzo-recorte"
                  onMouseDown={empezarMarca}
                >
                  <ImagenDeBlob blob={hoja.blob} alt={`Hoja ${hoja.pagina}`} draggable={false} />
                  {marca && (
                    <div
                      className="recortador-marca"
                      style={{
                        left: porcentaje(marca.x),
                        top: porcentaje(marca.y),
                        width: porcentaje(marca.ancho),
                        height: porcentaje(marca.alto),
                      }}
                    />
                  )}
                </div>
              </div>
            )}

            {vista && (
              <div className="recortador-vista">
                <p className="fw-semibold small mb-1">Así queda el recorte:</p>
                <ImagenDeBlob blob={vista.blob} alt="Vista previa del recorte" />
                <div>
                  <button
                    type="button"
                    className="btn btn-sm btn-primary rounded-pill mt-2"
                    onClick={agregar}
                  >
                    Usar esta imagen
                  </button>
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </fieldset>
  );
}
