import { useState, type FormEvent } from "react";
import { Link, Navigate, useLocation, useNavigate } from "react-router";
import type { User } from "../data/User.ts";
import testUser from "../data/testUser.json";
import { EMAIL_FORMAT } from "../rules/validation.ts";
import "../styles/Login.css";

interface LoginPageProps {
  user: User | null;
  onLogin: (user: User) => void;
}

// Formulaire de connexion (route « /connexion/ »).
// En attendant le back, la connexion est simulée : tout e-mail valide avec un mot de passe
// non vide connecte le client de test (src/data/testUser.json).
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

  // Déjà connecté : rien à faire ici, on renvoie vers la page demandée
  if (user) {
    return <Navigate to={from} replace />;
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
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

    // Connexion simulée : à remplacer par l'appel au back (POST /api/auth/login)
    // Le client de test prend l'e-mail saisi : chaque e-mail a son propre panier.
    // En minuscules, pour que « Lea@Mail.fr » et « lea@mail.fr » soient le même compte.
    onLogin({ ...testUser, email: email.trim().toLowerCase() });

    // Retour à la page demandée ; « replace » évite de revenir sur la connexion
    // avec le bouton « Précédent » du navigateur
    navigate(from, { replace: true });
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
              }}
              autoComplete="current-password"
            />
            {passwordError && <span className="field-error">{passwordError}</span>}
          </label>

          <button type="submit" className="button button-primary login-button">
            Se connecter
          </button>
        </form>

        <p className="login-signup">
          Pas encore de compte ?{" "}
          {/* On transmet la page demandée : après l'inscription, le client y reviendra */}
          <Link to="/inscription/" state={{ from }}>
            Créer un compte
          </Link>
        </p>

        {/* À retirer quand la vraie connexion sera branchée */}
        <p className="login-demo">
          Version de démonstration : tout e-mail valide avec un mot de passe vous connecte.
        </p>
      </div>
    </section>
  );
}
