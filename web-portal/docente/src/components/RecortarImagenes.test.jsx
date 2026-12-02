import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useState } from "react";
import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import RecortarImagenes from "./RecortarImagenes";
import * as api from "../api";

vi.mock("../api");

const alCambiar = vi.fn();

function Prueba({ iniciales = [] }) {
  const [imagenes, setImagenes] = useState(iniciales);
  return (
    <RecortarImagenes
      libroId="1"
      paginaInicial={18}
      imagenes={imagenes}
      onCambiar={(lista) => {
        alCambiar(lista);
        setImagenes(lista);
      }}
    />
  );
}

const imagen = (clave, pagina) => ({
  clave, pagina, x: 0, y: 0, ancho: 0.5, alto: 0.5, tamano: "mediana", blob: new Blob(["j"]),
});

// abre la hoja y le da un tamaño en pantalla de 500 x 800
const abrirHoja = async () => {
  await userEvent.click(screen.getByRole("button", { name: "Recortar imagen" }));
  await screen.findByRole("img", { name: "Hoja 18" });
  const lienzo = screen.getByTestId("lienzo-recorte");
  lienzo.getBoundingClientRect = () => ({ left: 100, top: 50, width: 500, height: 800 });
  return lienzo;
};

const arrastrar = (lienzo, desde, hasta) => {
  fireEvent.mouseDown(lienzo, { button: 0, clientX: desde[0], clientY: desde[1] });
  fireEvent.mouseMove(window, { clientX: hasta[0], clientY: hasta[1] });
  fireEvent.mouseUp(window, { clientX: hasta[0], clientY: hasta[1] });
};

beforeEach(() => {
  vi.resetAllMocks();
  URL.createObjectURL = vi.fn(() => "blob:imagen");
  URL.revokeObjectURL = vi.fn();
  api.obtenerHojaLibro.mockResolvedValue(new Blob(["hoja"]));
  api.obtenerRecorte.mockResolvedValue(new Blob(["recorte"]));
});

afterEach(() => {
  delete URL.createObjectURL;
  delete URL.revokeObjectURL;
});

describe("Recortar imágenes del libro", () => {
  it("marca con el mouse, muestra cómo queda y la agrega", async () => {
    render(<Prueba />);
    const lienzo = await abrirHoja();
    expect(api.obtenerHojaLibro).toHaveBeenCalledWith("1", 18);

    // arrastrando de abajo a la derecha hacia arriba a la izquierda
    arrastrar(lienzo, [350, 450], [150, 210]);

    const medidas = { x: 0.1, y: 0.2, ancho: 0.4, alto: 0.3 };
    expect(api.obtenerRecorte).toHaveBeenCalledWith("1", 18, medidas);
    await userEvent.click(await screen.findByRole("button", { name: "Usar esta imagen" }));

    expect(alCambiar).toHaveBeenLastCalledWith([
      expect.objectContaining({ pagina: 18, ...medidas, tamano: "mediana" }),
    ]);
    expect(screen.getByRole("img", { name: "Imagen 1, de la hoja 18" })).toBeInTheDocument();
    expect(screen.queryByTestId("lienzo-recorte")).not.toBeInTheDocument();
  });

  it("si el mouse se suelta fuera de la hoja, el recorte llega hasta el borde", async () => {
    render(<Prueba />);
    const lienzo = await abrirHoja();

    arrastrar(lienzo, [350, 450], [2000, 2000]);

    expect(api.obtenerRecorte).toHaveBeenCalledWith("1", 18, {
      x: 0.5, y: 0.5, ancho: 0.5, alto: 0.5,
    });
  });

  it("un clic sin arrastrar pide que marque el dibujo", async () => {
    render(<Prueba />);
    const lienzo = await abrirHoja();

    arrastrar(lienzo, [200, 200], [201, 201]);

    expect(screen.getByRole("alert")).toHaveTextContent("arrastra");
    expect(api.obtenerRecorte).not.toHaveBeenCalled();
  });

  it("permite ver otra hoja", async () => {
    render(<Prueba />);
    await abrirHoja();

    const numero = screen.getByLabelText("Hoja");
    await userEvent.clear(numero);
    await userEvent.type(numero, "19{Enter}");

    expect(api.obtenerHojaLibro).toHaveBeenLastCalledWith("1", 19);
    expect(await screen.findByRole("img", { name: "Hoja 19" })).toBeInTheDocument();
  });

  it("muestra el error del servidor", async () => {
    api.obtenerHojaLibro.mockRejectedValue(new Error("El libro tiene 82 páginas"));
    render(<Prueba />);

    await userEvent.click(screen.getByRole("button", { name: "Recortar imagen" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("82 páginas");
  });

  it("cambia el tamaño, el orden y quita imágenes", async () => {
    render(<Prueba iniciales={[imagen(1, 18), imagen(2, 19)]} />);

    await userEvent.selectOptions(screen.getByLabelText("Tamaño de la imagen 1"), "grande");
    expect(alCambiar.mock.lastCall[0][0].tamano).toBe("grande");

    await userEvent.click(screen.getByRole("button", { name: "Subir la imagen 2" }));
    expect(alCambiar.mock.lastCall[0].map((i) => i.pagina)).toEqual([19, 18]);

    await userEvent.click(screen.getByRole("button", { name: "Quitar la imagen 1" }));
    expect(alCambiar.mock.lastCall[0].map((i) => i.pagina)).toEqual([18]);
  });

  it("no deja pasar de 5 imágenes", async () => {
    render(<Prueba iniciales={[1, 2, 3, 4, 5].map((n) => imagen(n, n))} />);

    await userEvent.click(screen.getByRole("button", { name: "Recortar imagen" }));

    expect(screen.getByRole("alert")).toHaveTextContent("hasta 5 imágenes");
    expect(api.obtenerHojaLibro).not.toHaveBeenCalled();
  });
});
