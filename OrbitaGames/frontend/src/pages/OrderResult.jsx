import { Link, useParams } from "react-router-dom";
import { useApp } from "../context/AppContext.jsx";
import { formatPrice } from "../data/storeActions.js";
export default function OrderResult() {
  const { id: orderId } = useParams();
  const { data } = useApp();
  const order = data.orders.find(
    (candidate) => candidate.id === Number(orderId),
  );
  if (!order)
    return (
      <div className="panel">
        No se encontró este resultado en la sesión actual.{" "}
        <Link to="/">Inicio</Link>
      </div>
    );
  const confirmed = order.status === "pagado";
  const pending = order.status === "pendiente";
  return (
    <div className="row">
      <div className="col-12 col-lg-8">
        <div className="panel">
          <span>{confirmed ? "✅" : "⚠️"}</span>
          <h1>
            {confirmed
              ? "¡Compra realizada!"
              : pending
                ? "Compra en verificación"
                : "No se pudo realizar el pago"}
          </h1>
          <p className="text-secondary">
            {pending
              ? "El sistema está verificando el resultado. No vuelvas a comprar con otra clave."
              : confirmed
                ? "Pedido simulado registrado correctamente."
                : "La compra fue rechazada. Revisa el carrito para reintentar."}
          </p>
          <p>REFERENCIA {order.reference}</p>
          <h2 className="h5">Cliente y entrega</h2>
          <p>
            {order.customer.name} {order.customer.lastName} ·{" "}
            {order.customer.email}
            <br />
            {order.customer.street}, {order.customer.city},{" "}
            {order.customer.region}
            <br />
            Modalidad: {order.customer.delivery}
          </p>
          <h2 className="h5">Productos</h2>
          <div className="table-responsive">
            <table className="table">
              <thead>
                <tr>
                  <th>Producto</th>
                  <th>Cantidad</th>
                  <th>Subtotal</th>
                </tr>
              </thead>
              <tbody>
                {order.lines.map((orderLine) => (
                  <tr key={orderLine.productId}>
                    <td>{orderLine.productName}</td>
                    <td>{orderLine.quantity}</td>
                    <td>{formatPrice(orderLine.subtotal)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="actions">
            <span>Total</span>
            <b>{formatPrice(order.total)}</b>
          </div>
          <div className="actions">
            <Link
              to={confirmed ? "/productos" : "/checkout"}
              className="btn btn-primary"
            >
              {confirmed ? "Continuar comprando" : "Volver al checkout"}
            </Link>
            <button
              className="btn btn-outline-primary"
              onClick={() => window.print()}
            >
              Imprimir resumen
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
