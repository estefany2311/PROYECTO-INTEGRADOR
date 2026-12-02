import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, it, expect, vi, beforeEach } from "vitest";
import Login from "./Login";
import * as auth from "../auth";

vi.mock("../auth");

const campo = () => screen.getByLabelText("Contraseña", { selector: "input" });

beforeEach(() => vi.resetAllMocks());

describe("Pantalla de login", () => {
  it("muestra la marca Yalliq con la mascota", () => {
    render(<Login />);

    expect(screen.getByRole("heading", { name: "Bienvenido, docente" })).toBeInTheDocument();
    expect(screen.getByText("Yalliq")).toBeInTheDocument();
    expect(screen.getByRole("img", { name: /Koala/ })).toBeInTheDocument();
  });

  it("permite ver y volver a ocultar la contraseña", async () => {
    render(<Login />);
    expect(campo()).toHaveAttribute("type", "password");

    await userEvent.click(screen.getByRole("button", { name: "Mostrar contraseña" }));
    expect(campo()).toHaveAttribute("type", "text");

    await userEvent.click(screen.getByRole("button", { name: "Ocultar contraseña" }));
    expect(campo()).toHaveAttribute("type", "password");
  });

  it("no envía los campos vacíos", async () => {
    render(<Login />);
    await userEvent.click(screen.getByRole("button", { name: "Iniciar sesión" }));

    expect(screen.getByRole("alert")).toHaveTextContent("Escribe tu usuario y tu contraseña.");
    expect(auth.iniciarSesion).not.toHaveBeenCalled();
  });

  it("envía las credenciales y muestra el rechazo", async () => {
    auth.iniciarSesion.mockRejectedValue(new Error("Usuario o contraseña incorrectos"));
    render(<Login />);

    await userEvent.type(screen.getByLabelText("Usuario"), "  prueba ");
    await userEvent.type(campo(), "clave-de-prueba");
    await userEvent.click(screen.getByRole("button", { name: "Iniciar sesión" }));

    expect(auth.iniciarSesion).toHaveBeenCalledWith("prueba", "clave-de-prueba");
    expect(await screen.findByRole("alert")).toHaveTextContent("Usuario o contraseña incorrectos");
    expect(campo()).toHaveValue("");
  });
});
