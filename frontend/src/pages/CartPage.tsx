import { Link } from "react-router";
import ProductRow from "../components/ProductRow.tsx";
import ApiMessage from "../components/ApiMessage.tsx";
import { currentPrice } from "../data/types.ts";
import { useConfigs } from "../data/useConfigs.ts";
import { formatPrice } from "../rules/format.ts";
import "../styles/Lists.css";

interface CartPageProps {
  cartIds: number[];
  onRemoveFromCart: (id: number) => void;
}

// Panier du client connecté (route « /panier/ »).
// La route n'est ouverte qu'aux clients connectés (voir App.tsx).
export default function CartPage({ cartIds, onRemoveFromCart }: CartPageProps) {
  // Les PC du panier, lus dans le back (prix actuel, promotion, configuration incomplète)
  const { configs: cartProducts, error, loading } = useConfigs(cartIds);

  // Total : somme des prix actuels (RG20 ; un PC est au plus une fois dans le panier, sans quantité)
  const total = cartProducts.reduce((sum, config) => sum + currentPrice(config), 0);

  // Règle RG21 : l'achat est refusé si une configuration du panier est incomplète
  const hasIncomplete = cartProducts.some((config) => config.incomplete);

  // Chargement en cours, ou serveur injoignable
  if (cartProducts.length === 0 && (loading || error)) {
    return (
      <section className="list-page">
        <div className="container">
          <h1 className="section-title">Panier</h1>
          <ApiMessage loading={loading} error={error} />
        </div>
      </section>
    );
  }

  if (cartProducts.length === 0) {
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
          {cartProducts.length} PC dans votre panier
        </p>

        {/* À gauche : les PC ; à droite : le récapitulatif */}
        <div className="cart-layout">
          <div className="list-items">
            {cartProducts.map((config) => (
              <ProductRow key={config.id} config={config}>
                <button
                  className="button button-secondary button-small"
                  onClick={() => onRemoveFromCart(config.id)}
                >
                  Retirer
                </button>
              </ProductRow>
            ))}
          </div>

          <aside className="cart-summary">
            <h2 className="cart-summary-title">Récapitulatif</h2>
            {/* Une ligne par PC : nom et prix actuel */}
            {cartProducts.map((config) => (
              <p key={config.id} className="cart-summary-line">
                <span>{config.nom}</span>
                <span>{formatPrice(currentPrice(config))}</span>
              </p>
            ))}
            <p className="cart-summary-total">
              <span>Total</span>
              <span>{formatPrice(total)}</span>
            </p>
            {hasIncomplete ? (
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
