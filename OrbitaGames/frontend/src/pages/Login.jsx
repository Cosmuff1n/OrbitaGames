import { Link } from "react-router-dom";
import { useApp } from "../context/AppContext.jsx";
import { SectionTitle } from "../components/Ui.jsx";
export default function Login() {
  const { login, session } = useApp();
  return (
    <div className="row">
      <div className="col-12 col-md-8 col-lg-5">
        <SectionTitle
          title="Iniciar sesión"
          subtitle="Inicio de sesión seguro mediante Amazon Cognito."
        />
        <div className="panel">
          {session ? (
            <p>Sesión iniciada como {session.name}.</p>
          ) : (
            <button className="btn btn-primary" onClick={login}>
              Ingresar con Cognito
            </button>
          )}
          <p className="text-secondary mt-3">
            La contraseña se introduce únicamente en Cognito, no en este sitio.
          </p>
          <Link to="/registro">Crear cuenta</Link>
        </div>
      </div>
    </div>
  );
}
