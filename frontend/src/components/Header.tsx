import { NavLink } from "react-router";
import Logo from "./Logo.tsx";
import type { User } from "../types/User.ts";

interface HeaderProps {
  // null quand personne n'est connecté
  user: User | null;
  // Nombre d'articles dans le panier, affiché à côté de l'onglet Panier
  cartCount: number;
}

// NavLink ajoute la classe « active » sur le lien de la page en cours :
// le CSS s'en sert pour souligner l'onglet en cyan.
function navClass({ isActive }: { isActive: boolean }) {
  return isActive ? "nav-link active" : "nav-link";
}

export default function Header({ user, cartCount }: HeaderProps) {
  return (
    <header className="header">
      <Logo />

      <nav className="nav">
        {/* « end » : l'onglet Accueil n'est actif que sur « / » exactement */}
        <NavLink to="/" end className={navClass}>
          Accueil
        </NavLink>
        <NavLink to="/articles/" className={navClass}>
          Articles
        </NavLink>
        <NavLink to="/chatbot/" className={navClass}>
          ChatBot
        </NavLink>

        {/* Liste de souhaits et Panier : seulement si le client est connecté */}
        {user && (
          <>
            <NavLink to="/liste-de-souhaits/" className={navClass}>
              Liste de souhaits
            </NavLink>
            <NavLink to="/panier/" className={navClass}>
              Panier <span className="cart-count">{cartCount}</span>
            </NavLink>
          </>
        )}

        {/* Connecté : nom et prénom du client ; sinon : lien Connexion */}
        {user ? (
          <span className="user-name">
            {user.firstName} {user.lastName}
          </span>
        ) : (
          <NavLink to="/connexion/" className={navClass}>
            Connexion
          </NavLink>
        )}
      </nav>
    </header>
  );
}
