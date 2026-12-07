import { useState } from "react";
import { useApp } from "../../context/AppContext.jsx";
import { catalogApi } from "../../api/catalogApi.js";

export default function StockAdmin() {
  const { data, performAdmin } = useApp();
  const [productId, setProductId] = useState("");
  const [quantity, setQuantity] = useState(1);
  const [operation, setOperation] = useState("add");

  const selectedProduct = data.products.find(
    (product) => product.id === Number(productId),
  );

  async function updateStock(submitEvent) {
    submitEvent.preventDefault();
    const numericQuantity = Number(quantity);
    if (
      !selectedProduct ||
      !Number.isInteger(numericQuantity) ||
      numericQuantity < 1
    )
      return;
    const delta = operation === "add" ? numericQuantity : -numericQuantity;
    await performAdmin(
      () => catalogApi.adjustStock(selectedProduct.id, delta),
      "Stock actualizado correctamente.",
    );
  }

  return (
    <>
      <h1>Stock por SKU</h1>
      <p className="text-secondary">
        Las copias de un mismo videojuego son intercambiables. Administramos
        cantidades, no ejemplares numerados.
      </p>
      <form className="panel" onSubmit={updateStock}>
        <label className="form-label" htmlFor="stock-product">
          Videojuego
        </label>
        <select
          id="stock-product"
          className="form-select"
          value={productId}
          required
          onChange={(changeEvent) => setProductId(changeEvent.target.value)}
        >
          <option value="">Selecciona un videojuego</option>
          {data.products.map((product) => (
            <option key={product.id} value={product.id}>
              {product.sku} · {product.name}
            </option>
          ))}
        </select>
        {selectedProduct && (
          <>
            <p className="mt-3">
              Stock disponible ahora: <strong>{selectedProduct.stock}</strong>
            </p>
            <div className="row g-3">
              <div className="col-md-6">
                <label className="form-label" htmlFor="stock-operation">
                  Operación
                </label>
                <select
                  id="stock-operation"
                  className="form-select"
                  value={operation}
                  onChange={(changeEvent) =>
                    setOperation(changeEvent.target.value)
                  }
                >
                  <option value="add">Ingreso de stock</option>
                  <option value="remove">
                    Retiro / ajuste de stock disponible
                  </option>
                </select>
              </div>
              <div className="col-md-6">
                <label className="form-label" htmlFor="stock-quantity">
                  Cantidad
                </label>
                <input
                  id="stock-quantity"
                  className="form-control"
                  type="number"
                  min="1"
                  step="1"
                  required
                  value={quantity}
                  onChange={(changeEvent) =>
                    setQuantity(changeEvent.target.value)
                  }
                />
              </div>
            </div>
            <button className="btn btn-primary mt-3" type="submit">
              Guardar ajuste
            </button>
          </>
        )}
      </form>
      <p className="text-secondary">
        Un ajuste nunca puede dejar el stock disponible negativo. Las reservas
        activas se controlan en el backend.
      </p>
    </>
  );
}
