export function discountedPrice(product) {
  return Math.round((product.price * (100 - (product.discount || 0))) / 100);
}

export function cartItems(data) {
  return data.cart
    .map((cartLine) => ({
      productId: cartLine.productId,
      quantity: cartLine.quantity,
      reservationId: cartLine.reservationId,
      expiresAt: cartLine.expiresAt,
      product: data.products.find(
        (product) => product.id === cartLine.productId,
      ),
    }))
    .filter((cartLine) => Boolean(cartLine.product));
}

export function cartTotal(data) {
  return cartItems(data).reduce(
    (total, cartLine) =>
      total + cartLine.quantity * discountedPrice(cartLine.product),
    0,
  );
}

export function formatPrice(amount) {
  return new Intl.NumberFormat("es-CL", {
    style: "currency",
    currency: "CLP",
    maximumFractionDigits: 0,
  }).format(amount);
}
