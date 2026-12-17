import { useEffect, useState } from "react";

// Un « hook » maison qui s'utilise comme useState, avec une différence :
// la valeur est sauvegardée dans le navigateur (localStorage) et retrouvée
// au prochain chargement de la page, même après avoir fermé le navigateur.
//
// Exemple : const [cartIds, setCartIds] = useLocalStorage<number[]>("smartshop.cart", []);
//
// localStorage ne garde que du texte : on transforme la valeur en JSON pour l'écrire
// (JSON.stringify) et on la relit avec JSON.parse.
export function useLocalStorage<T>(key: string, initialValue: T) {
  // La fonction passée à useState n'est appelée qu'au premier affichage :
  // on lit le navigateur une seule fois, pas à chaque rendu.
  const [value, setValue] = useState<T>(() => {
    try {
      const saved = localStorage.getItem(key);
      // Rien de sauvegardé : on part de la valeur par défaut
      return saved === null ? initialValue : (JSON.parse(saved) as T);
    } catch {
      // Texte abîmé (JSON invalide) ou stockage bloqué : valeur par défaut
      return initialValue;
    }
  });

  // À chaque changement de la valeur, on la réécrit dans le navigateur
  useEffect(() => {
    try {
      localStorage.setItem(key, JSON.stringify(value));
    } catch {
      // Stockage plein ou bloqué (navigation privée stricte) : le site marche quand même,
      // la valeur ne sera simplement pas conservée au rechargement
    }
  }, [key, value]);

  return [value, setValue] as const;
}
