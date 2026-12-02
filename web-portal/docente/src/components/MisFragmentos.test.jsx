import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { describe, it, expect, vi, beforeEach } from "vitest";
import MisFragmentos from "./MisFragmentos";
import * as api from "../api";

vi.mock("../api");

const FRAGMENTO = {
  id: 7, libroTitulo: "Comunicación 1", paginaDesde: 18, paginaHasta: 19,
  titulo: "Tarjetas", texto: "El sol brilla.", tipoReto: "lectura", grado: 1,
};

const mostrar = () =>
  render(
    <MemoryRouter>
      <MisFragmentos />
    </MemoryRouter>
  );

beforeEach(() => vi.resetAllMocks());

describe("Mis fragmentos", () => {
  it("muestra el libro, las páginas y el texto", async () => {
    api.listarFragmentos.mockResolvedValue([FRAGMENTO]);
    mostrar();

    expect(await screen.findByRole("article", { name: "Tarjetas" })).toBeInTheDocument();
    expect(screen.getByText("Comunicación 1 · páginas 18 a 19")).toBeInTheDocument();
    expect(screen.getByText("El sol brilla.")).toBeInTheDocument();
  });

  it("las imágenes se descargan al abrir el texto, con el tamaño elegido", async () => {
    URL.createObjectURL = vi.fn(() => "blob:imagen");
    URL.revokeObjectURL = vi.fn();
    api.listarFragmentos.mockResolvedValue([
      { ...FRAGMENTO, imagenes: [{ id: 3, orden: 1, tamano: "pequena" }] },
    ]);
    api.obtenerImagenFragmento.mockResolvedValue(new Blob(["jpg"]));
    mostrar();

    expect(await screen.findByText("1 imagen")).toBeInTheDocument();
    expect(api.obtenerImagenFragmento).not.toHaveBeenCalled();
    await userEvent.click(screen.getByText("Ver texto"));

    const imagen = await screen.findByRole("img", { name: "Imagen 1" });
    expect(api.obtenerImagenFragmento).toHaveBeenCalledWith(7, 3);
    expect(imagen).toHaveClass("imagen-pequena");
    expect(imagen).toHaveAttribute("src", "blob:imagen");
  });

  it("avisa cuando no hay ninguno", async () => {
    api.listarFragmentos.mockResolvedValue([]);
    mostrar();

    expect(await screen.findByText("Aún no has guardado ningún fragmento.")).toBeInTheDocument();
  });

  it("pide confirmación antes de eliminar", async () => {
    api.listarFragmentos.mockResolvedValue([FRAGMENTO]);
    api.eliminarFragmento.mockResolvedValue(null);
    mostrar();

    await userEvent.click(await screen.findByRole("button", { name: "Eliminar Tarjetas" }));
    expect(api.eliminarFragmento).not.toHaveBeenCalled();
    await userEvent.click(screen.getByRole("button", { name: "Sí, eliminar" }));

    expect(api.eliminarFragmento).toHaveBeenCalledWith(7);
    expect(await screen.findByText("Aún no has guardado ningún fragmento.")).toBeInTheDocument();
  });

  it("muestra el error al cargar", async () => {
    api.listarFragmentos.mockRejectedValue(new Error("No se pudo cargar"));
    mostrar();

    expect(await screen.findByText("No se pudo cargar")).toBeInTheDocument();
  });
});
