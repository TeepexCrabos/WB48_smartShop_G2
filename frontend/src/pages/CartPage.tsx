import { Link } from "react-router";
import ProductRow from "../components/ProductRow.tsx";
import type { Product } from "../types/Product.ts";
import productsData from "../data/products.json";
import { formatPrice } from "../utils/format.ts";
import "../styles/Lists.css";

// Données de test en attendant le back
const products: Product[] = productsData;

interface CartPageProps {
  cartIds: number[];
  onRemoveFromCart: (id: number) => void;
}

// Panier du client connecté (route « /panier/ »).
// La route n'est ouverte qu'aux clients connectés (voir App.tsx).
export default function CartPage({ cartIds, onRemoveFromCart }: CartPageProps) {
  // Les PC du panier : ceux du catalogue dont l'identifiant est dans le panier
  const cartProducts = products.filter((product) => cartIds.includes(product.id));

  // Total : somme des prix actuels (un PC est au plus une fois dans le panier, sans quantité)
  const total = cartProducts.reduce((sum, product) => sum + product.price, 0);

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
            {cartProducts.map((product) => (
              <ProductRow key={product.id} product={product}>
                <button
                  className="button button-secondary button-small"
                  onClick={() => onRemoveFromCart(product.id)}
                >
                  Retirer
                </button>
              </ProductRow>
            ))}
          </div>

          <aside className="cart-summary">
            <h2 className="cart-summary-title">Récapitulatif</h2>
            {/* Une ligne par PC : nom et prix actuel */}
            {cartProducts.map((product) => (
              <p key={product.id} className="cart-summary-line">
                <span>{product.name}</span>
                <span>{formatPrice(product.price)}</span>
              </p>
            ))}
            <p className="cart-summary-total">
              <span>Total</span>
              <span>{formatPrice(total)}</span>
            </p>
            <Link to="/panier/achat/" className="button button-primary cart-summary-button">
              Acheter
            </Link>
            <p className="cart-summary-note">Montage et tests compris pour chaque PC.</p>
          </aside>
        </div>
      </div>
    </section>
  );
}
