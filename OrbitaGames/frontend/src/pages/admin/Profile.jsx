import { useEffect, useState } from "react";
import { useApp } from "../../context/AppContext.jsx";
import { usersApi } from "../../api/usersApi.js";
export default function Profile() {
  const { session, performAdmin } = useApp();
  const [form, setForm] = useState({
    name: session?.name || "",
    email: session?.email || "",
  });
  useEffect(() => {
    setForm({ name: session?.name || "", email: session?.email || "" });
  }, [session?.sub]);
  return (
    <>
      <h1>Perfil</h1>
      <div className="panel">
        <h2 className="h4">{session?.name || "Invitado"}</h2>
        <p>Rol: {session?.role || "—"}</p>
        <label className="form-label">
          Nombre
          <input
            className="form-control"
            required
            value={form.name}
            onChange={(changeEvent) =>
              setForm((current) => ({
                ...current,
                name: changeEvent.target.value,
              }))
            }
          />
        </label>
        <label className="form-label">
          Correo
          <input
            type="email"
            className="form-control"
            required
            value={form.email}
            onChange={(changeEvent) =>
              setForm((current) => ({
                ...current,
                email: changeEvent.target.value,
              }))
            }
          />
        </label>
        <button
          className="btn btn-primary"
          onClick={() =>
            performAdmin(
              () => usersApi.updateMe(form),
              "Perfil actualizado.",
              null,
            )
          }
        >
          Guardar perfil
        </button>
        <p className="text-secondary">
          Los perfiles se guardan en SQLite; las contraseñas y roles de acceso
          pertenecen a Cognito.
        </p>
      </div>
    </>
  );
}
