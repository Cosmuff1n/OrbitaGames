import { useEffect } from "react";
import { Link } from "react-router-dom";
import { useApp } from "../context/AppContext.jsx";
import { formatPrice } from "../data/storeActions.js";
export default function MyOrders() {
  const { data, session, refreshOrders } = useApp();
  useEffect(() => {
    if (session) refreshOrders(session);
  }, [session?.sub]);
  if (!session)
    return (
      <div className="panel">
        Debes <Link to="/login">iniciar sesión</Link> para consultar tu
        historial.
      </div>
    );
  return (
    <>
      <h1>Mis pedidos</h1>
      <p className="text-secondary">
        Solo puedes consultar las compras asociadas a tu identidad.
      </p>
      <div className="table-responsive panel">
        <table className="table">
          <thead>
            <tr>
              <th>Referencia</th>
              <th>Fecha</th>
              <th>Estado</th>
              <th>Total</th>
            </tr>
          </thead>
          <tbody>
            {data.orders.map((order) => (
              <tr key={order.id}>
                <td>{order.reference}</td>
                <td>{new Date(order.createdAt).toLocaleDateString("es-CL")}</td>
                <td>{order.status}</td>
                <td>{formatPrice(order.total)}</td>
              </tr>
            ))}
            {!data.orders.length && (
              <tr>
                <td colSpan="4">Todavía no hay pedidos registrados.</td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </>
  );
}
