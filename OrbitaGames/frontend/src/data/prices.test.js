import {
  discountedPrice,
  cartItems,
  cartTotal,
  formatPrice,
} from "./prices.js";
const productOne = {
  id: 1,
  name: "Juego A",
  price: 50000,
  discount: 10,
  stock: 4,
};
const productTwo = {
  id: 2,
  name: "Juego B",
  price: 30000,
  discount: 0,
  stock: 2,
};
const sampleData = {
  products: [productOne, productTwo],
  cart: [
    { productId: 1, quantity: 2 },
    { productId: 2, quantity: 1 },
  ],
};

test("descuento cero conserva el precio base", () => {
  expect(discountedPrice({ price: 50000, discount: 0 })).toBe(50000);
});
test("descuento de diez por ciento se aplica al precio", () => {
  expect(discountedPrice(productOne)).toBe(45000);
});
test("descuento de veinticinco por ciento se calcula correctamente", () => {
  expect(discountedPrice({ price: 40000, discount: 25 })).toBe(30000);
});
test("descuento de noventa y nueve por ciento conserva un uno por ciento", () => {
  expect(discountedPrice({ price: 10000, discount: 99 })).toBe(100);
});
test("descuento ausente se interpreta como cero", () => {
  expect(discountedPrice({ price: 15000 })).toBe(15000);
});
test("los precios se redondean a pesos enteros", () => {
  expect(discountedPrice({ price: 101, discount: 50 })).toBe(51);
});
test("carrito incluye los productos de cada línea", () => {
  expect(cartItems(sampleData)[0].product.name).toBe("Juego A");
});
test("carrito conserva cantidades", () => {
  expect(cartItems(sampleData).map((cartLine) => cartLine.quantity)).toEqual([
    2, 1,
  ]);
});
test("carrito descarta productos inexistentes", () => {
  expect(
    cartItems({ products: [], cart: [{ productId: 99, quantity: 1 }] }),
  ).toEqual([]);
});
test("total suma subtotales con descuentos", () => {
  expect(cartTotal(sampleData)).toBe(120000);
});
test("carrito vacío totaliza cero", () => {
  expect(cartTotal({ products: [productOne], cart: [] })).toBe(0);
});
test("formato CLP presenta separador de miles", () => {
  expect(formatPrice(50000)).toMatch(/50\.000/);
});
