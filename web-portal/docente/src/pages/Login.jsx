import { useState } from "react";
import { iniciarSesion } from "../auth";
import Koala from "../components/Koala";

// Login docente: usa las cuentas que crea el administrador. Al entrar, App
// detecta la sesión y muestra el portal.
export default function Login() {
  const [usuario, setUsuario] = useState("");
  const [contrasena, setContrasena] = useState("");
  const [verContrasena, setVerContrasena] = useState(false);
  const [error, setError] = useState(null);
  const [enviando, setEnviando] = useState(false);

  const entrar = async (ev) => {
    ev.preventDefault();
    if (!usuario.trim() || !contrasena) {
      setError("Escribe tu usuario y tu contraseña.");
      return;
    }

    setError(null);
    setEnviando(true);
    try {
      await iniciarSesion(usuario.trim(), contrasena);
    } catch (e) {
      setError(e.message);
      setContrasena("");
      setEnviando(false);
    }
  };

  return (
    <div className="login-pagina">
      <main className="login-cuadro">
        {/* lado de la marca: la mascota y el nombre */}
        <section className="login-marca" aria-label="Yalliq, portal docente">
          <div className="login-halo">
            <div>
              <Koala size={230} className="login-koala" />
            </div>
          </div>
          <p className="login-nombre">
            Yalliq
            <small>Portal docente</small>
          </p>
        </section>

        <section className="login-lado-form">
          <form className="login-form" onSubmit={entrar} noValidate>
            <h1>Bienvenido, docente</h1>

            {error && (
              <div className="alert alert-danger" role="alert">
                {error}
              </div>
            )}

            <label htmlFor="login-usuario" className="form-label">
              Usuario
            </label>
            <div className="login-campo">
              <i className="bi bi-person" aria-hidden="true" />
              <input
                id="login-usuario"
                placeholder="Tu usuario"
                autoComplete="username"
                autoCapitalize="none"
                value={usuario}
                onChange={(ev) => setUsuario(ev.target.value)}
              />
            </div>

            <label htmlFor="login-contrasena" className="form-label">
              Contraseña
            </label>
            <div className="login-campo">
              <i className="bi bi-lock" aria-hidden="true" />
              <input
                id="login-contrasena"
                type={verContrasena ? "text" : "password"}
                placeholder="Tu contraseña"
                autoComplete="current-password"
                value={contrasena}
                onChange={(ev) => setContrasena(ev.target.value)}
              />
              <button
                type="button"
                className="login-ojo"
                onClick={() => setVerContrasena((ver) => !ver)}
                aria-label={verContrasena ? "Ocultar contraseña" : "Mostrar contraseña"}
              >
                <i
                  className={`bi ${verContrasena ? "bi-eye-slash" : "bi-eye"}`}
                  aria-hidden="true"
                />
              </button>
            </div>

            <button type="submit" className="login-boton" disabled={enviando}>
              {enviando ? "Ingresando…" : "Iniciar sesión"}
            </button>
          </form>
        </section>
      </main>
    </div>
  );
}
