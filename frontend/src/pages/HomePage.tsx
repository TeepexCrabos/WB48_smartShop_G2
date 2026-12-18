import { useState, type CSSProperties } from "react";
import { Link } from "react-router";
import ProductCard from "../components/ProductCard.tsx";
import BestProductsCarousel from "../components/BestProductsCarousel.tsx";
import ApiMessage from "../components/ApiMessage.tsx";
import CursorTrail from "../components/CursorTrail.tsx";
import FestiveDecor from "../components/FestiveDecor.tsx";
import Garlands from "../components/Garlands.tsx";
import QuickActions from "../components/QuickActions.tsx";
import type { ConfigResume } from "../data/types.ts";
import type { User } from "../data/User.ts";
import { useApi } from "../data/useApi.ts";
import "../styles/Home.css";

// Onglets du carrousel « Les meilleurs produits » : chacun a sa route dans le back
const TABS = [
  { label: "Meilleures ventes", path: "/configs/meilleures-ventes/?limite=6" },
  { label: "Mieux notées", path: "/configs/mieux-notees/?limite=6" },
];

// Page d'accueil (route « / »), d'après la maquette Figma validée.
// Les PC affichés viennent du back : promotions en cours, meilleures ventes, mieux notées.
interface HomePageProps {
  user: User | null;
  cartIds: number[];     // PC déjà au panier
  wishlistIds: number[]; // PC déjà dans la liste de souhaits
  onAddToCart: (id: number) => void;
  onAddToWishlist: (id: number) => void;
}

export default function HomePage({ user, cartIds, wishlistIds, onAddToCart, onAddToWishlist }: HomePageProps) {
  // Promotions en cours aujourd'hui (3 au maximum sur l'accueil)
  const promotions = useApi<ConfigResume[]>("/configs/promotions/?limite=3");

  // Onglet choisi dans « Les meilleurs produits » (0 = Meilleures ventes)
  const [tab, setTab] = useState(0);
  const best = useApi<ConfigResume[]>(TABS[tab].path);

  // Plus forte réduction parmi les promotions, pour le texte du bandeau
  const maxDiscount = Math.max(0, ...(promotions.data ?? []).map((config) => config.promoPourcentage ?? 0));

  // Boutons ronds panier et liste de souhaits d'une carte (visibles au survol).
  // Pas de boutons pour une configuration incomplète (RG16) : on ne peut pas l'ajouter.
  function quickActions(config: ConfigResume) {
    if (config.incomplete) return null;
    return (
      <QuickActions
        isLoggedIn={user !== null}
        inCart={cartIds.includes(config.id)}
        inWishlist={wishlistIds.includes(config.id)}
        onAddToCart={() => onAddToCart(config.id)}
        onAddToWishlist={() => onAddToWishlist(config.id)}
      />
    );
  }

  return (
    <>
      {/* ===== Hero : accroche et deux boutons ===== */}
      <section className="hero">
        {/* Traînée de pixels qui suit la souris, derrière le texte et les boutons */}
        <CursorTrail />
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
              <p className="section-subtitle">Les offres du moment sur une sélection de tours.</p>
            </div>
            <Link to="/articles/" className="link-arrow">
              Voir tous les articles <span className="arrow">→</span>
            </Link>
          </div>

          <ApiMessage loading={promotions.loading} error={promotions.error} />

          {promotions.data && promotions.data.length === 0 && (
            <p className="api-message">Aucune promotion en ce moment.</p>
          )}

          {promotions.data && promotions.data.length > 0 && (
            <div className="promo-grid">
              {/* Bandeau sombre à gauche, décoré pour Noël (guirlande, neige, flocons) */}
              <FestiveDecor className="festive-banner">
                <div className="promo-banner">
                  <span className="pill pill-small">Spécial Noël</span>
                  <h3 className="promo-banner-title">Les promos de Noël</h3>
                  <p className="promo-banner-text">
                    Jusqu’à -{maxDiscount}&nbsp;% sur une sélection de tours prêtes à l’emploi :
                    le cadeau parfait à glisser sous le sapin.
                  </p>
                  <Link to="/articles/" className="button button-primary promo-banner-button">
                    Voir les articles
                  </Link>
                </div>
              </FestiveDecor>

              {/* Cartes décorées aussi. C'est l'enveloppe décorée qui apparaît en fondu
                  (card-appear), avec sa neige. */}
              {promotions.data.map((config, index) => (
                <FestiveDecor
                  key={config.id}
                  className="festive-card card-appear"
                  style={{ "--card-index": index } as CSSProperties}
                >
                  <ProductCard config={config} quickActions={quickActions(config)} />
                </FestiveDecor>
              ))}

              {/* Guirlandes : une seule par ligne, qui relie le bandeau et les cartes voisines */}
              <Garlands />
            </div>
          )}
        </div>
      </section>

      {/* ===== Les meilleurs produits (carrousel à onglets) ===== */}
      <section className="home-section home-section-gray">
        <div className="container">
          <h2 className="section-title">Les meilleurs produits</h2>
          <p className="section-subtitle">
            Nos meilleures ventes et les configurations les mieux notées.
          </p>

          {/* Onglets : l'onglet choisi est souligné en cyan */}
          <div className="home-tabs" role="tablist">
            {TABS.map((item, index) => (
              <button
                key={item.label}
                role="tab"
                aria-selected={index === tab}
                className={index === tab ? "home-tab active" : "home-tab"}
                onClick={() => setTab(index)}
              >
                {item.label}
              </button>
            ))}
          </div>

          <ApiMessage loading={best.loading} error={best.error} />
          {best.data && (
            // key : nouveau carrousel à chaque onglet, qui repart du premier groupe
            <BestProductsCarousel key={tab} configs={best.data} renderQuickActions={quickActions} />
          )}
        </div>
      </section>
    </>
  );
}
