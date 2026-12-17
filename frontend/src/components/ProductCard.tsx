import type { ReactNode } from "react";
import { Link } from "react-router";
import TowerImage from "./TowerImage.tsx";
import type { Product } from "../types/Product.ts";
import "../styles/ProductCard.css";

// Affiche un prix en euros à la française, sans centimes : 1349 -> « 1 349 € »
// On n'utilise pas toLocaleString : selon le navigateur, il écrit « 1349 € » sans espace.
// L'expression régulière ajoute une espace tous les 3 chiffres en partant de la droite.
// Les espaces sont insécables (\u00A0) : le prix n'est jamais coupé en fin de ligne.
function formatPrice(price: number) {
  const digits = Math.round(price).toString();
  return digits.replace(/\B(?=(\d{3})+(?!\d))/g, "\u00A0") + "\u00A0€";
}

interface ProductCardProps {
  product: Product;
  // Texte de la pastille en haut à gauche (ex. « -20 % » ou « Meilleure vente »)
  badge?: string;
  // Contenu ajouté en bas de la carte (ex. les boutons panier et liste de souhaits
  // sur la page Articles). Rien n'est ajouté s'il est absent, comme sur l'accueil.
  children?: ReactNode;
}

export default function ProductCard({ product, badge, children }: ProductCardProps) {
  return (
    <article className="product-card">
      <div className="product-card-image">
        {badge && <span className="product-card-badge">{badge}</span>}
        <TowerImage />
      </div>

      <div className="product-card-body">
        <h3 className="product-card-name">{product.name}</h3>

        {/* Les infos clés sur deux lignes */}
        <p className="product-card-specs">
          {product.cpu} · {product.gpu}
          <br />
          {product.ram} de RAM · {product.storage}
        </p>

        <div className="product-card-footer">
          <span className="product-card-rating">
            <span className="star">★</span>{" "}
            {/* Note à la française : 4.5 -> « 4,5 » */}
            {product.rating.toLocaleString("fr-FR", { minimumFractionDigits: 1 })}
          </span>

          <span>
            {/* Ancien prix barré, seulement si le PC est en promotion */}
            {product.oldPrice && (
              <s className="product-card-old-price">{formatPrice(product.oldPrice)}</s>
            )}
            <span className="product-card-price">{formatPrice(product.price)}</span>
          </span>
        </div>

        <Link to={`/articles/${product.id}/`} className="link-arrow">
          Voir la fiche <span className="arrow">→</span>
        </Link>

        {children}
      </div>
    </article>
  );
}
