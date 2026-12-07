import { useApp } from "../context/AppContext.jsx";
import ProductCard from "./ProductCard.jsx";
export default function ProductList({ products }) {
  const { addToCart } = useApp();
  if (!products.length)
    return <p role="status">No hay productos para mostrar.</p>;
  return (
    <div className="row flex-nowrap overflow-auto">
      {products.map((product) => (
        <div className="col-auto mb-3" key={product.id}>
          <ProductCard
            product={product}
            onAdd={(productId) => addToCart(productId)}
          />
        </div>
      ))}
    </div>
  );
}
