import { fireEvent, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { describe, it, expect, vi, beforeEach } from "vitest";
import EnviarAlCatalogo from "./EnviarAlCatalogo";
import * as api from "../api";

vi.mock("../api");

const mostrar = (grado) => {
  const onCerrar = vi.fn();
  render(
    <MemoryRouter>
      <EnviarAlCatalogo libroId="1" grado={grado} onCerrar={onCerrar} />
    </MemoryRouter>
  );
  return { onCerrar };
};

const sacar = async (desde, hasta) => {
  if (desde) await userEvent.type(screen.getByLabelText("Desde la página"), desde);
  if (hasta) await userEvent.type(screen.getByLabelText("Hasta la página"), hasta);
  await userEvent.click(screen.getByRole("button", { name: "Sacar el texto" }));
};

beforeEach(() => {
  vi.resetAllMocks();
  api.obtenerTextoLibro.mockResolvedValue({
    desde: 18, hasta: 18, totalPaginas: 82, texto: "El sol brilla.", aviso: "",
  });
});

describe("Enviar páginas al catálogo", () => {
  it("con solo la primera página saca una sola", async () => {
    mostrar();
    await sacar("18");

    expect(api.obtenerTextoLibro).toHaveBeenCalledWith("1", 18, 18);
    expect(await screen.findByLabelText(/Revisa el texto/)).toHaveValue("El sol brilla.");
    expect(screen.getByText(/3 palabras/)).toBeInTheDocument();
  });

  it.each([
    ["", "", "Escribe los números de página."],
    ["5", "4", "La última página no puede ser menor que la primera."],
    ["1", "11", "Puedes elegir hasta 10 páginas a la vez."],
  ])("no pide el texto con un rango inválido (%s a %s)", async (desde, hasta, mensaje) => {
    mostrar();
    await sacar(desde, hasta);

    expect(screen.getByText(mensaje)).toBeInTheDocument();
    expect(api.obtenerTextoLibro).not.toHaveBeenCalled();
  });

  it("guarda el texto corregido por el docente", async () => {
    api.guardarFragmento.mockResolvedValue({ id: 1, titulo: "Tarjetas" });
    mostrar();
    await sacar("18");

    const texto = await screen.findByLabelText(/Revisa el texto/);
    await userEvent.clear(texto);
    await userEvent.type(texto, "El sol brilla mucho.");
    await userEvent.type(screen.getByLabelText("Título"), "Tarjetas");
    await userEvent.selectOptions(screen.getByLabelText("Tipo de reto"), "oralidad");
    await userEvent.click(screen.getByRole("button", { name: "Guardar en mi catálogo" }));

    expect(api.guardarFragmento).toHaveBeenCalledWith({
      libroId: 1, paginaDesde: 18, paginaHasta: 18,
      titulo: "Tarjetas", texto: "El sol brilla mucho.", tipoReto: "oralidad",
    });
    expect(await screen.findByRole("status")).toHaveTextContent("Tarjetas");
    expect(screen.getByRole("link", { name: "Ver mi catálogo" })).toHaveAttribute("href", "/catalogo");
  });

  it("avisa si pasa de lo recomendado para el grado, pero deja guardar", async () => {
    api.obtenerTextoLibro.mockResolvedValue({
      desde: 18, hasta: 18, totalPaginas: 82, texto: "sol ".repeat(301), aviso: "",
    });
    api.guardarFragmento.mockResolvedValue({ id: 2, titulo: "Largo" });
    mostrar(3);
    await sacar("18");

    expect(
      await screen.findByText(/recomendado\s+para 3\.º grado \(300 palabras\)/)
    ).toBeInTheDocument();
    await userEvent.type(screen.getByLabelText("Título"), "Largo");
    await userEvent.click(screen.getByRole("button", { name: "Guardar en mi catálogo" }));

    expect(api.guardarFragmento).toHaveBeenCalled();
    expect(await screen.findByRole("status")).toHaveTextContent("Largo");
  });

  it("no avisa con 101 palabras en 3.º ni al escribir un texto largo", async () => {
    api.obtenerTextoLibro.mockResolvedValue({
      desde: 18, hasta: 18, totalPaginas: 82, texto: "sol ".repeat(101), aviso: "",
    });
    mostrar(3);
    await sacar("18");

    await screen.findByLabelText(/Revisa el texto/);
    expect(screen.queryByText(/recomendado/)).not.toBeInTheDocument();
    await userEvent.selectOptions(screen.getByLabelText("Tipo de reto"), "escritura");
    expect(screen.queryByText(/recomendado/)).not.toBeInTheDocument();
  });

  it("guarda las imágenes recortadas junto con el texto", async () => {
    URL.createObjectURL = vi.fn(() => "blob:imagen");
    URL.revokeObjectURL = vi.fn();
    api.obtenerHojaLibro.mockResolvedValue(new Blob(["hoja"]));
    api.obtenerRecorte.mockResolvedValue(new Blob(["recorte"]));
    api.guardarFragmento.mockResolvedValue({ id: 3, titulo: "Tarjetas" });
    mostrar();
    await sacar("18");

    await userEvent.click(await screen.findByRole("button", { name: "Recortar imagen" }));
    await screen.findByRole("img", { name: "Hoja 18" });
    const lienzo = screen.getByTestId("lienzo-recorte");
    lienzo.getBoundingClientRect = () => ({ left: 0, top: 0, width: 100, height: 100 });
    fireEvent.mouseDown(lienzo, { button: 0, clientX: 10, clientY: 20 });
    fireEvent.mouseUp(window, { clientX: 60, clientY: 80 });
    await userEvent.click(await screen.findByRole("button", { name: "Usar esta imagen" }));
    await userEvent.type(screen.getByLabelText("Título"), "Tarjetas");
    await userEvent.click(screen.getByRole("button", { name: "Guardar en mi catálogo" }));

    expect(api.guardarFragmento).toHaveBeenCalledWith(
      expect.objectContaining({
        imagenes: [{ pagina: 18, x: 0.1, y: 0.2, ancho: 0.5, alto: 0.6, tamano: "mediana" }],
      })
    );
  });

  it("exige un título antes de guardar", async () => {
    mostrar();
    await sacar("18");

    await userEvent.click(await screen.findByRole("button", { name: "Guardar en mi catálogo" }));

    expect(screen.getByText("Escribe un título.")).toBeInTheDocument();
    expect(api.guardarFragmento).not.toHaveBeenCalled();
  });

  it("si la página no tiene texto muestra el aviso para escribirlo", async () => {
    api.obtenerTextoLibro.mockResolvedValue({
      desde: 2, hasta: 2, totalPaginas: 82, texto: "", aviso: "Estas páginas no tienen texto",
    });
    mostrar();
    await sacar("2");

    expect(await screen.findByText("Estas páginas no tienen texto")).toBeInTheDocument();
  });

  it("muestra el error del servidor y se puede cerrar", async () => {
    api.obtenerTextoLibro.mockRejectedValue(new Error("El libro tiene 82 páginas"));
    const { onCerrar } = mostrar();
    await sacar("90");

    expect(await screen.findByText("El libro tiene 82 páginas")).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "Cerrar" }));
    expect(onCerrar).toHaveBeenCalled();
  });
});
