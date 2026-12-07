import { useState } from "react";
import { useApp } from "../../context/AppContext.jsx";
import { formatPrice } from "../../data/storeActions.js";
export default function AdminOrders() {
  const { data } = useApp();
  /* Estado del filtro que permite mostrar todos los pedidos o solo un tipo. */
  const [filter, setFilter] = useState("todos");
  const list = data.orders.filter(
    (order) => filter === "todos" || order.status === filter,
  );
  return (
    <>
      <h1>Pedidos / boletas</h1>
      <p className="text-secondary">
        Historial de compras simuladas realizadas en esta tienda.
      </p>
      <label className="form-label">
        Estado
        <select
          className="form-select"
          value={filter}
          onChange={(changeEvent) => setFilter(changeEvent.target.value)}
        >
          <option value="todos">Todos</option>
          <option value="pagado">Pagados</option>
          <option value="rechazado">Rechazados</option>
        </select>
      </label>
      <div className="table-responsive panel">
        <table className="table">
          <thead>
            <tr>
              <th>Pedido</th>
              <th>Cliente</th>
              <th>Fecha</th>
              <th>Estado</th>
              <th>Total</th>
            </tr>
          </thead>
          <tbody>
            {list.map((order) => (
              <tr key={order.id}>
                <td>
                  <strong>{order.reference}</strong>
                </td>
                <td>
                  {order.customer.name} {order.customer.lastName}
                </td>
                <td>{new Date(order.createdAt).toLocaleDateString("es-CL")}</td>
                <td>
                  <span
                    className={`badge ${order.status == "pagado" ? "text-bg-success" : order.status === "pendiente" ? "text-bg-warning" : "text-bg-danger"}`}
                  >
                    {order.status}
                  </span>
                </td>
                <td>{formatPrice(order.total)}</td>
              </tr>
            ))}
            {!list.length && (
              <tr>
                <td colSpan="5">Todavía no hay pedidos de ese estado.</td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </>
  );
}
