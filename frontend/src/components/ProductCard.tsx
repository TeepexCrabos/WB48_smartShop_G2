import type { ReactNode } from "react";
import { Link } from "react-router";
import ConfigImage from "./ConfigImage.tsx";
import { USAGE_LABELS, type ConfigResume } from "../data/types.ts";
import { discountLabel, formatPrice, formatRating } from "../rules/format.ts";
import "../styles/ProductCard.css";

interface ProductCardProps {
  config: ConfigResume;
  // Contenu ajouté en bas de la carte (ex. les boutons panier et liste de souhaits
  // sur la page Articles). Rien n'est ajouté s'il est absent, comme sur l'accueil.
  children?: ReactNode;
}

// Miniature d'un PC : uniquement les informations envoyées par le back (ConfigResumeDto)
export default function ProductCard({ config, children }: ProductCardProps) {
  // Pastille en haut à gauche : la réduction, si le PC est en promotion
  const badgeText = discountLabel(config);

  return (
    <article className="product-card">
      <div className="product-card-image">
        {badgeText && <span className="product-card-badge">{badgeText}</span>}
        {/* Règle RG16 : une pièce n'est plus disponible */}
        {config.incomplete && <span className="incomplete-badge">Incomplète</span>}
        <ConfigImage src={config.image} alt={config.nom} />
      </div>

      <div className="product-card-body">
        <h3 className="product-card-name">{config.nom}</h3>

        {/* Les infos clés : usage principal et carte graphique */}
        <p className="product-card-specs">
          {USAGE_LABELS[config.usagePrincipal]}
          <br />
          {config.nomCarteGraphique}
        </p>

        <div className="product-card-footer">
          {/* Note : seulement si le PC est noté */}
          {config.note !== null ? (
            <span className="product-card-rating">
              <span className="star">★</span> {formatRating(config.note)}
            </span>
          ) : (
            <span />
          )}

          <span>
            {/* Prix normal barré, seulement si une promotion est en cours */}
            {config.prixRemise !== null && (
              <s className="product-card-old-price">{formatPrice(config.prixTotal)}</s>
            )}
            <span className="product-card-price">
              {formatPrice(config.prixRemise ?? config.prixTotal)}
            </span>
          </span>
        </div>

        <Link to={`/articles/${config.id}/`} className="link-arrow">
          Voir la fiche <span className="arrow">→</span>
        </Link>

        {children}
      </div>
    </article>
  );
}
