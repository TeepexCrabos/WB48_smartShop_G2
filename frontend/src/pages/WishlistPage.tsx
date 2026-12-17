import { Link } from "react-router";
import ProductRow from "../components/ProductRow.tsx";
import type { Product } from "../types/Product.ts";
import productsData from "../data/products.json";
import "../styles/Lists.css";

// Données de test en attendant le back
const products: Product[] = productsData;

interface WishlistPageProps {
  cartIds: number[];
  wishlistIds: number[];
  onAddToCart: (id: number) => void;
  onRemoveFromWishlist: (id: number) => void;
}

// Liste de souhaits du client connecté (route « /liste-de-souhaits/ »).
// La route n'est ouverte qu'aux clients connectés (voir App.tsx).
export default function WishlistPage({
  cartIds,
  wishlistIds,
  onAddToCart,
  onRemoveFromWishlist,
}: WishlistPageProps) {
  // Les PC de la liste : ceux du catalogue dont l'identifiant est dans la liste
  const wishlistProducts = products.filter((product) => wishlistIds.includes(product.id));

  return (
    <section className="list-page">
      <div className="container">
        <h1 className="section-title">Liste de souhaits</h1>

        {wishlistProducts.length === 0 ? (
          // Liste vide : un message et un lien vers le catalogue
          <div className="list-empty">
            <p>Votre liste de souhaits est vide.</p>
            <Link to="/articles/" className="button button-primary">
              Voir les articles
            </Link>
          </div>
        ) : (
          <>
            <p className="section-subtitle">
              {wishlistProducts.length} PC dans votre liste
            </p>

            <div className="list-items">
              {wishlistProducts.map((product) => {
                const inCart = cartIds.includes(product.id);
                return (
                  <ProductRow key={product.id} product={product}>
                    {/* Règle métier 3 : l'ajout au panier ne retire pas le PC de la liste.
                        Règle métier 2 : bouton grisé si le PC est déjà au panier. */}
                    <button
                      className="button button-primary button-small"
                      onClick={() => onAddToCart(product.id)}
                      disabled={inCart}
                    >
                      {inCart ? "Déjà au panier" : "Ajouter au panier"}
                    </button>
                    <button
                      className="button button-secondary button-small"
                      onClick={() => onRemoveFromWishlist(product.id)}
                    >
                      Retirer
                    </button>
                  </ProductRow>
                );
              })}
            </div>
          </>
        )}
      </div>
    </section>
  );
}
