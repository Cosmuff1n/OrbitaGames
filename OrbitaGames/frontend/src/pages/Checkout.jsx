import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useApp } from "../context/AppContext.jsx";
import { cartItems, cartTotal, formatPrice } from "../data/storeActions.js";
import { Field, SectionTitle } from "../components/Ui.jsx";
/* Plantilla de campos iniciales para restablecer el formulario. */
const blank = {
  name: "",
  lastName: "",
  email: "",
  street: "",
  city: "",
  region: "Metropolitana",
  delivery: "Envío a domicilio",
  notes: "",
};
/* Formulario de compra controlado: reúne datos del cliente y registra una compra simulada. */
export default function Checkout() {
  const { data, checkout, session } = useApp();
  /* Función de React Router para enviar al usuario a otra ruta. */
  const navigate = useNavigate();
  /* Estado del formulario: cada campo tiene un valor controlado por React. */
  const [form, setForm] = useState(() => {
    // Partimos de los campos vacíos y completamos los datos disponibles.
    const initial = structuredClone(blank);
    initial.name = session?.name || "";
    initial.email = session?.email || "";
    return initial;
  });
  /* Permite simular un pago rechazado para probar ambas rutas del checkout. */
  const [failure, setFailure] = useState(false);
  const set = (fieldName, fieldValue) =>
    setForm((previous) => {
      // Copiamos el formulario anterior sin modificar directamente el estado.
      const updated = structuredClone(previous);
      updated[fieldName] = fieldValue;
      return updated;
    });
  /* Manejador del envío: cancela la recarga HTML, valida o ejecuta la operación y procesa el resultado. */
  const [submitting, setSubmitting] = useState(false);
  async function submit(submitEvent) {
    submitEvent.preventDefault();
    if (submitting) return;
    setSubmitting(true);
    try {
      const order = await checkout(form, failure);
      if (order) navigate(`/pedido/${order.id}`);
    } finally {
      setSubmitting(false);
    }
  }
  if (!data.cart.length)
    return (
      <div className="panel">
        Carrito vacío. <Link to="/productos">Ir a productos</Link>
      </div>
    );
  return (
    <>
      <SectionTitle
        title="Checkout"
        subtitle="Confirma tus datos para simular un pedido. No uses información real ni de tarjetas."
      />
      <div className="row g-4">
        <div className="col-12 col-lg-8">
          <form className="panel" onSubmit={submit}>
            <h2 className="h5">Datos del cliente</h2>
            <div className="row g-3">
              <div className="col-12 col-md-6">
                <Field
                  label="Nombre"
                  required
                  value={form.name}
                  onChange={(fieldValue) => set("name", fieldValue)}
                />
              </div>
              <div className="col-12 col-md-6">
                <Field
                  label="Apellido"
                  required
                  value={form.lastName}
                  onChange={(fieldValue) => set("lastName", fieldValue)}
                />
              </div>
              <div className="col-12">
                <Field
                  label="Correo electrónico"
                  type="email"
                  required
                  value={form.email}
                  onChange={(fieldValue) => set("email", fieldValue)}
                />
              </div>
            </div>
            <h2 className="h5">Dirección y entrega</h2>
            <div className="row g-3">
              <div className="col-12">
                <Field
                  label="Calle y número"
                  required
                  value={form.street}
                  onChange={(fieldValue) => set("street", fieldValue)}
                />
              </div>
              <div className="col-12 col-md-6">
                <Field
                  label="Región"
                  required
                  as="select"
                  options={["Metropolitana", "Valparaíso", "Biobío", "Otras"]}
                  value={form.region}
                  onChange={(fieldValue) => set("region", fieldValue)}
                />
              </div>
              <div className="col-12 col-md-6">
                <Field
                  label="Comuna"
                  required
                  value={form.city}
                  onChange={(fieldValue) => set("city", fieldValue)}
                />
              </div>
              <div className="col-12">
                <Field
                  label="Entrega"
                  required
                  as="select"
                  options={["Envío a domicilio", "Retiro en tienda"]}
                  value={form.delivery}
                  onChange={(fieldValue) => set("delivery", fieldValue)}
                />
              </div>
              <div className="col-12">
                <Field
                  label="Indicaciones (opcional)"
                  as="textarea"
                  rows="2"
                  value={form.notes}
                  onChange={(fieldValue) => set("notes", fieldValue)}
                />
              </div>
            </div>
            <label className="form-check">
              <input
                className="form-check-input"
                type="checkbox"
                checked={failure}
                onChange={(changeEvent) =>
                  setFailure(changeEvent.target.checked)
                }
              />
              <span className="form-check-label">
                Simular pago rechazado (para probar el flujo de error)
              </span>
            </label>
            <button
              className="btn btn-primary btn-lg"
              type="submit"
              disabled={submitting}
            >
              {submitting
                ? "Procesando..."
                : `Simular pago de ${formatPrice(cartTotal(data))}`}
            </button>
            <p className="text-secondary">
              No se solicitan datos bancarios. El pago es completamente
              simulado.
            </p>
          </form>
        </div>
        <div className="col-12 col-lg-4">
          <div className="panel">
            <h2 className="h5">Resumen del pedido</h2>
            {cartItems(data).map((itemListado) => (
              <div className="actions" key={itemListado.productId}>
                <span>
                  {itemListado.product.name} × {itemListado.quantity}
                </span>
                <b>
                  {formatPrice(
                    ((itemListado.product.price *
                      (100 - itemListado.product.discount)) /
                      100) *
                      itemListado.quantity,
                  )}
                </b>
              </div>
            ))}
            <div className="actions">
              <b>Total</b>
              <b>{formatPrice(cartTotal(data))}</b>
            </div>
          </div>
        </div>
      </div>
    </>
  );
}
