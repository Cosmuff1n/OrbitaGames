import { render, screen, fireEvent } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import ProductCard from "./ProductCard.jsx";

const sampleProduct = {
  id: 5,
  name: "Juego de prueba",
  category: "Aventura",
  description: "Gran aventura",
  price: 50000,
  stock: 2,
  imageUrl: "/images/products/mario-odyssey.svg",
  discount: 10,
};

function renderCard(product = sampleProduct, onAdd = jest.fn()) {
  return render(
    <MemoryRouter>
      <ProductCard product={product} onAdd={onAdd} />
    </MemoryRouter>,
  );
}

test("la tarjeta muestra el nombre del juego", () => {
  renderCard();
  expect(screen.getByText("Juego de prueba")).toBeInTheDocument();
});

test("la tarjeta muestra la imagen del producto", () => {
  renderCard();
  expect(
    screen.getByRole("img", { name: "Carátula de Juego de prueba" }),
  ).toHaveAttribute("src", "/images/products/mario-odyssey.svg");
});

test("la tarjeta presenta su categoría", () => {
  renderCard();
  expect(screen.getByText("Aventura")).toBeInTheDocument();
});

test("la tarjeta presenta su descripción", () => {
  renderCard();
  expect(screen.getByText("Gran aventura")).toBeInTheDocument();
});

test("la tarjeta muestra el porcentaje de oferta", () => {
  renderCard();
  expect(screen.getByText("Oferta: 10%")).toBeInTheDocument();
});

test("sin stock el botón queda deshabilitado", () => {
  renderCard({ ...sampleProduct, stock: 0 });
  expect(screen.getByRole("button", { name: "Agotado" })).toBeDisabled();
});

test("agregar al carrito informa el identificador", () => {
  const addProduct = jest.fn();
  renderCard(sampleProduct, addProduct);
  fireEvent.click(screen.getByRole("button", { name: /Añadir/ }));
  expect(addProduct).toHaveBeenCalledWith(5);
});

test("el detalle enlaza con el identificador correcto", () => {
  renderCard();
  expect(screen.getByRole("link", { name: "Juego de prueba" })).toHaveAttribute(
    "href",
    "/productos/5",
  );
});
