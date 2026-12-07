import { render, screen, fireEvent } from "@testing-library/react";
import Field from "./Field.jsx";

test("campo muestra etiqueta accesible", () => {
  render(<Field label="Nombre" value="" onChange={jest.fn()} />);
  expect(screen.getByLabelText("Nombre")).toBeInTheDocument();
});

test("campo obligatorio activa required", () => {
  render(<Field label="Correo" required value="" onChange={jest.fn()} />);
  expect(screen.getByRole("textbox")).toBeRequired();
});

test("el campo refleja su valor", () => {
  render(<Field label="Nombre" value="Charlie" onChange={jest.fn()} />);
  expect(screen.getByRole("textbox")).toHaveValue("Charlie");
});

test("un cambio de texto invoca el callback", () => {
  const updateField = jest.fn();
  render(<Field label="Nombre" value="" onChange={updateField} />);
  fireEvent.change(screen.getByRole("textbox"), { target: { value: "Alex" } });
  expect(updateField).toHaveBeenCalledWith("Alex");
});

test("select muestra opciones configuradas", () => {
  render(
    <Field
      label="Nivel"
      as="select"
      value="LOW"
      options={["LOW", "MEDIUM", "HIGH"]}
      onChange={jest.fn()}
    />,
  );

  expect(screen.getAllByRole("option")).toHaveLength(3);
});

test("textarea invoca callback con nuevo texto", () => {
  const updateText = jest.fn();
  render(
    <Field label="Descripción" as="textarea" value="" onChange={updateText} />,
  );

  fireEvent.change(screen.getByRole("textbox"), {
    target: { value: "Un videojuego" },
  });
  
  expect(updateText).toHaveBeenCalledWith("Un videojuego");
});
