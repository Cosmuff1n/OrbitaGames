import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { useApp } from "../context/AppContext.jsx";
export default function AuthCallback() {
  const { finishLogin } = useApp();
  const navigate = useNavigate();
  const [errorMessage, setErrorMessage] = useState("");
  useEffect(() => {
    let active = true;
    finishLogin()
      .then((session) => {
        if (!active) return;
        if (!session)
          throw new Error("El usuario no pertenece a MEMBER o ADMIN.");
        navigate(session.role === "admin" ? "/admin" : "/", { replace: true });
      })
      .catch((caughtException) => {
        if (active) setErrorMessage(caughtException.message);
      });
    return () => {
      active = false;
    };
  }, []);
  return (
    <div className="panel" role="status">
      {errorMessage || "Completando inicio de sesión seguro..."}
    </div>
  );
}
