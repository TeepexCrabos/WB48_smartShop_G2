// Client connecté, tel que le front le garde pendant la visite.
// Rempli à partir de la réponse de POST /api/auth/login (voir types.ts, TokenResponse).
export interface User {
  login: string;  // l'e-mail du compte (unique, RG1) : sert aussi de clé pour son panier
  prenom: string; // affiché dans le menu
  role: "CLIENT" | "ADMIN";
  token: string;  // jeton JWT, envoyé au back par api() dans l'en-tête Authorization
}
