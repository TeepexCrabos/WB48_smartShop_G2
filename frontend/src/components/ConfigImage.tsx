import { useState } from "react";
import TowerImage from "./TowerImage.tsx";

interface ConfigImageProps {
  src: string | null; // adresse donnée par le back (champ « image »)
  alt: string;
}

// Image d'un PC : celle indiquée par la base de données.
// Tant que le fichier n'existe pas (images pas encore déposées dans public/images/),
// ou s'il ne se charge pas, on affiche le dessin de tour à la place.
export default function ConfigImage({ src, alt }: ConfigImageProps) {
  // Passe à true si le navigateur n'arrive pas à afficher l'image (événement onError)
  const [failed, setFailed] = useState(false);

  if (!src || failed) return <TowerImage />;

  return <img className="config-image" src={src} alt={alt} onError={() => setFailed(true)} />;
}
