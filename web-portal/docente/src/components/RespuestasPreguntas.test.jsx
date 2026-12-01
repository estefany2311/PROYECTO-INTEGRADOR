import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import RespuestasPreguntas from "./RespuestasPreguntas";
import * as api from "../api";

vi.mock("../api");

const DATOS = {
  asignacionId: 40,
  titulo: "El conejo",
  alumno: "Ana Quispe",
  fechaLimite: "2026-12-01",
  abierta: true,
  motivoCierre: "",
  preguntas: [
    { preguntaId: 1, orden: 1, enunciado: "¿Cómo se llama?", tipoRespuesta: "texto", respuestaTexto: "Copito", tieneAudio: false },
    { preguntaId: 2, orden: 2, enunciado: "¿Dónde salta?", tipoRespuesta: "audio", respuestaTexto: null, tieneAudio: true },
    { preguntaId: 3, orden: 3, enunciado: "¿Qué come?", tipoRespuesta: "texto", respuestaTexto: null, tieneAudio: false },
  ],
  nota: null,
  comentario: null,
};

const mostrar = () => {
  const onCalificada = vi.fn();
  render(
    <RespuestasPreguntas aulaId="10" asignacionId={40} onCerrar={vi.fn()} onCalificada={onCalificada} />
  );
  return { onCalificada };
};

beforeEach(() => {
  vi.resetAllMocks();
  URL.createObjectURL = vi.fn(() => "blob:audio");
  URL.revokeObjectURL = vi.fn();
  api.obtenerRespuestas.mockResolvedValue(DATOS);
});

afterEach(() => {
  delete URL.createObjectURL;
  delete URL.revokeObjectURL;
});

describe("Respuestas a las preguntas", () => {
  it("muestra lo escrito, el audio y lo que falta responder", async () => {
    mostrar();

    expect(await screen.findByText("Copito")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Escuchar respuesta" })).toBeInTheDocument();
    expect(screen.getByText("Sin respuesta (escrito).")).toBeInTheDocument();
    expect(screen.getByText(/Todavía puede responder/)).toBeInTheDocument();
  });

  it("descarga el audio con la sesión y lo reproduce", async () => {
    api.descargarAudioRespuesta.mockResolvedValue(new Blob(["RIFF"]));
    mostrar();

    await userEvent.click(await screen.findByRole("button", { name: "Escuchar respuesta" }));

    expect(api.descargarAudioRespuesta).toHaveBeenCalledWith("10", 40, 2);
    expect(document.querySelector("audio")).toHaveAttribute("src", "blob:audio");
  });

  it.each(["", "21", "-1", "15.5"])("no acepta la nota «%s»", async (valor) => {
    mostrar();
    const nota = await screen.findByLabelText("Nota (0 a 20)");
    if (valor) await userEvent.type(nota, valor);

    await userEvent.click(screen.getByRole("button", { name: "Guardar nota" }));

    expect(screen.getByText("Escribe una nota entera de 0 a 20.")).toBeInTheDocument();
    expect(api.calificarPreguntas).not.toHaveBeenCalled();
  });

  it("guarda la nota con el comentario", async () => {
    api.calificarPreguntas.mockResolvedValue({ ...DATOS, nota: 18, abierta: false });
    const { onCalificada } = mostrar();

    await userEvent.type(await screen.findByLabelText("Nota (0 a 20)"), "18");
    await userEvent.type(screen.getByLabelText(/Comentario/), "  Muy bien ");
    await userEvent.click(screen.getByRole("button", { name: "Guardar nota" }));

    expect(api.calificarPreguntas).toHaveBeenCalledWith("10", 40, {
      nota: 18,
      comentario: "Muy bien",
    });
    expect(await screen.findByRole("status")).toHaveTextContent("Nota guardada: 18/20");
    expect(onCalificada).toHaveBeenCalled();
  });
});
