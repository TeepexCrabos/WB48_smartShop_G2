import { useLocation, useNavigate } from "react-router";

interface QuickActionsProps {
  isLoggedIn: boolean;
  inCart: boolean;     // le PC est-il déjà au panier ?
  inWishlist: boolean; // le PC est-il déjà dans la liste de souhaits ?
  onAddToCart: () => void;
  onAddToWishlist: () => void;
}

// Deux petits boutons ronds, en haut à droite de l'image d'une carte (page d'accueil) :
// ajouter au panier et ajouter à la liste de souhaits. Ils n'apparaissent qu'au survol
// de la carte (voir .quick-actions dans ProductCard.css).
// Mêmes règles que les boutons de la page Articles (ProductActions) :
// - règle 1 : sans connexion, ils mènent à la page de connexion ;
// - règle 2 : pas de doublon, bouton grisé avec l'icône pleine si le PC y est déjà.
// Une configuration incomplète (RG16) n'a pas ces boutons : voir HomePage.
export default function QuickActions({
  isLoggedIn,
  inCart,
  inWishlist,
  onAddToCart,
  onAddToWishlist,
}: QuickActionsProps) {
  const navigate = useNavigate();
  const location = useLocation();

  // Sans connexion : page de connexion, puis retour à l'accueil
  function run(action: () => void) {
    if (isLoggedIn) action();
    else navigate("/connexion/", { state: { from: location.pathname } });
  }

  const cartLabel = inCart ? "Déjà au panier" : "Ajouter au panier";
  const wishlistLabel = inWishlist ? "Déjà dans la liste de souhaits" : "Ajouter à la liste de souhaits";

  return (
    <div className="quick-actions">
      <button
        className="quick-action"
        onClick={() => run(onAddToCart)}
        disabled={inCart}
        aria-label={cartLabel}
        title={cartLabel}
      >
        {/* Caddie (déjà au panier : une coche à la place) */}
        <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true">
          {inCart ? (
            <path d="M5 12.5l4.5 4.5L19 7.5" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" />
          ) : (
            <>
              <path d="M2.5 3.5h3l2.4 11.2a1.5 1.5 0 0 0 1.5 1.2h8.3a1.5 1.5 0 0 0 1.5-1.1l1.8-7.3H6.6" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
              <circle cx="10" cy="20" r="1.5" fill="currentColor" />
              <circle cx="17" cy="20" r="1.5" fill="currentColor" />
            </>
          )}
        </svg>
      </button>

      <button
        className="quick-action"
        onClick={() => run(onAddToWishlist)}
        disabled={inWishlist}
        aria-label={wishlistLabel}
        title={wishlistLabel}
      >
        {/* Cœur : plein si le PC est déjà dans la liste */}
        <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true">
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
