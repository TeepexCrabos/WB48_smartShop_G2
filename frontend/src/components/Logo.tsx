import { Link } from "react-router";

// Logo « Smart Shop » : le « o » de « Shop » est remplacé par le symbole power, en cyan.
// Le symbole est dessiné en SVG car le caractère Unicode ⏻ n'existe pas dans la police Inter.
export default function Logo() {
  return (
    <Link to="/" className="logo" aria-label="Smart Shop, retour à l'accueil">
      Smart Sh
      <svg className="logo-power" viewBox="0 0 24 24" aria-hidden="true">
        {/* Le cercle ouvert en haut */}
        <path d="M6.3 6.3a8 8 0 1 0 11.4 0" />
        {/* Le trait vertical */}
        <line x1="12" y1="3" x2="12" y2="12" />
      </svg>
      p
    </Link>
  );
}
