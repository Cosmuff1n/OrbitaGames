import { render, screen } from "@testing-library/react";
import { MemoryRouter, Routes, Route } from "react-router-dom";
import { useApp } from "../context/AppContext.jsx";
import OrderResult from "./OrderResult.jsx";
jest.mock("../context/AppContext.jsx", () => ({ useApp: jest.fn() }));
const confirmedOrder = {
  id: 11,
  reference: "OG-000011",
  status: "pagado",
  total: 50000,
  customer: {
    name: "Andrea",
    lastName: "Díaz",
    email: "ejemplo@correo.cl",
    street: "Avenida 1",
    city: "Santiago",
    region: "Metropolitana",
    delivery: "Retiro",
  },
  lines: [
    {
      productId: 1,
      productName: "Juego de prueba",
      quantity: 1,
      subtotal: 50000,
    },
  ],
};
function renderResult(orders) {
  useApp.mockReturnValue({ data: { orders } });
  return render(
    <MemoryRouter initialEntries={["/pedido/11"]}>
      <Routes>
        <Route path="/pedido/:id" element={<OrderResult />} />
      </Routes>
    </MemoryRouter>,
  );
}
test("una compra confirmada muestra resultado exitoso", () => {
  renderResult([confirmedOrder]);
  expect(
    screen.getByRole("heading", { name: /Compra realizada/ }),
  ).toBeInTheDocument();
});
test("un pedido rechazado no se informa como compra exitosa", () => {
  renderResult([{ ...confirmedOrder, status: "rechazado" }]);
  expect(
    screen.getByRole("heading", { name: /No se pudo realizar el pago/ }),
  ).toBeInTheDocument();
});
test("un pedido pendiente informa que sigue verificándose", () => {
  renderResult([{ ...confirmedOrder, status: "pendiente" }]);
  expect(
    screen.getByRole("heading", { name: /Compra en verificación/ }),
  ).toBeInTheDocument();
});
test("un pedido ausente muestra pantalla de recuperación", () => {
  renderResult([]);
  expect(screen.getByText(/No se encontró este resultado/)).toBeInTheDocument();
});
