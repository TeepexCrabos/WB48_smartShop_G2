import type { CSSProperties, ReactNode } from "react";
import { Link } from "react-router";
import ConfigImage from "./ConfigImage.tsx";
import { currentPrice, USAGE_LABELS, type ConfigResume } from "../data/types.ts";
import { formatPrice } from "../rules/format.ts";
import "../styles/ProductRow.css";

interface ProductRowProps {
  config: ConfigResume;
  // Boutons affichés à droite (différents selon la page : panier ou liste de souhaits)
  children?: ReactNode;
  // Rang de la carte dans la liste : apparition l'une après l'autre (voir .card-appear dans App.css)
  index?: number;
}

// Carte « semi-détaillée » en ligne : petite image, nom, quelques infos, prix et boutons.
// Utilisée par les pages Panier et Liste de souhaits. Prix actuel envoyé par le back (RG20).
// Toute la carte mène à la fiche détaillée (le lien du nom la couvre entièrement),
// sauf ses boutons (voir ProductRow.css).
export default function ProductRow({ config, children, index = 0 }: ProductRowProps) {
  return (
    <article className="product-row card-appear" style={{ "--card-index": index } as CSSProperties}>
      <div className="product-row-image">
        <ConfigImage src={config.image} alt="" />
      </div>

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
