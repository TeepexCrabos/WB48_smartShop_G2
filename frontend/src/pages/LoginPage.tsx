import { useState, type FormEvent } from "react";
import { Link, Navigate, useLocation, useNavigate } from "react-router";
import type { User } from "../data/User.ts";
import { ApiError } from "../data/api.ts";
import { login } from "../data/auth.ts";
import { EMAIL_FORMAT } from "../rules/validation.ts";
import "../styles/Login.css";

interface LoginPageProps {
  user: User | null;
  onLogin: (user: User) => void;
}

// Formulaire de connexion (route « /connexion/ »).
// Le back vérifie l'e-mail et le mot de passe (POST /api/auth/login) et renvoie un jeton.
export default function LoginPage({ user, onLogin }: LoginPageProps) {
  const navigate = useNavigate();
  const location = useLocation();

  // Page à rouvrir après la connexion : celle d'où vient le client (ex. /panier/),
  // sinon l'accueil
  const from: string = location.state?.from ?? "/";

  // Valeurs des champs : chaque saisie met à jour l'état (champs « contrôlés »)
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");

  // Messages d'erreur à afficher sous les champs (vides = pas d'erreur)
  const [emailError, setEmailError] = useState("");
  const [passwordError, setPasswordError] = useState("");
  // Message du back (ex. « Identifiants invalides ») ou serveur injoignable
  const [formError, setFormError] = useState("");
  // Vrai pendant l'envoi au back : le bouton est grisé pour éviter un double envoi
  const [sending, setSending] = useState(false);

  // Déjà connecté : rien à faire ici, on renvoie vers la page demandée
  if (user) {
    return <Navigate to={from} replace />;
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    // Empêche le navigateur de recharger la page à l'envoi du formulaire
    event.preventDefault();

    // Vérification des champs, avec des messages écrits pour le client
    let newEmailError = "";
    if (email.trim() === "") {
      newEmailError = "L’e-mail est obligatoire.";
    } else if (!EMAIL_FORMAT.test(email.trim())) {
      newEmailError = "L’e-mail n’est pas valide (exemple : lea.martin@mail.fr).";
    }
    const newPasswordError = password === "" ? "Le mot de passe est obligatoire." : "";

    setEmailError(newEmailError);
    setPasswordError(newPasswordError);

    // Au moins une erreur : on reste sur le formulaire
    if (newEmailError || newPasswordError) return;

    // Envoi au back ; « await » attend sa réponse avant de continuer
    setFormError("");
    setSending(true);
    try {
      const connectedUser = await login(email, password);
      onLogin(connectedUser);
      // Retour à la page demandée ; « replace » évite de revenir sur la connexion
      // avec le bouton « Précédent » du navigateur
      navigate(from, { replace: true });
    } catch (error) {
      setFormError(error instanceof ApiError ? error.message : "La connexion a échoué.");
      setSending(false);
    }
  }

  return (
    <section className="login">
      <div className="login-card">
        <h1 className="login-title">Connexion</h1>
        <p className="login-subtitle">
          Connectez-vous pour utiliser votre panier et votre liste de souhaits.
        </p>

        {/* noValidate : on affiche nos propres messages au lieu de ceux du navigateur */}
        <form className="login-form" onSubmit={handleSubmit} noValidate>
          <label className="field">
            <span className="field-label">E-mail</span>
            <input
              type="email"
              className={emailError ? "field-input field-input-error" : "field-input"}
              value={email}
              onChange={(event) => {
                setEmail(event.target.value);
                setEmailError(""); // le client corrige : on efface le message
                setFormError("");
              }}
              autoComplete="email"
              placeholder="lea.martin@mail.fr"
            />
            {emailError && <span className="field-error">{emailError}</span>}
          </label>

          <label className="field">
            <span className="field-label">Mot de passe</span>
            <input
              type="password"
              className={passwordError ? "field-input field-input-error" : "field-input"}
              value={password}
              onChange={(event) => {
                setPassword(event.target.value);
                setPasswordError(""); // le client corrige : on efface le message
                setFormError("");
              }}
              autoComplete="current-password"
            />
            {passwordError && <span className="field-error">{passwordError}</span>}
          </label>

          {/* Erreur renvoyée par le back */}
          {formError && (
            <p className="form-error" role="alert">
              {formError}
            </p>
          )}

          <button type="submit" className="button button-primary login-button" disabled={sending}>
            {sending ? "Connexion…" : "Se connecter"}
          </button>
        </form>

        <p className="login-signup">
          Pas encore de compte ?{" "}
          {/* On transmet la page demandée : après l'inscription, le client y reviendra */}
          <Link to="/inscription/" state={{ from }}>
            Créer un compte
          </Link>
        </p>

      </div>
    </section>
  );
}
