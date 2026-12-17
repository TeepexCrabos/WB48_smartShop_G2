import { useEffect } from "react";
import { Link } from "react-router";
import ProductRow from "../components/ProductRow.tsx";
import ApiMessage from "../components/ApiMessage.tsx";
import OfflineBanner from "../components/OfflineBanner.tsx";
import type { CustomerLists } from "../data/useCustomerLists.ts";
import "../styles/Lists.css";

interface WishlistPageProps {
  lists: CustomerLists; // panier et liste de souhaits du client (voir data/useCustomerLists.ts)
  cartIds: number[];    // PC déjà au panier (bouton grisé « Déjà au panier »)
}

// Liste de souhaits du client connecté (route « /souhaits/ »), gardée en base par le back.
// La route n'est ouverte qu'aux clients connectés (voir App.tsx).
export default function WishlistPage({ lists, cartIds }: WishlistPageProps) {
  const { wishlist, loading, error, offline, refresh, addToCart, removeFromWishlist } = lists;

  // À l'ouverture de la page : on relit la liste (prix à jour, configurations incomplètes)
  useEffect(() => refresh(), [refresh]);

  return (
    <section className="list-page">
      <div className="container">
        <h1 className="section-title">Liste de souhaits</h1>

        {wishlist.length === 0 && (loading || error) ? (
          // Premier chargement, ou serveur injoignable sans copie dans le navigateur
          <ApiMessage loading={loading} error={error} />
        ) : wishlist.length === 0 ? (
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
              {wishlist.length} PC dans votre liste
            </p>
            {offline && <OfflineBanner />}

            <div className="list-items">
              {wishlist.map((config, index) => {
                const inCart = cartIds.includes(config.id);
                // Texte du bouton : RG16 (incomplète) passe avant la règle 2 (déjà au panier)
                let cartLabel = "Ajouter au panier";
                if (config.incomplete) cartLabel = "Indisponible";
                else if (inCart) cartLabel = "Déjà au panier";
                return (
                  <ProductRow key={config.id} config={config} index={index}>
                    {/* Règle métier 3 : l'ajout au panier ne retire pas le PC de la liste.
                        Règle métier 2 : bouton grisé si le PC est déjà au panier.
                        Règle RG16 : grisé aussi si la configuration est incomplète.
                        Hors ligne (règle 5) : tous les boutons sont grisés. */}
                    <button
                      className="button button-primary button-small"
                      onClick={() => addToCart(config.id)}
                      disabled={offline || inCart || config.incomplete}
                    >
                      {cartLabel}
                    </button>
                    <button
                      className="button button-secondary button-small"
                      onClick={() => removeFromWishlist(config.id)}
                      disabled={offline}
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
