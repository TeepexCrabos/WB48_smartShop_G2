import type { CSSProperties, ReactNode } from "react";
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
  // Rang de la carte dans sa liste (0, 1, 2...) : les cartes apparaissent l'une après
  // l'autre, en fondu (voir .card-appear dans App.css)
  index?: number;
  // Petits boutons ronds en haut à droite de l'image, visibles au survol (accueil)
  quickActions?: ReactNode;
}

// Miniature d'un PC : uniquement les informations envoyées par le back (ConfigResumeDto).
// Toute la carte mène à la fiche détaillée (voir .product-card-link dans ProductCard.css),
// sauf ses boutons (panier, liste de souhaits).
export default function ProductCard({ config, children, index = 0, quickActions }: ProductCardProps) {
  // Pastille en haut à gauche : la réduction, si le PC est en promotion
  const badgeText = discountLabel(config);

  return (
    // --card-index : rang de la carte, lu par le CSS pour retarder son apparition
    <article className="product-card card-appear" style={{ "--card-index": index } as CSSProperties}>
      <div className="product-card-image">
        {badgeText && <span className="product-card-badge">{badgeText}</span>}
        {/* Règle RG16 : une pièce n'est plus disponible */}
        {config.incomplete && <span className="incomplete-badge">Incomplète</span>}
        {quickActions}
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

          {/* Prix normal barré au-dessus, seulement si une promotion est en cours :
              sur deux lignes, le prix tient même dans une carte étroite */}
          <span className="product-card-prices">
            {config.prixRemise !== null && (
              <s className="product-card-old-price">{formatPrice(config.prixTotal)}</s>
            )}
            <span className="product-card-price">
              {formatPrice(config.prixRemise ?? config.prixTotal)}
            </span>
          </span>
        </div>

        {/* Ce lien couvre toute la carte (product-card-link) : un clic n'importe où ouvre la fiche */}
        <Link to={`/articles/${config.id}/`} className="link-arrow product-card-link">
          Voir la fiche <span className="arrow">→</span>
        </Link>

        {children}
      </div>
    </article>
  );
}
