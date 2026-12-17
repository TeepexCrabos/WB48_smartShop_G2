import { useEffect, useState } from "react";

// Lit une valeur sauvegardée dans le navigateur, ou renvoie la valeur par défaut.
// localStorage ne garde que du texte : la valeur est écrite en JSON (JSON.stringify)
// et relue avec JSON.parse.
export function readStorage<T>(storage: Storage, key: string | null, initialValue: T): T {
  if (key === null) return initialValue;
  try {
    const saved = storage.getItem(key);
    // Rien de sauvegardé : on part de la valeur par défaut
    return saved === null ? initialValue : (JSON.parse(saved) as T);
  } catch {
    // Texte abîmé (JSON invalide) ou stockage bloqué : valeur par défaut
    return initialValue;
  }
}

// Un « hook » maison qui s'utilise comme useState, avec une différence :
// la valeur est sauvegardée dans le navigateur (localStorage) et retrouvée
// au prochain chargement de la page, même après avoir fermé le navigateur.
//
// Exemple : const [cartIds, setCartIds] = useLocalStorage<number[]>("smartshop.cart.lea@mail.fr", []);
//
// La clé peut changer (ex. un autre client se connecte) : la valeur est alors relue
// sous la nouvelle clé. Avec la clé null, rien n'est lu ni écrit (personne n'est connecté).
//
// Troisième paramètre, facultatif : sessionStorage au lieu de localStorage.
// sessionStorage garde la valeur au rechargement, mais l'efface à la fermeture de l'onglet.
export function useLocalStorage<T>(key: string | null, initialValue: T, storage: Storage = localStorage) {
  // La fonction passée à useState n'est appelée qu'au premier affichage :
  // on lit le navigateur une seule fois, pas à chaque rendu.
  const [value, setValue] = useState<T>(() => readStorage(storage, key, initialValue));

  // Clé utilisée pour la valeur actuelle. Si la clé reçue est différente,
  // on relit tout de suite la valeur de la nouvelle clé (méthode conseillée
  // par la documentation de React pour « ajuster un état quand une prop change »).
  const [currentKey, setCurrentKey] = useState(key);
  if (key !== currentKey) {
    setCurrentKey(key);
    setValue(readStorage(storage, key, initialValue));
  }

  // À chaque changement de la valeur, on la réécrit dans le navigateur
  useEffect(() => {
    if (currentKey === null) return;
    try {
      storage.setItem(currentKey, JSON.stringify(value));
    } catch {
      // Stockage plein ou bloqué (navigation privée stricte) : le site marche quand même,
      // la valeur ne sera simplement pas conservée au rechargement
    }
  }, [currentKey, value, storage]);

  return [value, setValue] as const;
}
