import { useState, type FormEvent } from "react";
import { Link, Navigate } from "react-router";
import ApiMessage from "../components/ApiMessage.tsx";
import { ApiError } from "../data/api.ts";
import { currentPrice, type Commande } from "../data/types.ts";
import type { CustomerLists } from "../data/useCustomerLists.ts";
import { formatDate, formatPrice } from "../rules/format.ts";
import "../styles/Checkout.css";

// Noms des 3 étapes, affichés en haut de la page
const STEPS = ["Récapitulatif", "Livraison et paiement", "Confirmation"];

// Code postal français : exactement 5 chiffres
const POSTAL_CODE_FORMAT = /^\d{5}$/;

interface CheckoutPageProps {
  lists: CustomerLists; // panier du client (voir data/useCustomerLists.ts)
}

// Erreurs possibles du formulaire de livraison (vide = pas d'erreur)
interface AddressErrors {
  fullName?: string;
  street?: string;
  postalCode?: string;
  city?: string;
}

// Achat (route « /panier/achat/ »), en 3 étapes comme sur Amazon ou Steam.
// Le paiement est simulé : aucune donnée bancaire n'est demandée. La commande, elle,
// est bien enregistrée par le back (POST /api/panier/valider/), avec les prix payés.
// Règle métier 4 : si l'achat va au bout, le back vide le panier et retire les PC achetés
// de la liste de souhaits ; s'il est abandonné (« Retour au panier » ou autre page), rien ne change.
export default function CheckoutPage({ lists }: CheckoutPageProps) {
  // Étape affichée : 1, 2 ou 3
  const [step, setStep] = useState(1);

  // Champs de l'adresse de livraison
  const [fullName, setFullName] = useState("");
  const [street, setStreet] = useState("");
  const [postalCode, setPostalCode] = useState("");
  const [city, setCity] = useState("");
  const [paymentMethod, setPaymentMethod] = useState("card");
  const [errors, setErrors] = useState<AddressErrors>({});

  // Commande renvoyée par le back, gardée pour l'étape 3 (le panier est alors vide)
  const [order, setOrder] = useState<Commande | null>(null);
  // Envoi de la commande en cours, et refus du back (ex. configuration devenue incomplète)
  const [sending, setSending] = useState(false);
  const [orderError, setOrderError] = useState("");

  // Le panier du client (gardé par le back) et son total au prix actuel (RG20)
  const { cart, loading, error, offline, validateCart, afterPurchase } = lists;
  const cartProducts = cart.lignes;
  const total = cart.total;

  // Avant la confirmation (étapes 1 et 2) :
  if (step !== 3) {
    // Hors ligne (règle 5) : pas d'achat, retour au panier (qui l'explique)
    if (offline) return <Navigate to="/panier/" replace />;
    // on attend le panier du back (sinon il paraîtrait vide pendant le chargement)
    if (loading || error) {
      return (
        <section className="checkout">
          <div className="container checkout-container">
            <h1 className="section-title">Achat</h1>
            <ApiMessage loading={loading} error={error} />
          </div>
        </section>
      );
    }
    // panier vide, ou configuration incomplète (RG21) : retour au panier
    if (cartProducts.length === 0 || cartProducts.some((config) => config.incomplete)) {
      return <Navigate to="/panier/" replace />;
    }
  }

  // Étape 2 -> 3 : vérification de l'adresse, puis enregistrement de la commande
  async function handlePayment(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); // pas de rechargement de la page

    const newErrors: AddressErrors = {};
    if (fullName.trim() === "") newErrors.fullName = "Le nom est obligatoire.";
    if (street.trim() === "") newErrors.street = "L’adresse est obligatoire.";
    if (!POSTAL_CODE_FORMAT.test(postalCode.trim())) {
      newErrors.postalCode = "Le code postal doit contenir 5 chiffres.";
    }
    if (city.trim() === "") newErrors.city = "La ville est obligatoire.";
    setErrors(newErrors);

    // Au moins une erreur : on reste sur le formulaire
    if (Object.keys(newErrors).length > 0) return;

    // Le back valide la commande : il revérifie le panier (RG21) et fige les prix payés
    setSending(true);
    setOrderError("");
    try {
      const validated = await validateCart();
      // Confirmation d'abord, puis relecture des listes (panier vide). Les trois changements
      // arrivent ensemble : la page ne voit jamais « étape 2 avec un panier vide ».
      setOrder(validated);
      setStep(3);
      afterPurchase();
    } catch (reason) {
      // Refus du back (409 : panier vide, configuration retirée ou incomplète...)
      setOrderError(reason instanceof ApiError ? reason.message : String(reason));
      setSending(false);
    }
  }

  // Dès que le client corrige un champ, on efface son message d'erreur
  function clearError(name: keyof AddressErrors) {
    setErrors({ ...errors, [name]: undefined });
  }

  // Classe CSS d'un champ : contour rouge s'il a une erreur
  function inputClass(error?: string) {
    return error ? "field-input field-input-error" : "field-input";
  }

  return (
    <section className="checkout">
      <div className="container checkout-container">
        <h1 className="section-title">Achat</h1>

        {/* Indicateur d'étapes : étape en cours en cyan, étapes passées cochées */}
        <ol className="checkout-steps">
          {STEPS.map((label, index) => {
            const number = index + 1;
            let className = "checkout-step";
            if (number === step) className += " current";
            if (number < step) className += " done";
            return (
              <li key={label} className={className}>
                <span className="checkout-step-number">{number < step ? "✓" : number}</span>
                {label}
              </li>
            );
          })}
        </ol>

        {/* ===== Étape 1 : récapitulatif ===== */}
        {step === 1 && (
          <div className="checkout-card">
            <h2 className="checkout-card-title">Votre commande</h2>
            {cartProducts.map((config) => (
              <p key={config.id} className="checkout-line">
                <span>{config.nom}</span>
                <span>{formatPrice(currentPrice(config))}</span>
              </p>
            ))}
            <p className="checkout-total">
              <span>Total</span>
              <span>{formatPrice(total)}</span>
            </p>

            <div className="checkout-buttons">
              <Link to="/panier/" className="button button-secondary">
                Retour au panier
              </Link>
              <button className="button button-primary" onClick={() => setStep(2)}>
                Continuer
              </button>
            </div>
          </div>
        )}

        {/* ===== Étape 2 : livraison et paiement (simulé) ===== */}
        {step === 2 && (
          <form className="checkout-card" onSubmit={handlePayment} noValidate>
            <p className="checkout-demo">
              Paiement simulé : aucune donnée bancaire n’est demandée et aucun montant n’est
              débité.
            </p>

            <h2 className="checkout-card-title">Adresse de livraison</h2>
            <div className="checkout-fields">
              <label className="field checkout-field-wide">
                <span className="field-label">Nom et prénom</span>
                <input
                  className={inputClass(errors.fullName)}
                  value={fullName}
                  onChange={(event) => {
                    setFullName(event.target.value);
                    clearError("fullName");
                  }}
                  autoComplete="name"
                />
                {errors.fullName && <span className="field-error">{errors.fullName}</span>}
              </label>

              <label className="field checkout-field-wide">
                <span className="field-label">Adresse</span>
                <input
                  className={inputClass(errors.street)}
                  value={street}
                  onChange={(event) => {
                    setStreet(event.target.value);
                    clearError("street");
                  }}
                  autoComplete="street-address"
                  placeholder="12 rue des Lilas"
                />
                {errors.street && <span className="field-error">{errors.street}</span>}
              </label>

              <label className="field">
                <span className="field-label">Code postal</span>
                <input
                  className={inputClass(errors.postalCode)}
                  value={postalCode}
                  onChange={(event) => {
                    setPostalCode(event.target.value);
                    clearError("postalCode");
                  }}
                  autoComplete="postal-code"
                  inputMode="numeric"
                  maxLength={5}
                />
                {errors.postalCode && <span className="field-error">{errors.postalCode}</span>}
              </label>

              <label className="field">
                <span className="field-label">Ville</span>
                <input
                  className={inputClass(errors.city)}
                  value={city}
                  onChange={(event) => {
                    setCity(event.target.value);
                    clearError("city");
                  }}
                  autoComplete="address-level2"
                />
                {errors.city && <span className="field-error">{errors.city}</span>}
              </label>
            </div>

            <h2 className="checkout-card-title checkout-payment-title">Moyen de paiement</h2>
            {/* Simple choix, sans saisie de carte : le paiement est simulé */}
            <div className="checkout-payment">
              <label className="checkout-option">
                <input
                  type="radio"
                  name="payment"
                  value="card"
                  checked={paymentMethod === "card"}
                  onChange={(event) => setPaymentMethod(event.target.value)}
                />
                Carte bancaire
              </label>
              <label className="checkout-option">
                <input
                  type="radio"
                  name="payment"
                  value="paypal"
                  checked={paymentMethod === "paypal"}
                  onChange={(event) => setPaymentMethod(event.target.value)}
                />
                PayPal
              </label>
            </div>

            <p className="checkout-total">
              <span>Total à payer</span>
              <span>{formatPrice(total)}</span>
            </p>

            {orderError && (
              <p className="form-error" role="alert">
                {orderError}
              </p>
            )}

            <div className="checkout-buttons">
              <button type="button" className="button button-secondary" onClick={() => setStep(1)}>
                Retour
              </button>
              <button type="submit" className="button button-primary" disabled={sending}>
                {sending ? "Validation…" : `Payer ${formatPrice(total)}`}
              </button>
            </div>
          </form>
        )}

        {/* ===== Étape 3 : confirmation ===== */}
        {step === 3 && order && (
          <div className="checkout-card checkout-confirmation">
            <span className="checkout-confirmation-icon">✓</span>
            <h2 className="checkout-card-title">Merci pour votre commande !</h2>
            <p className="checkout-confirmation-text">
              Commande n° {order.id} du {formatDate(order.dateValidation)} · livraison à {city}
            </p>

            {/* Prix payés, figés par le back au moment de la commande */}
            {order.lignes.map((line) => (
              <p key={line.idConfiguration} className="checkout-line">
                <span>{line.nomConfiguration}</span>
                <span>{formatPrice(line.prixUnitairePaye)}</span>
              </p>
            ))}
            <p className="checkout-total">
              <span>Total payé</span>
              <span>{formatPrice(order.total)}</span>
            </p>

            <div className="checkout-buttons">
              <Link to="/articles/" className="button button-secondary">
                Continuer mes achats
              </Link>
              <Link to="/" className="button button-primary">
                Retour à l’accueil
              </Link>
            </div>
          </div>
        )}
      </div>
    </section>
  );
}
