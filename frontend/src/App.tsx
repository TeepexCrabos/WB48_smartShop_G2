import { startTransition, useEffect, useState, type ReactNode } from "react";
import { Navigate, Route, Routes, useLocation, useNavigate } from "react-router";
import Header from "./components/Header.tsx";
import { readUser, saveUser, SESSION_EXPIRED, SESSION_EXPIRED_EVENT, USER_STORAGE_KEY } from "./data/api.ts";
import { logout as logoutOnServer } from "./data/auth.ts";
import { useCustomerLists } from "./data/useCustomerLists.ts";
import type { User } from "./data/User.ts";
import HomePage from "./pages/HomePage.tsx";
import ArticlesPage from "./pages/ArticlesPage.tsx";
import ArticleDetailPage from "./pages/ArticleDetailPage.tsx";
import ChatbotPage from "./pages/ChatbotPage.tsx";
import WishlistPage from "./pages/WishlistPage.tsx";
import CartPage from "./pages/CartPage.tsx";
import CheckoutPage from "./pages/CheckoutPage.tsx";
import OrdersPage from "./pages/OrdersPage.tsx";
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
  // Gardé dans localStorage : il reste au rechargement de la page et dans un nouvel onglet,
  // jusqu'à la déconnexion ou la fin de la session du back (7 jours sans visite).
  // Pas de useLocalStorage ici : il réécrit la valeur au chargement, et un onglet pourrait
  // remettre un vieux jeton à la place de celui qu'un autre onglet vient de renouveler.
  // On n'écrit donc (saveUser) qu'à la connexion et à la déconnexion.
  const [savedUser, setUser] = useState<User | null>(readUser);
  // Un client sauvegardé par une ancienne version du site n'a pas de jeton :
  // on le considère comme déconnecté (il lui suffit de se reconnecter).
  const user = savedUser?.token ? savedUser : null;

  // Panier et liste de souhaits du client connecté, gardés en base par le back.
  // Une copie reste dans le navigateur, sous l'e-mail du client, pour la règle 5
  // (affichage hors connexion). Voir data/useCustomerLists.ts.
  // L'e-mail (login) est mis en minuscules : « Lea@Mail.fr » et « lea@mail.fr » sont le même client.
  const email = user ? user.login.toLowerCase() : null;
  const lists = useCustomerLists(email);
  // Identifiants des PC de chaque liste : boutons « Déjà au panier », « Dans la liste »
  const cartIds = lists.cart.lignes.map((config) => config.id);
  const wishlistIds = lists.wishlist.map((config) => config.id);

  // Session expirée (évènement envoyé par data/api.ts) : on oublie le client et on affiche le message.
  // Les pages réservées (panier, commandes, admin...) renvoient alors toutes seules vers
  // /connexion/, et le client revient sur sa page après la connexion.
  const [sessionExpired, setSessionExpired] = useState(false);
  useEffect(() => {
    function handleSessionExpired() {
      saveUser(null);
      setUser(null);
      setSessionExpired(true);
    }
    window.addEventListener(SESSION_EXPIRED_EVENT, handleSessionExpired);
    return () => window.removeEventListener(SESSION_EXPIRED_EVENT, handleSessionExpired);
  }, []);

  // Connexion ou déconnexion dans un autre onglet : on fait pareil dans celui-ci.
  // Le navigateur envoie l'évènement « storage » aux autres onglets quand localStorage change
  // (key vaut null quand tout le stockage est vidé).
  useEffect(() => {
    function handleStorage(event: StorageEvent) {
      if (event.key !== USER_STORAGE_KEY && event.key !== null) return;
      const otherTabUser = readUser();
      setUser(otherTabUser);
      if (otherTabUser) setSessionExpired(false);
    }
    window.addEventListener("storage", handleStorage);
    return () => window.removeEventListener("storage", handleStorage);
  }, []);

  // Connexion ou création de compte réussie
  function connect(connectedUser: User) {
    setSessionExpired(false);
    saveUser(connectedUser);
    setUser(connectedUser);
  }

  // Message affiché sous le menu : session expirée, ou erreur d'un ajout ou d'un retrait
  // (ex. serveur injoignable, configuration incomplète)
  const alertMessage = sessionExpired ? SESSION_EXPIRED : lists.actionError;
  function closeAlert() {
    setSessionExpired(false);
    lists.clearActionError();
  }

  const navigate = useNavigate();

  // Déconnexion : on revient à l'accueil et on oublie le client.
  // Son panier et sa liste de souhaits restent sauvegardés sous son e-mail :
  // ils reviennent à sa connexion suivante.
  function logout() {
    // Prévient le back (annule le cookie de session), sans attendre sa réponse
    void logoutOnServer();
    saveUser(null);
    navigate("/");
    // react-router applique le changement de page dans une « transition » React
    // (un peu plus tard). Si on effaçait le client tout de suite, la page en cours
    // (ex. /panier/) s'afficherait un instant sans client et redirigerait vers
    // /connexion/. Dans la même transition, les deux changements arrivent ensemble.
    startTransition(() => setUser(null));
  }

  // Règle métier 2 : pas de doublon. Le back n'ajoute pas un PC déjà présent,
  // et les boutons sont grisés (« Déjà au panier »).
  // Règle 4 (achat) : le back retire lui-même les PC achetés de la liste de souhaits.
  const { addToCart, addToWishlist } = lists;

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
        {alertMessage && (
          <div className="action-error" role="alert">
            <div className="container action-error-inner">
              <span>{alertMessage}</span>
              <button className="action-error-close" onClick={closeAlert} aria-label="Fermer le message">
                ×
              </button>
            </div>
          </div>
        )}

        {/* Toutes les routes se terminent par « / » (règle du projet) */}
        <Routes>
          <Route
            path="/"
            element={
              <HomePage
                user={user}
                cartIds={cartIds}
                wishlistIds={wishlistIds}
                onAddToCart={addToCart}
                onAddToWishlist={addToWishlist}
              />
            }
          />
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
          <Route
            path="/chatbot/"
            element={
              <ChatbotPage
                user={user}
                cartIds={cartIds}
                wishlistIds={wishlistIds}
                onAddToCart={addToCart}
                onAddToWishlist={addToWishlist}
              />
            }
          />

          {/* Réservées aux clients connectés (règle métier 1) */}
          <Route
            path="/souhaits/"
            element={
              user ? (
                <WishlistPage lists={lists} cartIds={cartIds} />
              ) : (
                toLogin
              )
            }
          />
          <Route
            path="/panier/"
            element={
              user ? (
                <CartPage lists={lists} />
              ) : toLogin
            }
          />
          <Route path="/commandes/" element={user ? <OrdersPage /> : toLogin} />
          <Route
            path="/panier/achat/"
            element={
              user ? (
                <CheckoutPage lists={lists} />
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

          <Route path="/connexion/" element={<LoginPage user={user} onLogin={connect} />} />
          <Route path="/inscription/" element={<SignupPage user={user} onSignup={connect} />} />
        </Routes>
      </main>
    </>
  );
}
