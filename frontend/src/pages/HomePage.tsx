import { Link } from "react-router";
import ProductCard from "../components/ProductCard.tsx";
import BestProductsCarousel from "../components/BestProductsCarousel.tsx";
import type { Product } from "../types/Product.ts";
import productsData from "../data/products.json";
import "../styles/Home.css";

// Données de test en attendant le back
const products: Product[] = productsData;

// Promotions : les PC qui ont un ancien prix (3 au maximum sur l'accueil)
const promoProducts = products.filter((product) => product.oldPrice).slice(0, 3);

// Meilleurs produits : les PC mis en avant (meilleure vente ou mieux noté)
const bestProducts = products.filter((product) => product.highlight);

// Pourcentage de réduction, arrondi : 999 € -> 799 € donne « -20 % »
function discountLabel(product: Product) {
  if (!product.oldPrice) return undefined;
  const percent = Math.round(((product.oldPrice - product.price) / product.oldPrice) * 100);
  return `-${percent} %`;
}

// Page d'accueil (route « / »), d'après la maquette Figma validée
export default function HomePage() {
  return (
    <>
      {/* ===== Hero : accroche et deux boutons ===== */}
      <section className="hero">
        <span className="pill">Tours PC pré-construites</span>
        <h1 className="hero-title">
          La tour PC <span className="text-cyan">qui vous correspond</span>, configurée avec
          vous par notre assistant.
        </h1>
        <div className="hero-buttons">
          <Link to="/articles/" className="button button-primary">
            Voir les articles
          </Link>
          <Link to="/chatbot/" className="button button-outline">
            Parler à l’assistant
          </Link>
        </div>
      </section>

      {/* ===== Promotions saisonnières ===== */}
      <section className="home-section">
        <div className="container">
          <div className="section-header">
            <div>
              <h2 className="section-title">Promotions saisonnières</h2>
              <p className="section-subtitle">Les offres de l’hiver sur une sélection de tours.</p>
            </div>
            <Link to="/articles/" className="link-arrow">
              Voir toutes les offres <span className="arrow">→</span>
            </Link>
          </div>

          <div className="promo-grid">
            {/* Bandeau sombre à gauche */}
            <div className="promo-banner">
              <span className="pill pill-small">Offres limitées</span>
              <h3 className="promo-banner-title">Promotions d’hiver</h3>
              <p className="promo-banner-text">
                Jusqu’à -20 % sur une sélection de tours prêtes à l’emploi.
              </p>
              <Link to="/articles/" className="button button-primary promo-banner-button">
                Voir les offres
              </Link>
            </div>

            {promoProducts.map((product) => (
              <ProductCard key={product.id} product={product} badge={discountLabel(product)} />
            ))}
          </div>
        </div>
      </section>

      {/* ===== Les meilleurs produits (carrousel) ===== */}
      <section className="home-section home-section-gray">
        <div className="container">
          <h2 className="section-title">Les meilleurs produits</h2>
          <p className="section-subtitle">
            Nos meilleures ventes et les configurations les mieux notées par nos clients.
          </p>
          <BestProductsCarousel products={bestProducts} />
        </div>
      </section>
    </>
  );
}
