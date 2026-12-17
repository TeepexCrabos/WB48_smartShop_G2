import { useEffect } from "react";
import { Link } from "react-router";
import ProductRow from "../components/ProductRow.tsx";
import ApiMessage from "../components/ApiMessage.tsx";
import OfflineBanner from "../components/OfflineBanner.tsx";
import { currentPrice } from "../data/types.ts";
import type { CustomerLists } from "../data/useCustomerLists.ts";
import { formatPrice } from "../rules/format.ts";
import "../styles/Lists.css";

interface CartPageProps {
  lists: CustomerLists; // panier et liste de souhaits du client (voir data/useCustomerLists.ts)
}

// Panier du client connecté (route « /panier/ »), gardé en base par le back.
// La route n'est ouverte qu'aux clients connectés (voir App.tsx).
export default function CartPage({ lists }: CartPageProps) {
  const { cart, loading, error, offline, refresh, removeFromCart } = lists;

  // À l'ouverture de la page : on relit le panier (prix à jour, configurations incomplètes)
  useEffect(() => refresh(), [refresh]);

  // Règle RG21 : l'achat est refusé si une configuration du panier est incomplète
  const hasIncomplete = cart.lignes.some((config) => config.incomplete);

  // Premier chargement, ou serveur injoignable sans copie dans le navigateur
  if (cart.lignes.length === 0 && (loading || error)) {
    return (
      <section className="list-page">
        <div className="container">
          <h1 className="section-title">Panier</h1>
          <ApiMessage loading={loading} error={error} />
        </div>
      </section>
    );
  }

  if (cart.lignes.length === 0) {
    return (
      <section className="list-page">
        <div className="container">
          <h1 className="section-title">Panier</h1>
          <div className="list-empty">
            <p>Votre panier est vide.</p>
            <Link to="/articles/" className="button button-primary">
              Voir les articles
            </Link>
          </div>
        </div>
      </section>
    );
  }

  return (
    <section className="list-page">
      <div className="container">
        <h1 className="section-title">Panier</h1>
        <p className="section-subtitle">
          {cart.lignes.length} PC dans votre panier
        </p>
        {offline && <OfflineBanner />}

        {/* À gauche : les PC ; à droite : le récapitulatif */}
        <div className="cart-layout">
          <div className="list-items">
            {cart.lignes.map((config, index) => (
              <ProductRow key={config.id} config={config} index={index}>
                <button
                  className="button button-secondary button-small"
                  onClick={() => removeFromCart(config.id)}
                  disabled={offline}
                >
                  Retirer
                </button>
              </ProductRow>
            ))}
          </div>

          <aside className="cart-summary">
            <h2 className="cart-summary-title">Récapitulatif</h2>
            {/* Une ligne par PC : nom et prix actuel */}
            {cart.lignes.map((config) => (
              <p key={config.id} className="cart-summary-line">
                <span>{config.nom}</span>
                <span>{formatPrice(currentPrice(config))}</span>
              </p>
            ))}
            {/* Total calculé par le back, au prix actuel (RG20) */}
            <p className="cart-summary-total">
              <span>Total</span>
              <span>{formatPrice(cart.total)}</span>
            </p>
            {offline ? (
              // Hors ligne : pas d'achat, le serveur doit confirmer les prix
              <>
                <button className="button button-primary cart-summary-button" disabled>
                  Acheter
                </button>
                <p className="incomplete-text">L'achat reprendra dès le retour du serveur.</p>
              </>
            ) : hasIncomplete ? (
              <>
                <button className="button button-primary cart-summary-button" disabled>
                  Acheter
                </button>
                <p className="incomplete-text">
                  Retirez les configurations incomplètes pour pouvoir acheter.
                </p>
              </>
            ) : (
              <Link to="/panier/achat/" className="button button-primary cart-summary-button">
                Acheter
              </Link>
            )}
            <p className="cart-summary-note">Montage et tests compris pour chaque PC.</p>
          </aside>
        </div>
      </div>
    </section>
  );
}
