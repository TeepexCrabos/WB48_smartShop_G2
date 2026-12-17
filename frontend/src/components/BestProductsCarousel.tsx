import { useState } from "react";
import ProductCard from "./ProductCard.tsx";
import type { Product } from "../types/Product.ts";

// Nombre de produits visibles en même temps
const PRODUCTS_PER_GROUP = 3;

interface BestProductsCarouselProps {
  products: Product[];
}

// Carrousel « Les meilleurs produits » : les produits défilent par groupes de 3,
// avec des flèches et des points (un point par groupe).
export default function BestProductsCarousel({ products }: BestProductsCarouselProps) {
  // Numéro du groupe affiché (0 = le premier)
  const [group, setGroup] = useState(0);

  const groupCount = Math.ceil(products.length / PRODUCTS_PER_GROUP);

  // Les 3 produits du groupe en cours
  const start = group * PRODUCTS_PER_GROUP;
  const visibleProducts = products.slice(start, start + PRODUCTS_PER_GROUP);

  // Après le dernier groupe on revient au premier, et inversement
  function showPrevious() {
    setGroup(group === 0 ? groupCount - 1 : group - 1);
  }

  function showNext() {
    setGroup(group === groupCount - 1 ? 0 : group + 1);
  }

  return (
    <div className="carousel">
      <div className="carousel-row">
        <button className="carousel-arrow" onClick={showPrevious} aria-label="Produits précédents">
          ‹
        </button>

        <div className="carousel-cards">
          {visibleProducts.map((product) => (
            <ProductCard key={product.id} product={product} badge={product.highlight} />
          ))}
        </div>

        <button className="carousel-arrow" onClick={showNext} aria-label="Produits suivants">
          ›
        </button>
      </div>

      {/* Un point par groupe ; le point du groupe affiché est allongé, en cyan */}
      <div className="carousel-dots">
        {Array.from({ length: groupCount }, (_, index) => (
          <button
            key={index}
            className={index === group ? "carousel-dot active" : "carousel-dot"}
            onClick={() => setGroup(index)}
            aria-label={`Groupe ${index + 1}`}
          />
        ))}
      </div>
    </div>
  );
}
