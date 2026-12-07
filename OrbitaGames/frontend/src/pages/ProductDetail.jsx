import { Link, useParams } from "react-router-dom";
import ProductImage from "../components/ProductImage.jsx";
import { useState } from "react";
import { useApp } from "../context/AppContext.jsx";
import { discountedPrice, formatPrice } from "../data/storeActions.js";
export default function ProductDetail() {
  const { id: productId } = useParams();
  const { data, addToCart, catalogLoading } = useApp();
  const product = data.products.find(
    (candidate) => candidate.id === Number(productId),
  );
  const [quantity, setQuantity] = useState(1);
  if (!product)
    return (
      <div className="panel">
        {catalogLoading ? "Cargando producto..." : "Producto no encontrado."}{" "}
        <Link to="/productos">Volver al catálogo</Link>
      </div>
    );
  return (
    <>
      <Link to="/productos" className="text-secondary">
        ← Volver a productos
      </Link>
      <div className="row g-4">
        <div className="col-12 col-md-6">
          <ProductImage product={product} className="product-detail-cover" />
        </div>
        <div className="col-12 col-md-6">
          <span>{product.category}</span>
          <h1>{product.name}</h1>
          <p className="text-secondary">{product.description}</p>
          <div>{formatPrice(discountedPrice(product))}</div>
          {product.discount > 0 && (
            <p className="text-secondary">
              Precio original <del>{formatPrice(product.price)}</del> ·{" "}
              {product.discount}% descuento
            </p>
          )}
          <p>
            Disponibles: <b>{product.stock}</b>
          </p>
          <div className="actions">
            <label className="form-label">
              Cantidad
              <input
                aria-label="Cantidad"
                type="number"
                min="1"
                max={product.stock}
                className="form-control"
                style={{ maxWidth: 100 }}
                value={quantity}
                onChange={(changeEvent) =>
                  setQuantity(changeEvent.target.value)
                }
              />
            </label>
            <button
              className="btn btn-primary"
              disabled={!product.stock}
              onClick={() => addToCart(product.id, quantity)}
            >
              Añadir al carrito
            </button>
          </div>
          <small className="text-secondary">
            Compra de demostración para un trabajo de la u, no es de a deveras xD
          </small>
        </div>
      </div>
    </>
  );
}
