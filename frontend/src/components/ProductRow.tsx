import type { ReactNode } from "react";
import { Link } from "react-router";
import TowerImage from "./TowerImage.tsx";
import type { Product } from "../types/Product.ts";
import { formatPrice } from "../utils/format.ts";
import "../styles/ProductRow.css";

interface ProductRowProps {
  product: Product;
  // Boutons affichés à droite (différents selon la page : panier ou liste de souhaits)
  children?: ReactNode;
}

// Carte « semi-détaillée » en ligne : petite image, nom, quelques infos, prix et boutons.
// Utilisée par les pages Panier et Liste de souhaits.
export default function ProductRow({ product, children }: ProductRowProps) {
  return (
    <article className="product-row">
      <Link to={`/articles/${product.id}/`} className="product-row-image" aria-hidden="true" tabIndex={-1}>
        <TowerImage />
      </Link>

      <div className="product-row-info">
        <Link to={`/articles/${product.id}/`} className="product-row-name">
          {product.name}
        </Link>
        <p className="product-row-specs">
          {product.cpu} · {product.gpu} · {product.ram} de RAM · {product.storage}
        </p>
        <p className="product-row-usage">{product.usage}</p>
      </div>

      <p className="product-row-price">{formatPrice(product.price)}</p>

      <div className="product-row-actions">{children}</div>
    </article>
  );
}
