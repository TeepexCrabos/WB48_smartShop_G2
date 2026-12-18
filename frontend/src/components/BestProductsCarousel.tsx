import { useState } from "react";
import ProductCard from "./ProductCard.tsx";
import type { ReactNode } from "react";
import type { ConfigResume } from "../data/types.ts";

// Nombre de produits visibles en même temps
const PRODUCTS_PER_GROUP = 3;

interface BestProductsCarouselProps {
  configs: ConfigResume[];
  // Boutons ronds (panier, liste de souhaits) à poser sur la carte d'un PC
  renderQuickActions?: (config: ConfigResume) => ReactNode;
}

// Carrousel « Les meilleurs produits » : les produits défilent par groupes de 3,
// avec des flèches et des points (un point par groupe).
export default function BestProductsCarousel({ configs, renderQuickActions }: BestProductsCarouselProps) {
  // Numéro du groupe affiché (0 = le premier)
  const [group, setGroup] = useState(0);

  const groupCount = Math.ceil(configs.length / PRODUCTS_PER_GROUP);

  // Les 3 produits du groupe en cours
  const start = group * PRODUCTS_PER_GROUP;
  const visibleConfigs = configs.slice(start, start + PRODUCTS_PER_GROUP);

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
          {/* Nouveau groupe : nouvelles cartes, qui apparaissent l'une après l'autre */}
          {visibleConfigs.map((config, index) => (
            <ProductCard
              key={config.id}
              config={config}
              index={index}
              quickActions={renderQuickActions?.(config)}
            />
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
