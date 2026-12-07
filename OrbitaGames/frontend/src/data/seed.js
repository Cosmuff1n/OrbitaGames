// El catálogo y los precios no se inicializan en React: vienen exclusivamente del BFF.
export const seedProducts = [];
export const seedCategories = [];
export const seedArticles = [
  {
    id: 1,
    title: "¿Cómo elegir tu próximo videojuego?",
    summary: "¿No sabes qué jugar? Te contamos qué considerar para encontrar un título que realmente disfrutes",
    text: "Con tantos videojuegos disponibles, elegir el siguiente puede ser difícil. Lo primero es pensar en qué tipo de experiencia buscas: una gran aventura, una historia emocionante, un desafío competitivo o simplemente algo para relajarte.\nTambién conviene revisar la duración, las modalidades de juego y las opiniones de otros jugadores. Y si buscas algo para compartir, asegúrate de comprobar si incluye multijugador local u online.Lo importante es encontrar un juego que se adapte a tus gustos y te permita disfrutar cada partida.",
  },
  {
    id: 2,
    title: "Cómo cuidar tu Nintendo Switch 2",
    summary: "Consejos sencillos para mantener tu consola, controles y juegos en buenas condiciones.",
    text: "Cuidar tu Nintendo Switch 2 es fundamental para disfrutarla durante mucho tiempo. Mantén la consola en un lugar ventilado, evita exponerla al calor y limpia regularmente la pantalla con un paño de microfibra. Guarda los cartuchos en sus estuches para protegerlos del polvo y procura mantener los controles limpios y secos. Si juegas en modo portátil, utiliza una funda protectora cuando transportes la consola. Con unos pocos cuidados, podrás mantener tu equipo en buenas condiciones y seguir disfrutando tus videojuegos favoritos.",
  },
];
export const initialData = () => ({
  products: [],
  categories: [],
  users: [],
  orders: [],
  cart: [],
});
