import { Link, useParams } from "react-router";
import TowerImage from "../components/TowerImage.tsx";
import ProductActions from "../components/ProductActions.tsx";
import type { Product } from "../types/Product.ts";
import type { User } from "../types/User.ts";
import productsData from "../data/products.json";
import { discountLabel, formatPrice, formatRating } from "../utils/format.ts";
// La pastille, l'étoile et les boutons ont leurs styles dans ProductCard.css
import "../styles/ProductCard.css";
import "../styles/ArticleDetail.css";

// Données de test en attendant le back
const products: Product[] = productsData;

interface ArticleDetailPageProps {
  user: User | null;
  cartIds: number[];
  wishlistIds: number[];
  onAddToCart: (id: number) => void;
  onAddToWishlist: (id: number) => void;
}

// Fiche détaillée d'un PC (route « /articles/:id/ »).
export default function ArticleDetailPage({
  user,
  cartIds,
  wishlistIds,
  onAddToCart,
  onAddToWishlist,
}: ArticleDetailPageProps) {
  // useParams lit la partie « :id » de l'adresse, par exemple « 3 » dans /articles/3/
  const { id } = useParams();

  // On cherche le PC qui a cet identifiant (l'adresse donne du texte : on le convertit en nombre)
  const product = products.find((item) => item.id === Number(id));

  // Identifiant inconnu (ex. /articles/999/) : message au lieu d'une page vide
  if (!product) {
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

  const discount = discountLabel(product);

  return (
    <section className="detail">
      <div className="container">
        {/* Fil d'Ariane : pour revenir à la liste */}
        <nav className="breadcrumb" aria-label="Fil d'Ariane">
          <Link to="/articles/">Articles</Link>
          <span className="breadcrumb-separator">›</span>
          <span>{product.name}</span>
        </nav>

        <div className="detail-main">
          {/* À gauche : image du PC (provisoire, en attendant les vraies photos) */}
          <div className="detail-image">
            {product.highlight && <span className="product-card-badge">{product.highlight}</span>}
            <TowerImage />
          </div>

          {/* À droite : nom, usage, note, description, prix et boutons */}
          <div className="detail-info">
            <span className="pill">{product.usage}</span>
            <h1 className="detail-name">{product.name}</h1>

            <p className="detail-rating">
              <span className="star">★</span> {formatRating(product.rating)} / 5
            </p>

            <p className="detail-description">{product.description}</p>

            <ul className="detail-key-specs">
              <li>{product.cpu}</li>
              <li>{product.gpu}</li>
              <li>{product.ram} de RAM</li>
              <li>{product.storage}</li>
            </ul>

            <div className="detail-price-block">
              {/* Ancien prix barré et réduction, seulement si le PC est en promotion */}
              {product.oldPrice && (
                <p className="detail-old-price">
                  <s>{formatPrice(product.oldPrice)}</s>
                  <span className="detail-discount">{discount}</span>
                </p>
              )}
              <p className="detail-price">{formatPrice(product.price)}</p>
              <p className="detail-price-note">Montage et tests compris</p>

              <ProductActions
                isLoggedIn={user !== null}
                inCart={cartIds.includes(product.id)}
                inWishlist={wishlistIds.includes(product.id)}
                onAddToCart={() => onAddToCart(product.id)}
                onAddToWishlist={() => onAddToWishlist(product.id)}
              />
            </div>
          </div>
        </div>

        {/* Toutes les pièces du PC */}
        <h2 className="detail-section-title">Caractéristiques</h2>
        <table className="detail-table">
          <tbody>
            {product.components.map((component) => (
              <tr key={component.type}>
                <th scope="row">{component.type}</th>
                <td className="detail-table-name">{component.name}</td>
                <td className="detail-table-details">{component.details}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}
