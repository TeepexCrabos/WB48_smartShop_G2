import { api } from "./api.ts";
import type { TokenResponse } from "./types.ts";
import type { User } from "./User.ts";

// Connexion : POST /api/auth/login avec l'e-mail (« login » pour le back) et le mot de passe.
// Renvoie le client connecté, avec son jeton. En cas d'échec, api() lance une ApiError
// avec le message du back (ex. « Identifiants invalides », compte désactivé).
export async function login(email: string, password: string): Promise<User> {
  const response = await api<TokenResponse>("/auth/login", {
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

// Création de compte : POST /api/auth/register (le back crée un compte CLIENT).
// Il ne renvoie pas de jeton : on se connecte ensuite avec login().
// Erreurs : 400 (champ refusé par le back) ou 409 (e-mail déjà utilisé).
export async function register(account: {
  nom: string;
  prenom: string;
  email: string;
  motDePasse: string;
}): Promise<void> {
  await api("/auth/register", { method: "POST", body: account });
}
