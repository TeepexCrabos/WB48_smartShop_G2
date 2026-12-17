import { useState } from "react";
import { Navigate, Route, Routes } from "react-router";
import Header from "./components/Header.tsx";
import type { User } from "./types/User.ts";
import HomePage from "./pages/HomePage.tsx";
import ArticlesPage from "./pages/ArticlesPage.tsx";
import ArticleDetailPage from "./pages/ArticleDetailPage.tsx";
import ChatbotPage from "./pages/ChatbotPage.tsx";
import WishlistPage from "./pages/WishlistPage.tsx";
import CartPage from "./pages/CartPage.tsx";
import CheckoutPage from "./pages/CheckoutPage.tsx";
import LoginPage from "./pages/LoginPage.tsx";
import SignupPage from "./pages/SignupPage.tsx";

export default function App() {
  // Connexion simulée en attendant le back : null = personne n'est connecté.
  // Pour tester l'affichage « connecté », remplacer null par
  // { firstName: "Jean", lastName: "Dupont" }.
  const [user] = useState<User | null>(null);

  // Nombre d'articles au panier : 0 tant que le panier n'existe pas.
  const [cartCount] = useState(0);

  // Redirection vers la connexion, pour les pages réservées aux clients connectés
  const toLogin = <Navigate to="/connexion/" replace />;

  return (
    <>
      <Header user={user} cartCount={cartCount} />

      <main className="main">
        {/* Toutes les routes se terminent par « / » (règle du projet) */}
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/articles/" element={<ArticlesPage />} />
          <Route path="/articles/:id/" element={<ArticleDetailPage />} />
          <Route path="/chatbot/" element={<ChatbotPage />} />

          {/* Réservées aux clients connectés (règle métier 1) */}
          <Route path="/liste-de-souhaits/" element={user ? <WishlistPage /> : toLogin} />
          <Route path="/panier/" element={user ? <CartPage /> : toLogin} />
          <Route path="/panier/achat/" element={user ? <CheckoutPage /> : toLogin} />

          <Route path="/connexion/" element={<LoginPage />} />
          <Route path="/inscription/" element={<SignupPage />} />
        </Routes>
      </main>
    </>
  );
}
