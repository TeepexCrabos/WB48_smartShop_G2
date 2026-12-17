import { startTransition, type ReactNode } from "react";
import { Navigate, Route, Routes, useLocation, useNavigate } from "react-router";
import Header from "./components/Header.tsx";
import { useLocalStorage } from "./data/useLocalStorage.ts";
import { USER_STORAGE_KEY } from "./data/api.ts";
import { logout as logoutOnServer } from "./data/auth.ts";
import type { User } from "./data/User.ts";
import HomePage from "./pages/HomePage.tsx";
import ArticlesPage from "./pages/ArticlesPage.tsx";
import ArticleDetailPage from "./pages/ArticleDetailPage.tsx";
import ChatbotPage from "./pages/ChatbotPage.tsx";
import WishlistPage from "./pages/WishlistPage.tsx";
import CartPage from "./pages/CartPage.tsx";
import CheckoutPage from "./pages/CheckoutPage.tsx";
import LoginPage from "./pages/LoginPage.tsx";
import SignupPage from "./pages/SignupPage.tsx";
import AdminPiecesPage from "./pages/AdminPiecesPage.tsx";
import AdminPieceFormPage from "./pages/AdminPieceFormPage.tsx";
import AdminConfigsPage from "./pages/AdminConfigsPage.tsx";
import AdminConfigFormPage from "./pages/AdminConfigFormPage.tsx";
import AdminOrdersPage from "./pages/AdminOrdersPage.tsx";
import AdminUsersPage from "./pages/AdminUsersPage.tsx";

export default function App() {
  // Client connecté (avec son jeton), ou null si personne n'est connecté.
  // Rempli par les pages Connexion et Créer un compte, avec la réponse du back.
  // Gardé dans sessionStorage : il reste au rechargement de la page,
  // et disparaît à la fermeture de l'onglet (le jeton du back expire de toute façon).
  const [savedUser, setUser] = useLocalStorage<User | null>(USER_STORAGE_KEY, null, sessionStorage);
  // Un client sauvegardé par une ancienne version du site n'a pas de jeton :
  // on le considère comme déconnecté (il lui suffit de se reconnecter).
  const user = savedUser?.token ? savedUser : null;

  // Règle métier 5 : panier et liste de souhaits sont sauvegardés dans le navigateur
  // (localStorage) : ils survivent au rechargement de la page et à la fermeture du navigateur.

  // Panier et liste de souhaits : les identifiants des PC choisis.
  // Une clé par e-mail : chaque client retrouve les siens, et un autre compte
  // connecté dans le même navigateur ne les voit pas.
  // Plus tard, ces listes viendront de la base de données (API du back).
  // Personne de connecté : clé null, rien n'est lu ni écrit.
  // L'e-mail (login) est mis en minuscules : « Lea@Mail.fr » et « lea@mail.fr » sont le même client.
  const email = user?.login.toLowerCase();
  const [cartIds, setCartIds] = useLocalStorage<number[]>(email ? `smartshop.cart.${email}` : null, []);
  const [wishlistIds, setWishlistIds] = useLocalStorage<number[]>(
    email ? `smartshop.wishlist.${email}` : null,
    [],
  );
  // Copie des fiches des PC (nom, prix, image...) : sert à afficher le panier et la liste
  // de souhaits quand le serveur ne répond pas (règle 5, mémoire hors connexion)
  const cacheKey = email ? `smartshop.cache.${email}` : null;

  const navigate = useNavigate();

  // Déconnexion : on revient à l'accueil et on oublie le client.
  // Son panier et sa liste de souhaits restent sauvegardés sous son e-mail :
  // ils reviennent à sa connexion suivante.
  function logout() {
    // Prévient le back (annule le cookie de session), sans attendre sa réponse
    void logoutOnServer();
    navigate("/");
    // react-router applique le changement de page dans une « transition » React
    // (un peu plus tard). Si on effaçait le client tout de suite, la page en cours
    // (ex. /panier/) s'afficherait un instant sans client et redirigerait vers
    // /connexion/. Dans la même transition, les deux changements arrivent ensemble.
    startTransition(() => setUser(null));
  }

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

  // Écrans d'administration : connexion obligatoire, puis rôle ADMIN obligatoire.
  // Un client connecté est renvoyé à l'accueil (le back refuserait de toute façon : 403).
  function adminOnly(page: ReactNode) {
    if (!user) return toLogin;
    if (user.role !== "ADMIN") return <Navigate to="/" replace />;
    return page;
  }

  return (
    <>
      <Header user={user} cartCount={cartIds.length} onLogout={logout} />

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
            path="/souhaits/"
            element={
              user ? (
                <WishlistPage
                  cartIds={cartIds}
                  wishlistIds={wishlistIds}
                  cacheKey={cacheKey}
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
              user ? (
                <CartPage cartIds={cartIds} cacheKey={cacheKey} onRemoveFromCart={removeFromCart} />
              ) : toLogin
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

          {/* Réservées aux administrateurs */}
          <Route path="/admin/" element={adminOnly(<Navigate to="/admin/pieces/" replace />)} />
          <Route path="/admin/pieces/" element={adminOnly(<AdminPiecesPage />)} />
          <Route path="/admin/pieces/nouvelle/" element={adminOnly(<AdminPieceFormPage />)} />
          <Route path="/admin/pieces/:id/" element={adminOnly(<AdminPieceFormPage />)} />
          <Route path="/admin/configs/" element={adminOnly(<AdminConfigsPage />)} />
          <Route path="/admin/configs/nouvelle/" element={adminOnly(<AdminConfigFormPage />)} />
          <Route path="/admin/configs/:id/" element={adminOnly(<AdminConfigFormPage />)} />
          <Route path="/admin/commandes/" element={adminOnly(<AdminOrdersPage />)} />
          <Route
            path="/admin/utilisateurs/"
            element={adminOnly(<AdminUsersPage currentLogin={user?.login ?? ""} />)}
          />

          <Route path="/connexion/" element={<LoginPage user={user} onLogin={setUser} />} />
          <Route path="/inscription/" element={<SignupPage user={user} onSignup={setUser} />} />
        </Routes>
      </main>
    </>
  );
}
