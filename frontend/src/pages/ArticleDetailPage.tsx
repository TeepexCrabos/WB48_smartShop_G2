import { Link, useParams } from "react-router";
import ConfigImage from "../components/ConfigImage.tsx";
import ProductActions from "../components/ProductActions.tsx";
import ApiMessage from "../components/ApiMessage.tsx";
import { TYPE_PIECE_LABELS, USAGE_LABELS, type ConfigDetail, type Piece } from "../data/types.ts";
import type { User } from "../data/User.ts";
import { useApi } from "../data/useApi.ts";
import { discountLabel, formatPrice, formatRating } from "../rules/format.ts";
// La pastille, l'étoile et les boutons ont leurs styles dans ProductCard.css
import "../styles/ProductCard.css";
import "../styles/ArticleDetail.css";

// Pièces montrées en étiquettes sous la description (les plus parlantes pour un client)
const KEY_PIECE_TYPES = ["PROCESSEUR", "CARTE_GRAPHIQUE", "MEMOIRE", "STOCKAGE"];

// Caractéristiques d'une pièce sur une ligne : « Socket : AM5 · Cœurs : 8 »
function describe(piece: Piece) {
  return Object.entries(piece.caracteristiques)
    .map(([label, value]) => `${label} : ${value}`)
    .join(" · ");
}

interface ArticleDetailPageProps {
  user: User | null;
  cartIds: number[];
  wishlistIds: number[];
  onAddToCart: (id: number) => void;
  onAddToWishlist: (id: number) => void;
}

// Fiche détaillée d'un PC (route « /articles/:id/ »).
// Tout ce qui est affiché vient du back (GET /api/configs/{id}, ConfigDetailDto).
export default function ArticleDetailPage({
  user,
  cartIds,
  wishlistIds,
  onAddToCart,
  onAddToWishlist,
}: ArticleDetailPageProps) {
  // useParams lit la partie « :id » de l'adresse, par exemple « 3 » dans /articles/3/
  const { id } = useParams();
  const { data: config, error, loading } = useApi<ConfigDetail>(`/configs/${id}/`);

  // Identifiant inconnu (404) ou invalide (400, ex. /articles/abc/) : message au lieu d'une page vide
  if (error && (error.status === 404 || error.status === 400)) {
    return (
      <section className="detail">
        <div className="container detail-not-found">
          <h1 className="section-title">PC introuvable</h1>
          <p className="section-subtitle">Ce PC n’existe pas ou n’est plus disponible.</p>
          <Link to="/articles/" className="button button-primary">
            Voir tous les articles
          </Link>
        </div>
      </section>
    );
  }

  // Chargement en cours, ou serveur injoignable
  if (!config) {
    return (
      <section className="detail">
        <div className="container">
          <ApiMessage loading={loading} error={error} />
        </div>
      </section>
    );
  }

  const discount = discountLabel(config);
  const keyPieces = config.pieces.filter((piece) => KEY_PIECE_TYPES.includes(piece.type));

  return (
    <section className="detail">
      <div className="container">
        {/* Fil d'Ariane : pour revenir à la liste */}
        <nav className="breadcrumb" aria-label="Fil d'Ariane">
          <Link to="/articles/">Articles</Link>
          <span className="breadcrumb-separator">›</span>
          <span>{config.nom}</span>
        </nav>

        <div className="detail-main">
          {/* À gauche : image du PC */}
          <div className="detail-image">
            {discount && <span className="product-card-badge">{discount}</span>}
            {config.incomplete && <span className="incomplete-badge">Incomplète</span>}
            <ConfigImage src={config.image} alt={config.nom} />
          </div>

          {/* À droite : nom, usage, note, description, prix et boutons */}
          <div className="detail-info">
            <span className="pill">{USAGE_LABELS[config.usagePrincipal]}</span>
            <h1 className="detail-name">{config.nom}</h1>

            <p className="detail-rating">
              {config.note !== null && (
                <>
                  <span className="star">★</span> {formatRating(config.note)} / 5 ·{" "}
                </>
              )}
              {config.nbVentes} {config.nbVentes > 1 ? "ventes" : "vente"}
            </p>

            <p className="detail-description">{config.description}</p>

            <ul className="detail-key-specs">
              {keyPieces.map((piece) => (
                <li key={piece.id}>{piece.nom}</li>
              ))}
            </ul>

            <div className="detail-price-block">
              {/* Prix normal barré et réduction, seulement si une promotion est en cours */}
              {config.prixRemise !== null && (
                <p className="detail-old-price">
                  <s>{formatPrice(config.prixTotal)}</s>
                  <span className="detail-discount">{discount}</span>
                </p>
              )}
              <p className="detail-price">{formatPrice(config.prixRemise ?? config.prixTotal)}</p>
              <p className="detail-price-note">
                Pièces et montage compris (dont {formatPrice(config.fraisMontage)} de montage)
              </p>

              {/* Règle RG16 : une config incomplète ne peut être ni ajoutée, ni commandée */}
              {config.incomplete && (
                <p className="incomplete-text">
                  Configuration incomplète : une de ses pièces n’est plus disponible.
                </p>
              )}

              <ProductActions
                isLoggedIn={user !== null}
                inCart={cartIds.includes(config.id)}
                inWishlist={wishlistIds.includes(config.id)}
                incomplete={config.incomplete}
                onAddToCart={() => onAddToCart(config.id)}
                onAddToWishlist={() => onAddToWishlist(config.id)}
              />
            </div>
          </div>
        </div>

        {/* Toutes les pièces du PC, avec leur prix : le prix du PC en est la somme,
            plus les frais de montage (RG13) */}
        <h2 className="detail-section-title">Composants</h2>
        <table className="detail-table">
          <thead>
            <tr>
              <th scope="col">Pièce</th>
              <th scope="col">Modèle</th>
              <th scope="col">Caractéristiques</th>
              <th scope="col" className="detail-table-price">Prix</th>
            </tr>
          </thead>
          <tbody>
            {config.pieces.map((piece) => (
              <tr key={piece.id}>
                <th scope="row">{TYPE_PIECE_LABELS[piece.type]}</th>
                <td>
                  <span className="detail-table-name">{piece.nom}</span>
                  <span className="detail-table-brand">{piece.marque}</span>
                </td>
                <td className="detail-table-details">{describe(piece)}</td>
                <td className="detail-table-price">{formatPrice(piece.prix)}</td>
              </tr>
            ))}
            <tr>
              <th scope="row">Montage</th>
              <td colSpan={2} className="detail-table-details">
                Assemblage et tests de la tour
              </td>
              <td className="detail-table-price">{formatPrice(config.fraisMontage)}</td>
            </tr>
          </tbody>
          <tfoot>
            <tr className="detail-table-total">
              <th scope="row" colSpan={3}>
                Prix total
              </th>
              <td className="detail-table-price">{formatPrice(config.prixTotal)}</td>
            </tr>
          </tfoot>
        </table>
      </div>
    </section>
  );
}
