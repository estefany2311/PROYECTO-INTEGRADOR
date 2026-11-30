import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, it, expect, vi, beforeEach } from "vitest";
import AsignarFragmento from "./AsignarFragmento";
import { contarPalabras } from "../palabras";
import * as api from "../api";
import { seleccionarAula } from "../aulaSeleccionada";

vi.mock("../api");

const abrir = () => {
  const onAsignado = vi.fn();
  render(
    <AsignarFragmento
      fragmento={{ id: 30, titulo: "Tarjetas" }}
      onCerrar={vi.fn()}
      onAsignado={onAsignado}
    />
  );
  return { onAsignado };
};

const asignar = () => userEvent.click(screen.getByRole("button", { name: "Asignar tarea" }));

beforeEach(() => {
  vi.resetAllMocks();
  seleccionarAula(null);
  api.listarAulas.mockResolvedValue([
    { id: 10, nombre: "Aula Rural", grados: [{ id: 1, nombre: "1.º" }, { id: 2, nombre: "2.º" }] },
  ]);
  api.listarEstudiantes.mockResolvedValue([
    { id: 5, nombres: "Ana", apellidos: "Quispe", gradoNombre: "1.º", activo: true },
    { id: 6, nombres: "Luis", apellidos: "Mamani", gradoNombre: "2.º", activo: false },
  ]);
  api.listarGrupos.mockResolvedValue([{ id: 3, nombre: "Refuerzo" }]);
  api.asignarFragmento.mockResolvedValue({ asignados: 1, yaLoTenian: 0 });
});

describe("Asignar un fragmento", () => {
  it("asigna a un alumno activo con fecha límite", async () => {
    const { onAsignado } = abrir();
    await screen.findByRole("option", { name: /Ana Quispe/ });
    expect(screen.queryByRole("option", { name: /Luis Mamani/ })).not.toBeInTheDocument();

    await userEvent.selectOptions(screen.getByLabelText("Un alumno", { selector: "select" }), "5");
    await userEvent.type(screen.getByLabelText(/Fecha límite/), "2099-12-31");
    await asignar();

    expect(api.asignarFragmento).toHaveBeenCalledWith("10", 30, {
      estudianteId: 5,
      fechaLimite: "2099-12-31",
    });
    expect(onAsignado).toHaveBeenCalledWith("«Tarjetas»: Tarea asignada a 1 alumno.");
  });

  it.each([
    ["Un grupo", "3", { grupoId: 3 }],
    ["Un grado", "2", { gradoId: 2 }],
  ])("asigna a %s", async (opcion, valor, esperado) => {
    abrir();
    await screen.findByRole("option", { name: /Ana Quispe/ });

    await userEvent.click(screen.getByRole("radio", { name: opcion }));
    await userEvent.selectOptions(screen.getByLabelText(opcion, { selector: "select" }), valor);
    await asignar();

    expect(api.asignarFragmento).toHaveBeenCalledWith("10", 30, esperado);
  });

  it("explica por qué la lista de alumnos está vacía", async () => {
    api.listarEstudiantes.mockResolvedValue([
      { id: 6, nombres: "Luis", apellidos: "Mamani", gradoNombre: "2.º", activo: false },
    ]);
    abrir();

    expect(await screen.findByText(/no tiene alumnos activos/)).toBeInTheDocument();
  });

  it("exige elegir a quién", async () => {
    abrir();
    await screen.findByRole("option", { name: /Ana Quispe/ });
    await asignar();

    expect(screen.getByText("Elige quién recibirá la tarea.")).toBeInTheDocument();
    expect(api.asignarFragmento).not.toHaveBeenCalled();
  });

  it("muestra el error del servidor", async () => {
    api.asignarFragmento.mockRejectedValue(new Error("El grupo no tiene alumnos activos"));
    abrir();
    await screen.findByRole("option", { name: /Ana Quispe/ });
    await userEvent.selectOptions(screen.getByLabelText("Un alumno", { selector: "select" }), "5");
    await asignar();

    expect(await screen.findByText("El grupo no tiene alumnos activos")).toBeInTheDocument();
  });

  it("cuenta las palabras sin los signos sueltos", () => {
    expect(contarPalabras("¡Hola, mundo ! 5 ñandúes")).toBe(4);
    expect(contarPalabras("")).toBe(0);
  });
});
