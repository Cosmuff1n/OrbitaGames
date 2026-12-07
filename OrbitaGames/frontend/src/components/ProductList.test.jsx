import { render, screen, fireEvent } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { useApp } from "../context/AppContext.jsx";
import ProductList from "./ProductList.jsx";

jest.mock("../context/AppContext.jsx", () => ({ useApp: jest.fn() }));

const sampleProduct = {
  id: 7,
  name: "Indie de prueba",
  category: "Indie",
  description: "Plataformas",
  price: 30000,
  stock: 2,
  imageUrl: "/images/products/mario-odyssey.svg",
  discount: 0,
};

beforeEach(() => {
  useApp.mockReturnValue({ addToCart: jest.fn() });
});

test("una lista vacía muestra mensaje informativo", () => {
  render(
    <MemoryRouter>
      <ProductList products={[]} />
    </MemoryRouter>,
  );
  expect(screen.getByRole("status")).toHaveTextContent("No hay productos");
});

test("lista presenta juegos recibidos", () => {
  render(
    <MemoryRouter>
      <ProductList products={[sampleProduct]} />
    </MemoryRouter>,
  );
  expect(screen.getByText("Indie de prueba")).toBeInTheDocument();
});

test("añadir un producto llama la acción compartida", () => {
  const addToCart = jest.fn();
  useApp.mockReturnValue({ addToCart });
  render(
    <MemoryRouter>
      <ProductList products={[sampleProduct]} />
    </MemoryRouter>,
  );
  fireEvent.click(screen.getByRole("button", { name: /Añadir/ }));
  expect(addToCart).toHaveBeenCalledWith(7);
});
