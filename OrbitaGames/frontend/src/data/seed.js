// El catálogo y los precios no se inicializan en React: vienen exclusivamente del BFF.
export const seedProducts = [];
export const seedCategories = [];
export const seedArticles = [
  {
    id: 1,
    title: "Cómo elegir un videojuego para regalar",
    summary: "Género, plataforma y gustos antes de comprar.",
    text: "Revisa la plataforma compatible, el género preferido y si buscas una edición física. Consulta la descripción antes de confirmar una compra.",
  },
  {
    id: 2,
    title: "Consejos para cuidar juegos físicos",
    summary: "Conserva las cajas y discos en buen estado.",
    text: "Almacena los juegos lejos del calor y la humedad. Evita tocar la superficie de los discos y conserva sus cajas originales.",
  },
];
export const initialData = () => ({
  products: [],
  categories: [],
  users: [],
  orders: [],
  cart: [],
});
