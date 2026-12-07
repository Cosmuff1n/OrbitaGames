import { Link, useNavigate } from "react-router-dom";
import { useApp } from "../context/AppContext.jsx";
import {
  cartItems,
  cartTotal,
  discountedPrice,
  formatPrice,
} from "../data/storeActions.js";
import { SectionTitle } from "../components/Ui.jsx";
import ProductImage from "../components/ProductImage.jsx";
export default function Cart() {
  const {
    data,
    session,
    reservationClock,
    changeCartQuantity,
    removeFromCart,
    clearCart,
  } = useApp();
  const navigate = useNavigate();
  const cartLines = cartItems(data);
  const hasExpired = Boolean(
    session &&
    cartLines.some(
      (cartLine) =>
        !cartLine.expiresAt ||
        Date.parse(cartLine.expiresAt) <= reservationClock,
    ),
  );
  return (
    <>
      <SectionTitle
        title="Carrito de compras"
        subtitle="Edita cantidades o elimina productos antes del checkout."
      />
      {!cartLines.length ? (
        <div className="panel">
          <div>🛒</div>
          <h2>Tu carrito está vacío</h2>
          <Link className="btn btn-primary" to="/productos">
            Ver catálogo
          </Link>
        </div>
      ) : (
        <div className="row g-4">
          <div className="col-12 col-lg-8">
            <div className="table-responsive panel">
              <table className="table table-borderless">
                <thead>
                  <tr>
                    <th>Producto</th>
                    <th>Precio</th>
                    <th>Cantidad</th>
                    <th>Subtotal</th>
                    <th></th>
                  </tr>
                </thead>
                <tbody>
                  {cartLines.map((cartLine) => {
                    const remainingSeconds = cartLine.expiresAt
                      ? Math.max(
                          0,
                          Math.ceil(
                            (Date.parse(cartLine.expiresAt) -
                              reservationClock) /
                              1000,
                          ),
                        )
                      : null;
                    return (
                      <tr key={cartLine.productId}>
                        <td>
                          <ProductImage
                            product={cartLine.product}
                            className="product-thumb"
                          />{" "}
                          <b>{cartLine.product.name}</b>
                          <small className="text-secondary">
                            {cartLine.product.category}
                          </small>
                          {session && (
                            <small
                              className={
                                remainingSeconds > 0
                                  ? "text-secondary"
                                  : "text-danger"
                              }
                            >
                              {remainingSeconds > 0
                                ? `Reserva: ${remainingSeconds} segundos`
                                : "Reserva vencida: actualiza la cantidad"}
                            </small>
                          )}
                        </td>
                        <td>
                          {formatPrice(discountedPrice(cartLine.product))}
                        </td>
                        <td>
                          <input
                            type="number"
                            aria-label={`Cantidad ${cartLine.product.name}`}
                            min="0"
                            max="10"
                            value={cartLine.quantity}
                            className="form-control"
                            style={{ width: 80 }}
                            onChange={(changeEvent) =>
                              changeCartQuantity(
                                cartLine.productId,
                                changeEvent.target.value,
                              )
                            }
                          />
                        </td>
                        <td>
                          {formatPrice(
                            cartLine.quantity *
                              discountedPrice(cartLine.product),
                          )}
                        </td>
                        <td>
                          <button
                            className="btn btn-sm btn-outline-danger"
                            onClick={() => removeFromCart(cartLine.productId)}
                          >
                            Quitar
                          </button>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
            <button className="btn btn-link" onClick={clearCart}>
              Vaciar carrito
            </button>
          </div>
          <div className="col-12 col-lg-4">
            <div className="panel">
              <span>RESUMEN</span>
              <h2 className="h4">Tu pedido</h2>
              <div className="actions">
                <span>Productos</span>
                <b>{formatPrice(cartTotal(data))}</b>
              </div>
              <div className="actions">
                <span>Total estimado</span>
                <b>{formatPrice(cartTotal(data))}</b>
              </div>
              <button
                className="btn btn-primary"
                disabled={hasExpired}
                onClick={() => navigate("/checkout")}
              >
                Continuar al pago →
              </button>
              {hasExpired && (
                <p className="text-danger">
                  Renueva las reservas vencidas antes de comprar.
                </p>
              )}
              <p className="text-secondary">
                Simulación sin cobros reales. El backend verifica el total
                final.
              </p>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
