import { useState } from "react";
import { useApp } from "../../context/AppContext.jsx";
import { usersApi } from "../../api/usersApi.js";
import { Field } from "../../components/Ui.jsx";
const blank = { cognitoSub: "", name: "", email: "" };
export default function AdminUsers() {
  const { data, performAdmin, refreshUsers } = useApp();
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(blank);
  const setField = (fieldName, fieldValue) =>
    setForm((current) => ({ ...current, [fieldName]: fieldValue }));
  function clear() {
    setEditing(null);
    setForm(blank);
  }
  async function submit(submitEvent) {
    submitEvent.preventDefault();
    const result = await performAdmin(
      () => (editing ? usersApi.update(editing, form) : usersApi.create(form)),
      "Perfil guardado.",
      refreshUsers,
    );
    if (result) clear();
  }
  return (
    <>
      <h1>Perfiles de miembros</h1>
      <p className="text-secondary">
        Se gestionan perfiles vinculados a Cognito. Las cuentas, contraseñas y
        grupos de acceso se gestionan en Cognito.
      </p>
      <form className="panel" onSubmit={submit}>
        <h2 className="h5">
          {editing ? "Editar perfil" : "Crear perfil vinculado"}
        </h2>
        <div className="row g-3">
          <div className="col-12 col-md-5">
            <Field
              label="Nombre"
              required
              value={form.name}
              onChange={(value) => setField("name", value)}
            />
          </div>
          <div className="col-12 col-md-5">
            <Field
              label="Correo"
              type="email"
              required
              value={form.email}
              onChange={(value) => setField("email", value)}
            />
          </div>
          <div className="col-12 col-md-2">
            <Field
              label="Cognito sub"
              required
              value={form.cognitoSub}
              onChange={(value) => setField("cognitoSub", value)}
            />
          </div>
        </div>
        <button className="btn btn-primary" type="submit">
          Guardar
        </button>
        {editing && (
          <button
            className="btn btn-outline-primary"
            onClick={clear}
            type="button"
          >
            Cancelar
          </button>
        )}
      </form>
      <div className="table-responsive panel">
        <table className="table">
          <thead>
            <tr>
              <th>Nombre</th>
              <th>Correo</th>
              <th>Identidad</th>
              <th>Acciones</th>
            </tr>
          </thead>
          <tbody>
            {data.users.map((userProfile) => (
              <tr key={userProfile.id}>
                <td>{userProfile.name}</td>
                <td>{userProfile.email}</td>
                <td>{userProfile.cognitoSub}</td>
                <td>
                  <button
                    className="btn btn-sm btn-outline-primary"
                    onClick={() => {
                      setEditing(userProfile.id);
                      setForm({
                        name: userProfile.name,
                        email: userProfile.email,
                        cognitoSub: userProfile.cognitoSub,
                      });
                    }}
                  >
                    Editar
                  </button>
                  <button
                    className="btn btn-sm btn-outline-danger"
                    onClick={() => {
                      if (
                        window.confirm(
                          "¿Eliminar este perfil de negocio? No elimina la cuenta Cognito.",
                        )
                      )
                        performAdmin(
                          () => usersApi.delete(userProfile.id),
                          "Perfil eliminado.",
                          refreshUsers,
                        );
                    }}
                  >
                    Eliminar
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}
