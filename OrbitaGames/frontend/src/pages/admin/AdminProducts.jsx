import { useState } from "react";
import { useApp } from "../../context/AppContext.jsx";
import { catalogApi } from "../../api/catalogApi.js";
import { discountedPrice, formatPrice } from "../../data/storeActions.js";
import { Field } from "../../components/Ui.jsx";
import ProductImage from "../../components/ProductImage.jsx";
const emptyForm = {
  sku: "",
  name: "",
  category: "",
  description: "",
  priceTier: "MEDIUM",
  discount: 0,
  imageUrl: "/images/products/placeholder.svg",
  featured: false,
};
export default function AdminProducts() {
  const { data, performAdmin } = useApp();
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(emptyForm);
  const [search, setSearch] = useState("");
  const updateField = (fieldName, fieldValue) =>
    setForm((current) => ({ ...current, [fieldName]: fieldValue }));
  function reset() {
    setEditing(null);
    setForm({ ...emptyForm, category: data.categories[0] || "" });
  }
  function edit(product) {
    setEditing(product.id);
    setForm({ ...product });
  }
  async function submit(submitEvent) {
    submitEvent.preventDefault();
    const request = {
      ...form,
      category: form.category || data.categories[0],
      discount: Number(form.discount),
      priceTier: form.priceTier,
    };
    const saved = await performAdmin(
      () =>
        editing
          ? catalogApi.updateProduct(editing, request)
          : catalogApi.createProduct(request),
      "Producto guardado.",
    );
    if (saved) reset();
  }
  return (
    <>
      <h1>Productos</h1>
      <p className="text-secondary">
        CRUD persistente con niveles de precio centralizados. El inventario se
        gestiona por SKU y cantidad, sin copias numeradas.
      </p>
      <form className="panel" onSubmit={submit}>
        <h2 className="h5">{editing ? "Editar producto" : "Nuevo producto"}</h2>
        <div className="row g-3">
          <div className="col-12 col-md-6">
            <Field
              label="SKU"
              required
              value={form.sku}
              onChange={(value) => updateField("sku", value.toUpperCase())}
            />
          </div>
          <div className="col-12 col-md-6">
            <Field
              label="Nombre"
              required
              value={form.name}
              onChange={(value) => updateField("name", value)}
            />
          </div>
          <div className="col-12 col-md-6">
            <Field
              label="Categoría"
              as="select"
              required
              options={data.categories}
              value={form.category || data.categories[0] || ""}
              onChange={(value) => updateField("category", value)}
            />
          </div>
          <div className="col-12">
            <Field
              label="Descripción"
              required
              as="textarea"
              rows={2}
              value={form.description}
              onChange={(value) => updateField("description", value)}
            />
          </div>
          <div className="col-6 col-md-3">
            <Field
              label="Nivel de precio"
              as="select"
              required
              options={data.priceTiers.map((tier) => ({
                value: tier.code,
                label: `${tier.code} — ${formatPrice(tier.amount)}`,
              }))}
              value={form.priceTier}
              onChange={(value) => updateField("priceTier", value)}
            />
          </div>
          <div className="col-6 col-md-3">
            <Field
              label="Descuento %"
              type="number"
              min="0"
              max="99"
              value={form.discount}
              onChange={(value) => updateField("discount", value)}
            />
          </div>
          <div className="col-6 col-md-3">
            <Field
              label="Ruta de imagen"
              value={form.imageUrl || ""}
              onChange={(value) => updateField("imageUrl", value)}
            />
          </div>
        </div>
        <label className="form-check">
          <input
            className="form-check-input"
            type="checkbox"
            checked={Boolean(form.featured)}
            onChange={(changeEvent) =>
              updateField("featured", changeEvent.target.checked)
            }
          />
          <span className="form-check-label">Destacar en inicio</span>
        </label>
        <button className="btn btn-primary" type="submit">
          {editing ? "Guardar cambios" : "Agregar producto"}
        </button>
        {editing && (
          <button
            type="button"
            className="btn btn-outline-primary"
            onClick={reset}
          >
            Cancelar
          </button>
        )}
      </form>
      <div className="actions">
        <h2 className="h5">Inventario ({data.products.length})</h2>
        <input
          className="form-control"
          aria-label="Filtrar productos"
          placeholder="Buscar..."
          style={{ maxWidth: 260 }}
          value={search}
          onChange={(changeEvent) => setSearch(changeEvent.target.value)}
        />
      </div>
      <div className="table-responsive panel">
        <table className="table">
          <thead>
            <tr>
              <th>SKU / Producto</th>
              <th>Precio</th>
              <th>Stock disponible</th>
              <th>Acciones</th>
            </tr>
          </thead>
          <tbody>
            {data.products
              .filter((product) =>
                product.name.toLowerCase().includes(search.toLowerCase()),
              )
              .map((product) => (
                <tr key={product.id}>
                  <td>
                    <ProductImage product={product} className="product-thumb" />{" "}
                    <b>{product.name}</b>
                    <small className="text-secondary">
                      {product.sku} · {product.category} · {product.priceTier}
                    </small>
                  </td>
                  <td>{formatPrice(discountedPrice(product))}</td>
                  <td>
                    <span className={product.stock < 10 ? "text-warning" : ""}>
                      {product.stock}
                    </span>
                  </td>
                  <td>
                    <div className="actions">
                      <button
                        type="button"
                        className="btn btn-outline-primary btn-sm"
                        onClick={() => edit(product)}
                      >
                        Editar
                      </button>
                      <button
                        type="button"
                        className="btn btn-outline-danger btn-sm"
                        onClick={() => {
                          if (
                            window.confirm(
                              "¿Eliminar producto? El producto se ocultará del catálogo y conservará su historial.",
                            )
                          )
                            performAdmin(
                              () => catalogApi.deleteProduct(product.id),
                              "Producto eliminado.",
                            );
                        }}
                      >
                        Eliminar
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
          </tbody>
        </table>
      </div>
    </>
  );
}
