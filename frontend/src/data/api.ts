import type { User } from "./User.ts";

// ============================================================================
// Accès à l'API du back : une seule fonction, api(), utilisée par toutes les pages.
// Elle évite de recopier partout l'adresse, l'ajout du jeton et la gestion des erreurs.
//
// Les adresses commencent par « /api » sur le même site que le front :
// - en développement (npm run dev), Vite les transmet au back (proxy dans vite.config.ts) ;
// - dans Docker, c'est nginx qui les transmet (docker/nginx.conf).
// Le navigateur ne parle donc qu'à une seule adresse : pas de problème de CORS.
// ============================================================================

// Clé du client connecté dans sessionStorage (voir App.tsx)
export const USER_STORAGE_KEY = "smartshop.user";

// Erreur renvoyée par api() : un message lisible par le client, et le code HTTP
// (0 si le serveur n'a pas répondu du tout)
export class ApiError extends Error {
  status: number;

  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

// Message affiché quand le back ne répond pas (arrêté, redémarrage, réseau coupé)
export const SERVER_DOWN = "Le serveur ne répond pas pour le moment. Réessayez dans un instant.";

// Jeton du client connecté, lu dans le navigateur (null si personne n'est connecté)
function readToken(): string | null {
  try {
    const saved = sessionStorage.getItem(USER_STORAGE_KEY);
    const user = saved ? (JSON.parse(saved) as User | null) : null;
    return user?.token ?? null;
  } catch {
    return null;
  }
}

// Message affiché quand la session est finie (jeton expiré et renouvellement refusé)
export const SESSION_EXPIRED = "Votre session a expiré : reconnectez-vous.";

// Évènement envoyé quand la session est finie. App.tsx l'écoute pour déconnecter le client :
// c'est l'affaire de tout le site, pas seulement de la page qui a fait la demande.
export const SESSION_EXPIRED_EVENT = "smartshop:session-expiree";

// Envoie une requête au back, sans traiter la réponse. null : le serveur n'a pas répondu.
async function send(path: string, method: string, body: unknown, token: string | null) {
  const headers: Record<string, string> = {};
  if (body !== undefined) headers["Content-Type"] = "application/json";
  // Client connecté : on ajoute son jeton, comme le demande le back (Authorization: Bearer ...)
  if (token) headers["Authorization"] = `Bearer ${token}`;
  try {
    return await fetch("/api" + path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    // fetch échoue sans réponse : réseau coupé ou serveur injoignable
    return null;
  }
}

// Renouvellement du jeton. Le jeton JWT ne vit que 15 minutes ; à la connexion, le back
// a aussi posé un cookie de session (7 jours) que le navigateur renvoie tout seul.
// POST /api/auth/refresh échange ce cookie contre un nouveau jeton (et un nouveau cookie).
// Le nouveau jeton remplace l'ancien dans sessionStorage. Renvoie null si le back
// refuse (session finie). Si le serveur ne répond pas, lance une ApiError : la session est
// peut-être encore bonne, le client reste connecté et voit ses listes hors ligne (règle 5).
//
// Un cookie ne sert qu'une fois : si deux pages demandaient un renouvellement en même
// temps, le back croirait à un vol et fermerait la session. On garde donc la demande
// en cours (refreshing) et on la partage.
let refreshing: Promise<string | null> | null = null;

function refreshToken(): Promise<string | null> {
  if (refreshing === null) {
    refreshing = (async () => {
      const response = await send("/auth/refresh/", "POST", undefined, null);
      if (response === null || response.status >= 500) throw new ApiError(response?.status ?? 0, SERVER_DOWN);
      if (!response.ok) return null;
      const { token } = (await response.json()) as { token: string };
      try {
        const saved = sessionStorage.getItem(USER_STORAGE_KEY);
        const user = saved ? (JSON.parse(saved) as User) : null;
        if (user) sessionStorage.setItem(USER_STORAGE_KEY, JSON.stringify({ ...user, token }));
      } catch {
        // stockage bloqué : le nouveau jeton sert quand même pour la requête en cours
      }
      return token;
    })().finally(() => {
      refreshing = null;
    });
  }
  return refreshing;
}

// Appelle le back et renvoie la réponse JSON.
//   path    : adresse après « /api », ex. « /configs/3/ »
//   options : méthode, corps... comme pour fetch ; « body » est un objet, transformé en JSON ici
// Exemple : const config = await api<ConfigDetail>("/configs/3/");
export async function api<T>(
  path: string,
  options: { method?: string; body?: unknown } = {},
): Promise<T> {
  const method = options.method ?? "GET";
  const token = readToken();
  let response = await send(path, method, options.body, token);

  // 401 alors qu'on avait un jeton : il a sans doute expiré. On le renouvelle une fois,
  // puis on refait la même demande. (Pas pour /auth/... : un 401 au login veut dire
  // « mauvais mot de passe », pas « jeton expiré ».)
  if (response?.status === 401 && token && !path.startsWith("/auth/")) {
    const newToken = await refreshToken();
    if (newToken === null) {
      // Jeton différent dans le navigateur : le client s'est reconnecté entre-temps, on n'y touche pas
      if (readToken() === token) window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT));
      throw new ApiError(401, SESSION_EXPIRED);
    }
    response = await send(path, method, options.body, newToken);
  }

  if (response === null) throw new ApiError(0, SERVER_DOWN);

  if (!response.ok) {
    // 500 et plus : erreur du serveur, ou back arrêté (le proxy répond alors à sa place)
    if (response.status >= 500) throw new ApiError(response.status, SERVER_DOWN);
    // 400, 401, 403, 404, 409... : le back renvoie un message en texte, écrit pour le client
    const message = (await response.text()).trim();
    throw new ApiError(response.status, message || `Erreur ${response.status}`);
  }

  // Réponse sans contenu (ex. 204) : rien à lire
  const text = await response.text();
  return (text === "" ? undefined : JSON.parse(text)) as T;
}
