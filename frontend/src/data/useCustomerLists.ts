import { useCallback, useEffect, useState } from "react";
import { api, ApiError } from "./api.ts";
import type { Commande, ConfigResume, Panier } from "./types.ts";
import { useLocalStorage } from "./useLocalStorage.ts";

// ============================================================================
// Panier et liste de souhaits du client connecté, gardés par le back :
//   GET    /api/panier/          · POST /api/panier/{id}/       · DELETE /api/panier/{id}/
//   POST   /api/panier/valider/  (achat : le panier devient une commande)
//   GET    /api/liste-souhaits/  · POST /api/liste-souhaits/{id}/ · DELETE /api/liste-souhaits/{id}/
//
// Règle 5 (mémoire hors connexion) : chaque liste reçue est aussi copiée dans le
// navigateur (localStorage, une clé par e-mail). Si le serveur ne répond pas, on affiche
// cette copie (offline = true) et les pages grisent les boutons (lecture seule).
// ============================================================================

const EMPTY_CART: Panier = { lignes: [], total: 0 };

// Le serveur n'a pas répondu (0) ou est en panne (500 et plus)
function isServerDown(error: ApiError): boolean {
  return error.status === 0 || error.status >= 500;
}

function toApiError(error: unknown): ApiError {
  return error instanceof ApiError ? error : new ApiError(0, String(error));
}

export interface CustomerLists {
  cart: Panier;
  wishlist: ConfigResume[];
  loading: boolean;        // premier chargement en cours (aucune liste reçue encore)
  error: ApiError | null;  // dernier chargement en échec
  offline: boolean;        // serveur injoignable : les listes viennent de la copie du navigateur
  actionError: string;     // erreur du dernier ajout ou retrait (affichée sous le menu)
  clearActionError: () => void;
  refresh: () => void;     // relit les deux listes dans le back
  addToCart: (id: number) => Promise<void>;
  removeFromCart: (id: number) => Promise<void>;
  addToWishlist: (id: number) => Promise<void>;
  removeFromWishlist: (id: number) => Promise<void>;
  validateCart: () => Promise<Commande>; // lance une ApiError si le back refuse
  afterPurchase: () => void;             // à appeler une fois la confirmation affichée
}

// email : client connecté (en minuscules), ou null si personne n'est connecté
export function useCustomerLists(email: string | null): CustomerLists {
  // Copies dans le navigateur : affichées tout de suite, remplacées par la réponse du back
  const [cart, setCart] = useLocalStorage<Panier>(email ? `smartshop.panier.${email}` : null, EMPTY_CART);
  const [wishlist, setWishlist] = useLocalStorage<ConfigResume[]>(
    email ? `smartshop.souhaits.${email}` : null,
    [],
  );

  const [loading, setLoading] = useState(email !== null);
  const [error, setError] = useState<ApiError | null>(null);
  const [offline, setOffline] = useState(false);
  const [actionError, setActionError] = useState("");

  // Chaque appel à refresh() augmente ce numéro, ce qui relance le chargement ci-dessous.
  // useCallback garde la même fonction d'un affichage à l'autre : une page peut l'appeler
  // dans un useEffect sans le relancer en boucle.
  const [version, setVersion] = useState(0);
  const refresh = useCallback(() => setVersion((v) => v + 1), []);

  // Autre client (ou déconnexion) : on repart de zéro tout de suite
  const [currentEmail, setCurrentEmail] = useState(email);
  if (email !== currentEmail) {
    setCurrentEmail(email);
    setLoading(email !== null);
    setError(null);
    setOffline(false);
    setActionError("");
  }

  // Chargement des deux listes : à la connexion, puis à chaque refresh()
  useEffect(() => {
    if (email === null) return;
    let ignore = false; // réponse arrivée trop tard (autre client entre-temps) : ignorée
    Promise.all([api<Panier>("/panier/"), api<ConfigResume[]>("/liste-souhaits/")])
      .then(([newCart, newWishlist]) => {
        if (ignore) return;
        setCart(newCart);
        setWishlist(newWishlist);
        setError(null);
        setOffline(false);
        setLoading(false);
      })
      .catch((reason: unknown) => {
        if (ignore) return;
        const apiError = toApiError(reason);
        setError(apiError);
        // Serveur injoignable : on garde la copie du navigateur, en lecture seule
        setOffline(isServerDown(apiError));
        setLoading(false);
      });
    return () => {
      ignore = true;
    };
  }, [email, version, setCart, setWishlist]);

  // Ajout ou retrait : appelle le back, puis met la liste à jour avec sa réponse.
  // En cas d'erreur, le message du back s'affiche sous le menu (ex. configuration incomplète).
  async function change(action: () => Promise<void>) {
    setActionError("");
    try {
      await action();
      setOffline(false);
    } catch (reason) {
      const apiError = toApiError(reason);
      if (isServerDown(apiError)) setOffline(true);
      setActionError(apiError.message);
    }
  }

  return {
    cart,
    wishlist,
    loading,
    error,
    offline,
    actionError,
    clearActionError: () => setActionError(""),
    refresh,

    // Le back renvoie le panier à jour
    addToCart: (id) => change(async () => setCart(await api<Panier>(`/panier/${id}/`, { method: "POST" }))),
    removeFromCart: (id) => change(async () => setCart(await api<Panier>(`/panier/${id}/`, { method: "DELETE" }))),

    // Le back ne renvoie rien : on relit la liste
    addToWishlist: (id) =>
      change(async () => {
        await api(`/liste-souhaits/${id}/`, { method: "POST" });
        setWishlist(await api<ConfigResume[]>("/liste-souhaits/"));
      }),
    removeFromWishlist: (id) =>
      change(async () => {
        await api(`/liste-souhaits/${id}/`, { method: "DELETE" });
        setWishlist(await api<ConfigResume[]>("/liste-souhaits/"));
      }),

    // Achat : le back vérifie le panier (RG21), fige les prix payés, et retire les PC
    // achetés de la liste de souhaits (règle 4). La page d'achat affiche la confirmation,
    // puis appelle afterPurchase() pour relire les deux listes (panier vide).
    validateCart: () => api<Commande>("/panier/valider/", { method: "POST" }),
    afterPurchase: () => {
      setCart(EMPTY_CART);
      refresh();
    },
  };
}
