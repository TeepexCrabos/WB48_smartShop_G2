import { Link } from "react-router";
import PowerIcon from "./PowerIcon.tsx";

// Logo « Smart Shop » : le « o » de « Shop » est remplacé par le symbole power, en cyan.
export default function Logo() {
  return (
    <Link to="/" className="logo" aria-label="Smart Shop, retour à l'accueil">
      Smart Sh
      <PowerIcon className="logo-power" />
      p
    </Link>
  );
}
