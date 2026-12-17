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
const SERVER_DOWN = "Le serveur ne répond pas pour le moment. Réessayez dans un instant.";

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

// Appelle le back et renvoie la réponse JSON.
//   path    : adresse après « /api », ex. « /configs/3 »
//   options : méthode, corps... comme pour fetch ; « body » est un objet, transformé en JSON ici
// Exemple : const config = await api<ConfigDetail>("/configs/3");
export async function api<T>(
  path: string,
  options: { method?: string; body?: unknown } = {},
): Promise<T> {
  const headers: Record<string, string> = {};
  if (options.body !== undefined) headers["Content-Type"] = "application/json";

  // Client connecté : on ajoute son jeton, comme le demande le back (Authorization: Bearer ...)
  const token = readToken();
  if (token) headers["Authorization"] = `Bearer ${token}`;

  let response: Response;
  try {
    response = await fetch("/api" + path, {
      method: options.method ?? "GET",
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
    });
  } catch {
    // fetch échoue sans réponse : réseau coupé ou serveur injoignable
    throw new ApiError(0, SERVER_DOWN);
  }

  if (!response.ok) {
    // 500 et plus : erreur du serveur, ou back arrêté (le proxy répond alors à sa place)
    if (response.status >= 500) throw new ApiError(response.status, SERVER_DOWN);
    // 400, 401, 404, 409... : le back renvoie un message en texte, écrit pour le client
    const message = (await response.text()).trim();
    throw new ApiError(response.status, message || `Erreur ${response.status}`);
  }

  // Réponse sans contenu (ex. 204) : rien à lire
  const text = await response.text();
  return (text === "" ? undefined : JSON.parse(text)) as T;
}
