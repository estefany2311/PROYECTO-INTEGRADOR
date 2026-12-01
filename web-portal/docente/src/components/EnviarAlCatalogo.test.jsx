import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { describe, it, expect, vi, beforeEach } from "vitest";
import EnviarAlCatalogo from "./EnviarAlCatalogo";
import * as api from "../api";

vi.mock("../api");

const mostrar = () => {
  const onCerrar = vi.fn();
  render(
    <MemoryRouter>
      <EnviarAlCatalogo libroId="1" onCerrar={onCerrar} />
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
    expect(screen.getByText(/3 de 100 palabras/)).toBeInTheDocument();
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

  it("en lectura no deja guardar más de 100 palabras", async () => {
    api.obtenerTextoLibro.mockResolvedValue({
      desde: 18, hasta: 18, totalPaginas: 82, texto: "sol ".repeat(101), aviso: "",
    });
    mostrar();
    await sacar("18");

    await userEvent.type(await screen.findByLabelText("Título"), "Largo");
    await userEvent.click(screen.getByRole("button", { name: "Guardar en mi catálogo" }));

    expect(screen.getByText("El texto tiene 101 palabras: el máximo es 100. Recórtalo.")).toBeInTheDocument();
    expect(api.guardarFragmento).not.toHaveBeenCalled();
  });

  it("en escritura permite un texto más largo", async () => {
    api.obtenerTextoLibro.mockResolvedValue({
      desde: 18, hasta: 18, totalPaginas: 82, texto: "sol ".repeat(101), aviso: "",
    });
    api.guardarFragmento.mockResolvedValue({ id: 2, titulo: "Escribe" });
    mostrar();
    await sacar("18");

    await userEvent.selectOptions(await screen.findByLabelText("Tipo de reto"), "escritura");
    await userEvent.type(screen.getByLabelText("Título"), "Escribe");
    await userEvent.click(screen.getByRole("button", { name: "Guardar en mi catálogo" }));

    expect(api.guardarFragmento).toHaveBeenCalledWith(
      expect.objectContaining({ tipoReto: "escritura" })
    );
    expect(await screen.findByRole("status")).toHaveTextContent("Escribe");
  });

  it("convierte lo seleccionado en una pregunta y la quita del texto", async () => {
    api.obtenerTextoLibro.mockResolvedValue({
      desde: 8, hasta: 8, totalPaginas: 82, texto: "Mi conejo salta.\n¿Cómo se llama?", aviso: "",
    });
    api.guardarFragmento.mockResolvedValue({ id: 3, titulo: "Conejo" });
    mostrar();
    await sacar("8");
    const texto = await screen.findByLabelText(/Revisa el texto/);

    texto.setSelectionRange(texto.value.indexOf("¿"), texto.value.length);
    await userEvent.click(screen.getByRole("button", { name: "Convertir en pregunta" }));

    expect(texto).toHaveValue("Mi conejo salta.");
    expect(screen.getByLabelText("Pregunta 1")).toHaveValue("¿Cómo se llama?");

    await userEvent.selectOptions(screen.getByLabelText("Cómo responde la pregunta 1"), "audio");
    await userEvent.type(screen.getByLabelText("Título"), "Conejo");
    await userEvent.click(screen.getByRole("button", { name: "Guardar en mi catálogo" }));

    expect(api.guardarFragmento).toHaveBeenCalledWith(
      expect.objectContaining({
        texto: "Mi conejo salta.",
        preguntas: [{ enunciado: "¿Cómo se llama?", tipoRespuesta: "audio" }],
      })
    );
  });

  it("pide seleccionar antes de convertir y no guarda preguntas vacías", async () => {
    mostrar();
    await sacar("18");
    await screen.findByLabelText(/Revisa el texto/).then((t) => t.setSelectionRange(0, 0));

    await userEvent.click(screen.getByRole("button", { name: "Convertir en pregunta" }));
    expect(screen.getByText(/Primero selecciona con el mouse/)).toBeInTheDocument();

    await userEvent.click(screen.getByRole("button", { name: "Agregar pregunta" }));
    await userEvent.type(screen.getByLabelText("Título"), "T");
    await userEvent.click(screen.getByRole("button", { name: "Guardar en mi catálogo" }));
    expect(screen.getByText(/Hay una pregunta vacía/)).toBeInTheDocument();
    expect(api.guardarFragmento).not.toHaveBeenCalled();

    await userEvent.click(screen.getByRole("button", { name: "Quitar la pregunta 1" }));
    expect(screen.queryByLabelText("Pregunta 1")).not.toBeInTheDocument();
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
