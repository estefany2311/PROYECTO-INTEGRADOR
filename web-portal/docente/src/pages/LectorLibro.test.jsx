import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import LectorLibro from "./LectorLibro";
import * as api from "../api";

vi.mock("../api");

const mostrar = () =>
  render(
    <MemoryRouter initialEntries={["/biblioteca/1"]}>
      <Routes>
        <Route path="/biblioteca/:libroId" element={<LectorLibro />} />
      </Routes>
    </MemoryRouter>
  );

beforeEach(() => {
  vi.resetAllMocks();
  URL.createObjectURL = vi.fn(() => "blob:libro");
  URL.revokeObjectURL = vi.fn();
  api.listarLibros.mockResolvedValue([{ id: 1, titulo: "Comunicación 1" }]);
});

afterEach(() => {
  delete URL.createObjectURL;
  delete URL.revokeObjectURL;
});

describe("Lector de un libro", () => {
  it("muestra el libro dentro del portal y libera la memoria al salir", async () => {
    api.obtenerPdfLibro.mockResolvedValue(new Blob(["%PDF-"]));
    const { unmount } = mostrar();

    const visor = await screen.findByTitle("Libro: Comunicación 1");
    expect(visor).toHaveAttribute("src", "blob:libro");
    expect(api.obtenerPdfLibro).toHaveBeenCalledWith("1");

    unmount();
    expect(URL.revokeObjectURL).toHaveBeenCalledWith("blob:libro");
  });

  it("avisa que la primera vez puede tardar", () => {
    api.obtenerPdfLibro.mockReturnValue(new Promise(() => {}));
    mostrar();

    expect(screen.getByText(/La primera vez puede tardar/)).toBeInTheDocument();
  });

  it("muestra el error y permite reintentar", async () => {
    api.obtenerPdfLibro
      .mockRejectedValueOnce(new Error("No se pudo traer el libro del Minedu"))
      .mockResolvedValueOnce(new Blob(["%PDF-"]));
    mostrar();

    expect(
      await screen.findByText("No se pudo traer el libro del Minedu")
    ).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "Reintentar" }));

    expect(await screen.findByTitle("Libro: Comunicación 1")).toBeInTheDocument();
  });
});
