import { useState, type FormEvent } from "react";
import { Link, Navigate, useLocation, useNavigate } from "react-router";
import type { User } from "../data/User.ts";
import { EMAIL_FORMAT, PASSWORD_MIN_LENGTH } from "../rules/validation.ts";
// Même mise en page que la connexion : on réutilise ses styles
import "../styles/Login.css";

interface SignupPageProps {
  user: User | null;
  onSignup: (user: User) => void;
}

// Erreurs possibles du formulaire (absente = pas d'erreur)
interface SignupErrors {
  lastName?: string;
  firstName?: string;
  email?: string;
  password?: string;
  confirmation?: string;
}

// Formulaire de création de compte (route « /inscription/ »).
// En attendant le back, la création est simulée : le compte n'est enregistré nulle part,
// le client est simplement connecté avec le nom et le prénom saisis.
export default function SignupPage({ user, onSignup }: SignupPageProps) {
  const navigate = useNavigate();
  const location = useLocation();

  // Page à rouvrir après la création du compte (transmise par la page de connexion)
  const from: string = location.state?.from ?? "/";

  const [lastName, setLastName] = useState("");
  const [firstName, setFirstName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirmation, setConfirmation] = useState("");
  const [errors, setErrors] = useState<SignupErrors>({});

  // Déjà connecté : pas besoin de créer un compte
  if (user) {
    return <Navigate to={from} replace />;
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); // pas de rechargement de la page

    // Vérification des champs, avec des messages écrits pour le client
    const newErrors: SignupErrors = {};
    if (lastName.trim() === "") newErrors.lastName = "Le nom est obligatoire.";
    if (firstName.trim() === "") newErrors.firstName = "Le prénom est obligatoire.";
    if (email.trim() === "") {
      newErrors.email = "L’e-mail est obligatoire.";
    } else if (!EMAIL_FORMAT.test(email.trim())) {
      newErrors.email = "L’e-mail n’est pas valide (exemple : lea.martin@mail.fr).";
    }
    if (password.length < PASSWORD_MIN_LENGTH) {
      newErrors.password = `Le mot de passe doit contenir au moins ${PASSWORD_MIN_LENGTH} caractères.`;
    }
    if (confirmation !== password) {
      newErrors.confirmation = "Les deux mots de passe ne sont pas identiques.";
    }
    setErrors(newErrors);

    // Au moins une erreur : on reste sur le formulaire
    if (Object.keys(newErrors).length > 0) return;

    // Création simulée : à remplacer par l'appel au back.
    // Le client est connecté tout de suite avec son nom et son prénom.
    onSignup({
      firstName: firstName.trim(),
      lastName: lastName.trim(),
      email: email.trim().toLowerCase(),
    });
    navigate(from, { replace: true });
  }

  // Dès que le client corrige un champ, on efface son message d'erreur
  function clearError(name: keyof SignupErrors) {
    setErrors({ ...errors, [name]: undefined });
  }

  // Classe CSS d'un champ : contour rouge s'il a une erreur
  function inputClass(error?: string) {
    return error ? "field-input field-input-error" : "field-input";
  }

  return (
    <section className="login">
      <div className="login-card">
        <h1 className="login-title">Créer un compte</h1>
        <p className="login-subtitle">
          Un compte vous permet d’utiliser le panier et la liste de souhaits.
        </p>

        {/* noValidate : on affiche nos propres messages au lieu de ceux du navigateur */}
        <form className="login-form" onSubmit={handleSubmit} noValidate>
          {/* Nom et prénom côte à côte */}
          <div className="form-row">
            <label className="field">
              <span className="field-label">Nom</span>
              <input
                className={inputClass(errors.lastName)}
                value={lastName}
                onChange={(event) => {
                  setLastName(event.target.value);
                  clearError("lastName");
                }}
                autoComplete="family-name"
              />
              {errors.lastName && <span className="field-error">{errors.lastName}</span>}
            </label>

            <label className="field">
              <span className="field-label">Prénom</span>
              <input
                className={inputClass(errors.firstName)}
                value={firstName}
                onChange={(event) => {
                  setFirstName(event.target.value);
                  clearError("firstName");
                }}
                autoComplete="given-name"
              />
              {errors.firstName && <span className="field-error">{errors.firstName}</span>}
            </label>
          </div>

          <label className="field">
            <span className="field-label">E-mail</span>
            <input
              type="email"
              className={inputClass(errors.email)}
              value={email}
              onChange={(event) => {
                setEmail(event.target.value);
                clearError("email");
              }}
              autoComplete="email"
              placeholder="lea.martin@mail.fr"
            />
            {errors.email && <span className="field-error">{errors.email}</span>}
          </label>

          <label className="field">
            <span className="field-label">Mot de passe</span>
            <input
              type="password"
              className={inputClass(errors.password)}
              value={password}
              onChange={(event) => {
                setPassword(event.target.value);
                clearError("password");
              }}
              autoComplete="new-password"
            />
            {errors.password ? (
              <span className="field-error">{errors.password}</span>
            ) : (
              <span className="field-hint">Au moins {PASSWORD_MIN_LENGTH} caractères.</span>
            )}
          </label>

          <label className="field">
            <span className="field-label">Confirmer le mot de passe</span>
            <input
              type="password"
              className={inputClass(errors.confirmation)}
              value={confirmation}
              onChange={(event) => {
                setConfirmation(event.target.value);
                clearError("confirmation");
              }}
              autoComplete="new-password"
            />
            {errors.confirmation && <span className="field-error">{errors.confirmation}</span>}
          </label>

          <button type="submit" className="button button-primary login-button">
            Créer mon compte
          </button>
        </form>

        <p className="login-signup">
          Déjà un compte ?{" "}
          {/* On transmet la page demandée : la connexion y renverra le client */}
          <Link to="/connexion/" state={{ from }}>
            Se connecter
          </Link>
        </p>

        {/* À retirer quand la vraie création de compte sera branchée */}
        <p className="login-demo">
          Version de démonstration : le compte n’est enregistré nulle part, vous êtes simplement
          connecté avec le nom saisi.
        </p>
      </div>
    </section>
  );
}
