import { useState } from "react";
import { useApp } from "../../context/AppContext.jsx";
import { catalogApi } from "../../api/catalogApi.js";
export default function AdminCategories() {
  const { data, performAdmin } = useApp();
  const [name, setName] = useState("");
  const [editing, setEditing] = useState(null);
  async function submit(submitEvent) {
    submitEvent.preventDefault();
    const saved = await performAdmin(
      () =>
        editing
          ? catalogApi.updateCategory(editing.id, name)
          : catalogApi.createCategory(name),
      "Categoría guardada.",
    );
    if (saved) {
      setName("");
      setEditing(null);
    }
  }
  return (
    <>
      <h1>Categorías</h1>
      <p className="text-secondary">
        Las categorías se gestionan en SQLite y los productos mantienen su
        relación.
      </p>
      <form onSubmit={submit} className="panel">
        <label className="form-label">
          {editing ? "Editar categoría" : "Nueva categoría"}
          <input
            className="form-control"
            required
            value={name}
            onChange={(changeEvent) => setName(changeEvent.target.value)}
          />
        </label>
        <button className="btn btn-primary" type="submit">
          {editing ? "Guardar" : "Agregar"}
        </button>
        {editing && (
          <button
            className="btn btn-outline-primary"
            type="button"
            onClick={() => {
              setEditing(null);
              setName("");
            }}
          >
            Cancelar
          </button>
        )}
      </form>
      <div className="row g-3">
        {data.categoryRecords?.map((category) => (
          <div key={category.id} className="col-12 col-md-6">
            <div className="actions panel">
              <div>
                <b>{category.name}</b>
                <small className="text-secondary">
                  {
                    data.products.filter(
                      (product) => product.category === category.name,
                    ).length
                  }{" "}
                  productos
                </small>
              </div>
              <div className="actions">
                <button
                  className="btn btn-sm btn-outline-primary"
                  onClick={() => {
                    setEditing(category);
                    setName(category.name);
                  }}
                >
                  Editar
                </button>
                <button
                  className="btn btn-sm btn-outline-danger"
                  onClick={() => {
                    if (window.confirm("¿Eliminar categoría?"))
                      performAdmin(
                        () => catalogApi.deleteCategory(category.id),
                        "Categoría eliminada.",
                      );
                  }}
                >
                  Eliminar
                </button>
              </div>
            </div>
          </div>
        ))}
      </div>
    </>
  );
}
