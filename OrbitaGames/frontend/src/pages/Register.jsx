import { Link } from "react-router-dom";
import { useApp } from "../context/AppContext.jsx";
import { SectionTitle } from "../components/Ui.jsx";
export default function Register() {
  const { register } = useApp();
  return (
    <div className="row">
      <div className="col-12 col-md-8 col-lg-5">
        <SectionTitle
          title="Crear cuenta"
          subtitle="Registro gestionado por Amazon Cognito."
        />
        <div className="panel">
          <button className="btn btn-primary" onClick={register}>
            Continuar a registro
          </button>
          <p className="text-secondary mt-3">
            El registro requiere tener habilitada la creación de cuentas en el
            User Pool de la tienda.
          </p>
          <Link to="/login">Ya tengo una cuenta</Link>
        </div>
      </div>
    </div>
  );
}
