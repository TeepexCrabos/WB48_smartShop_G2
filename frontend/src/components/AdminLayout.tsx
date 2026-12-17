import type { ReactNode } from "react";
import { NavLink } from "react-router";
import "../styles/Admin.css";

// Cadre commun des écrans d'administration : titre et sous-menu, puis l'écran choisi.
// Les routes /admin/... ne sont ouvertes qu'au rôle ADMIN (voir App.tsx).
export default function AdminLayout({ children }: { children: ReactNode }) {
  return (
    <section className="admin">
      <div className="container">
        <h1 className="section-title">Administration</h1>
        <nav className="admin-tabs">
          <NavLink to="/admin/pieces/" className="admin-tab">
            Pièces
          </NavLink>
          <NavLink to="/admin/configs/" className="admin-tab">
            Configurations
          </NavLink>
          <NavLink to="/admin/commandes/" className="admin-tab">
            Commandes
          </NavLink>
          <NavLink to="/admin/utilisateurs/" className="admin-tab">
            Utilisateurs
          </NavLink>
        </nav>
        {children}
      </div>
    </section>
  );
}
