import { useState } from "react";

const fallbackImage = "/images/products/placeholder.svg";

// Unico componente visual: Catalog aporta la ruta; React muestra el archivo.
export default function ProductImage({ product, className = "" }) {
  const [imageFailed, setImageFailed] = useState(false);
  const requestedImage = product.imageUrl?.trim();
  const imageSource =
    !imageFailed && requestedImage ? requestedImage : fallbackImage;

  return (
    <img
      src={imageSource}
      alt={`Carátula de ${product.name}`}
      className={className}
      loading="lazy"
      onError={() => setImageFailed(true)}
    />
  );
}
