import { api } from "./api.ts";
import type { TokenResponse } from "./types.ts";
import type { User } from "./User.ts";

// Connexion : POST /api/auth/login avec l'e-mail (« login » pour le back) et le mot de passe.
// Renvoie le client connecté, avec son jeton. En cas d'échec, api() lance une ApiError
// avec le message du back (ex. « Identifiants invalides », compte désactivé).
export async function login(email: string, password: string): Promise<User> {
  const response = await api<TokenResponse>("/auth/login/", {
    method: "POST",
    body: { login: email.trim(), motDePasse: password },
  });
  return {
    login: response.login,
    prenom: response.prenom,
    role: response.role,
    token: response.token,
  };
}

// Déconnexion côté serveur : POST /api/auth/logout.
// À la connexion, le back a aussi posé un cookie de session (valable 7 jours, illisible
// par le JavaScript) qui permet d'obtenir un nouveau jeton. Ce cookie doit être annulé,
// sinon une autre personne sur le même navigateur pourrait encore s'en servir.
// Si le serveur ne répond pas, on déconnecte quand même le client dans le navigateur.
export async function logout(): Promise<void> {
  try {
    await api("/auth/logout/", { method: "POST" });
  } catch {
    // rien à faire : le client est déconnecté de toute façon
  }
}

// Création de compte : POST /api/auth/register (le back crée un compte CLIENT).
// Il ne renvoie pas de jeton : on se connecte ensuite avec login().
// Erreurs : 400 (champ refusé par le back) ou 409 (e-mail déjà utilisé).
export async function register(account: {
  nom: string;
  prenom: string;
  email: string;
  motDePasse: string;
}): Promise<void> {
  await api("/auth/register/", { method: "POST", body: account });
}
