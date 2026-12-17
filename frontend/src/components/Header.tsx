import { Link, NavLink } from "react-router";
import Logo from "./Logo.tsx";
import type { User } from "../data/User.ts";

interface HeaderProps {
  // null quand personne n'est connecté
  user: User | null;
  // Nombre d'articles dans le panier, affiché à côté de l'onglet Panier
  cartCount: number;
  onLogout: () => void;
}

// NavLink ajoute la classe « active » sur le lien de la page en cours :
// le CSS s'en sert pour souligner l'onglet en cyan.
function navClass({ isActive }: { isActive: boolean }) {
  return isActive ? "nav-link active" : "nav-link";
}

export default function Header({ user, cartCount, onLogout }: HeaderProps) {
  return (
    <header className="header">
      <div className="container header-inner">
        {/* À gauche : logo puis onglets */}
        <div className="header-left">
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

            {/* Liste de souhaits, Panier et Mes commandes : seulement si le client est connecté */}
            {user && (
              <>
                <NavLink to="/souhaits/" className={navClass}>
                  Liste de souhaits
                </NavLink>
                <NavLink to="/panier/" className={navClass}>
                  Panier <span className="cart-count">{cartCount}</span>
                </NavLink>
                <NavLink to="/commandes/" className={navClass}>
                  Mes commandes
                </NavLink>
              </>
            )}

            {/* Admin : seulement pour un compte administrateur (rôle ADMIN renvoyé au login) */}
            {user?.role === "ADMIN" && (
              <NavLink to="/admin/" className={navClass}>
                Admin
              </NavLink>
            )}
          </nav>
        </div>

        {/* À droite : prénom et déconnexion du client connecté, sinon bouton Connexion */}
        {user ? (
          <div className="user">
            {/* Le back renvoie le prénom (pas le nom) : initiale dans le cercle, puis prénom */}
            <span className="user-avatar">{user.prenom[0]}</span>
            <span className="user-name">{user.prenom}</span>
            <button className="logout-button" onClick={onLogout}>
              Déconnexion
            </button>
          </div>
        ) : (
          <Link to="/connexion/" className="button button-primary button-small">
            Connexion
          </Link>
        )}
      </div>
    </header>
  );
}
