import { useState } from "react";
import { Navigate, Route, Routes, useLocation } from "react-router";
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
  // Client connecté, ou null si personne n'est connecté.
  // Rempli par la page Connexion (connexion simulée en attendant le back).
  // Il n'est pas encore sauvegardé : recharger la page déconnecte le client.
  const [user, setUser] = useState<User | null>(null);

  // Panier et liste de souhaits : les identifiants des PC choisis.
  // Gardés ici (dans App) car plusieurs pages et le header en ont besoin.
  // Pour l'instant ils sont perdus au rechargement de la page
  // (la sauvegarde dans le navigateur viendra avec la règle métier 5).
  const [cartIds, setCartIds] = useState<number[]>([]);
  const [wishlistIds, setWishlistIds] = useState<number[]>([]);

  // Règle métier 2 : pas de doublon, on n'ajoute un PC que s'il n'y est pas déjà
  function addToCart(id: number) {
    if (!cartIds.includes(id)) {
      setCartIds([...cartIds, id]);
    }
  }

  function addToWishlist(id: number) {
    if (!wishlistIds.includes(id)) {
      setWishlistIds([...wishlistIds, id]);
    }
  }

  // Retrait : on garde tous les identifiants sauf celui du PC retiré
  function removeFromCart(id: number) {
    setCartIds(cartIds.filter((cartId) => cartId !== id));
  }

  function removeFromWishlist(id: number) {
    setWishlistIds(wishlistIds.filter((wishlistId) => wishlistId !== id));
  }

  // Règle métier 4 : achat simulé terminé, les PC achetés sont retirés
  // du panier ET de la liste de souhaits
  function completePurchase(purchasedIds: number[]) {
    setCartIds(cartIds.filter((id) => !purchasedIds.includes(id)));
    setWishlistIds(wishlistIds.filter((id) => !purchasedIds.includes(id)));
  }

  // Redirection vers la connexion, pour les pages réservées aux clients connectés.
  // « state » garde l'adresse demandée (ex. /panier/) : après la connexion,
  // le client y est renvoyé.
  const location = useLocation();
  const toLogin = <Navigate to="/connexion/" replace state={{ from: location.pathname }} />;

  return (
    <>
      <Header user={user} cartCount={cartIds.length} />

      <main className="main">
        {/* Toutes les routes se terminent par « / » (règle du projet) */}
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route
            path="/articles/"
            element={
              <ArticlesPage
                user={user}
                cartIds={cartIds}
                wishlistIds={wishlistIds}
                onAddToCart={addToCart}
                onAddToWishlist={addToWishlist}
              />
            }
          />
          <Route
            path="/articles/:id/"
            element={
              <ArticleDetailPage
                user={user}
                cartIds={cartIds}
                wishlistIds={wishlistIds}
                onAddToCart={addToCart}
                onAddToWishlist={addToWishlist}
              />
            }
          />
          <Route path="/chatbot/" element={<ChatbotPage />} />

          {/* Réservées aux clients connectés (règle métier 1) */}
          <Route
            path="/liste-de-souhaits/"
            element={
              user ? (
                <WishlistPage
                  cartIds={cartIds}
                  wishlistIds={wishlistIds}
                  onAddToCart={addToCart}
                  onRemoveFromWishlist={removeFromWishlist}
                />
              ) : (
                toLogin
              )
            }
          />
          <Route
            path="/panier/"
            element={
              user ? <CartPage cartIds={cartIds} onRemoveFromCart={removeFromCart} /> : toLogin
            }
          />
          <Route
            path="/panier/achat/"
            element={
              user ? (
                <CheckoutPage cartIds={cartIds} onPurchaseComplete={completePurchase} />
              ) : (
                toLogin
              )
            }
          />

          <Route path="/connexion/" element={<LoginPage user={user} onLogin={setUser} />} />
          <Route path="/inscription/" element={<SignupPage />} />
        </Routes>
      </main>
    </>
  );
}
