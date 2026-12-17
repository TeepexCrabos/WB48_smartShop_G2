import type { ReactNode } from "react";
import { Link } from "react-router";
import ConfigImage from "./ConfigImage.tsx";
import { currentPrice, USAGE_LABELS, type ConfigResume } from "../data/types.ts";
import { formatPrice } from "../rules/format.ts";
import "../styles/ProductRow.css";

interface ProductRowProps {
  config: ConfigResume;
  // Boutons affichés à droite (différents selon la page : panier ou liste de souhaits)
  children?: ReactNode;
}

// Carte « semi-détaillée » en ligne : petite image, nom, quelques infos, prix et boutons.
// Utilisée par les pages Panier et Liste de souhaits. Prix actuel envoyé par le back (RG20).
export default function ProductRow({ config, children }: ProductRowProps) {
  return (
    <article className="product-row">
      <Link to={`/articles/${config.id}/`} className="product-row-image" aria-hidden="true" tabIndex={-1}>
        <ConfigImage src={config.image} alt="" />
      </Link>

      <div className="product-row-info">
        <Link to={`/articles/${config.id}/`} className="product-row-name">
          {config.nom}
        </Link>
        <p className="product-row-specs">{config.nomCarteGraphique}</p>
        <p className="product-row-usage">{USAGE_LABELS[config.usagePrincipal]}</p>
        {/* Règle RG16 : la config reste dans la liste, marquée incomplète */}
        {config.incomplete && (
          <p className="incomplete-text">Incomplète : une pièce n’est plus disponible.</p>
        )}
      </div>

      <p className="product-row-price">{formatPrice(currentPrice(config))}</p>

      <div className="product-row-actions">{children}</div>
    </article>
  );
}
