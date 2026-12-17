import { useLocation, useNavigate } from "react-router";

interface ProductActionsProps {
  isLoggedIn: boolean;
  inCart: boolean;      // le PC est-il déjà au panier ?
  inWishlist: boolean;  // le PC est-il déjà dans la liste de souhaits ?
  incomplete: boolean;  // une pièce n'est plus disponible (RG16) : ni panier, ni liste
  onAddToCart: () => void;
  onAddToWishlist: () => void;
}

// Les deux options d'un PC : « Ajouter au panier » et « liste de souhaits ».
// Utilisé sur la page Articles et sur la fiche détaillée.
export default function ProductActions({
  isLoggedIn,
  inCart,
  inWishlist,
  incomplete,
  onAddToCart,
  onAddToWishlist,
}: ProductActionsProps) {
  const navigate = useNavigate();
  const location = useLocation();

  // Règle métier 1 : sans connexion, les boutons mènent à la page de connexion.
  // On transmet l'adresse actuelle (ex. « /articles/?page=2 ») dans « state » :
  // après la connexion, le client reviendra sur cette page.
  function goToLogin() {
    navigate("/connexion/", { state: { from: location.pathname + location.search } });
  }

  function handleCartClick() {
    if (!isLoggedIn) {
      goToLogin();
      return;
    }
    onAddToCart();
  }

  function handleWishlistClick() {
    if (!isLoggedIn) {
      goToLogin();
      return;
    }
    onAddToWishlist();
  }

  // Texte d'aide du cœur (lu par les lecteurs d'écran, affiché au survol)
  let wishlistLabel = "Ajouter à la liste de souhaits";
  if (incomplete) wishlistLabel = "Indisponible : configuration incomplète";
  else if (inWishlist) wishlistLabel = "Déjà dans la liste de souhaits";

  // Texte du bouton panier selon la situation
  let cartLabel = "Ajouter au panier";
  if (incomplete) cartLabel = "Indisponible";
  else if (inCart) cartLabel = "Déjà au panier";

  return (
    <div className="product-actions">
      {/* Règle métier 2 : pas de doublon, le bouton est grisé si le PC est déjà au panier.
          Règle RG16 : grisé aussi si la configuration est incomplète. */}
      <button
        className="button button-primary button-small product-actions-cart"
        onClick={handleCartClick}
        disabled={inCart || incomplete}
      >
        {cartLabel}
      </button>

      {/* Même règle pour la liste de souhaits : cœur plein et grisé si déjà dedans */}
      <button
        className="wishlist-button"
        onClick={handleWishlistClick}
        disabled={inWishlist || incomplete}
        aria-label={wishlistLabel}
        title={wishlistLabel}
      >
        {/* Cœur dessiné en SVG : le caractère ♡ s'affiche trop petit avec la police Inter.
            Rempli (fill) quand le PC est déjà dans la liste, vide sinon. */}
        <svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true">
          <path
            d="M12 20.5s-7.5-4.6-9.3-9.2C1.4 8 3.3 4.5 6.8 4.5c2.1 0 3.6 1.2 5.2 3 1.6-1.8 3.1-3 5.2-3 3.5 0 5.4 3.5 4.1 6.8-1.8 4.6-9.3 9.2-9.3 9.2z"
            fill={inWishlist ? "currentColor" : "none"}
            stroke="currentColor"
            strokeWidth="2"
            strokeLinejoin="round"
          />
        </svg>
      </button>
    </div>
  );
}
