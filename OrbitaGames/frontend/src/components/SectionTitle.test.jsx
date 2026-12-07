import { render, screen } from "@testing-library/react";
import SectionTitle from "./SectionTitle.jsx";

test("se presenta el encabezado indicado", () => {
  render(<SectionTitle title="Mi catálogo" />);
  expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent(
    "Mi catálogo",
  );
});

test("el subtítulo se presenta cuando fue proporcionado", () => {
  render(<SectionTitle title="Catálogo" subtitle="Todos los juegos" />);
  expect(screen.getByText("Todos los juegos")).toBeInTheDocument();
});

test("el componente muestra la acción opcional", () => {
  render(
    <SectionTitle title="Catálogo" action={<button>Actualizar</button>} />,
  );
  expect(
    screen.getByRole("button", { name: "Actualizar" }),
  ).toBeInTheDocument();
});
