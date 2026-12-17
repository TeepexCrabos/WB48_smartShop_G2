import { Link } from "react-router";
import ProductRow from "../components/ProductRow.tsx";
import ApiMessage from "../components/ApiMessage.tsx";
import OfflineBanner from "../components/OfflineBanner.tsx";
import { useConfigs } from "../data/useConfigs.ts";
import "../styles/Lists.css";

interface WishlistPageProps {
  cartIds: number[];
  wishlistIds: number[];
  cacheKey: string | null; // copie des fiches dans le navigateur, pour l'affichage hors ligne
  onAddToCart: (id: number) => void;
  onRemoveFromWishlist: (id: number) => void;
}

// Liste de souhaits du client connecté (route « /souhaits/ »).
// La route n'est ouverte qu'aux clients connectés (voir App.tsx).
export default function WishlistPage({
  cartIds,
  wishlistIds,
  cacheKey,
  onAddToCart,
  onRemoveFromWishlist,
}: WishlistPageProps) {
  // Les PC de la liste, lus dans le back (prix actuel, configuration incomplète).
  // offline : le back ne répond pas, on affiche la dernière copie (lecture seule)
  const { configs: wishlistProducts, error, loading, offline } = useConfigs(wishlistIds, cacheKey);

  return (
    <section className="list-page">
      <div className="container">
        <h1 className="section-title">Liste de souhaits</h1>

        {wishlistProducts.length === 0 && (loading || error) ? (
          // Chargement en cours, ou serveur injoignable
          <ApiMessage loading={loading} error={error} />
        ) : wishlistProducts.length === 0 ? (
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
            {offline && <OfflineBanner />}

            <div className="list-items">
              {wishlistProducts.map((config) => {
                const inCart = cartIds.includes(config.id);
                // Texte du bouton : RG16 (incomplète) passe avant la règle 2 (déjà au panier)
                let cartLabel = "Ajouter au panier";
                if (config.incomplete) cartLabel = "Indisponible";
                else if (inCart) cartLabel = "Déjà au panier";
                return (
                  <ProductRow key={config.id} config={config}>
                    {/* Règle métier 3 : l'ajout au panier ne retire pas le PC de la liste.
                        Règle métier 2 : bouton grisé si le PC est déjà au panier.
                        Règle RG16 : grisé aussi si la configuration est incomplète. */}
                    <button
                      className="button button-primary button-small"
                      onClick={() => onAddToCart(config.id)}
                      disabled={offline || inCart || config.incomplete}
                    >
                      {cartLabel}
                    </button>
                    <button
                      className="button button-secondary button-small"
                      onClick={() => onRemoveFromWishlist(config.id)}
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
