import { useEffect, useState } from "react";
import { api, ApiError } from "./api.ts";
import type { ConfigDetail } from "./types.ts";
import { readStorage } from "./useLocalStorage.ts";

// Résultat du chargement des PC d'une liste (panier ou liste de souhaits)
export interface ConfigsResult {
  configs: ConfigDetail[]; // les PC trouvés, dans l'ordre de la liste
  error: ApiError | null;
  loading: boolean;
  offline: boolean;        // serveur injoignable : configs vient de la copie du navigateur
}

// Copie des dernières fiches reçues, rangées par identifiant : { "3": {...}, "5": {...} }
type ConfigCache = Record<string, ConfigDetail>;

// Ajoute les fiches reçues à la copie gardée dans le navigateur (localStorage)
function saveToCache(cacheKey: string, configs: ConfigDetail[]) {
  const cache = readStorage<ConfigCache>(localStorage, cacheKey, {});
  for (const config of configs) cache[config.id] = config;
  try {
    localStorage.setItem(cacheKey, JSON.stringify(cache));
  } catch {
    // Stockage plein ou bloqué : tant pis, on n'aura simplement pas de copie hors ligne
  }
}

// Charge la fiche de chaque PC d'une liste d'identifiants (GET /api/configs/{id}).
// Le back n'a pas encore de route pour le panier ni pour la liste de souhaits :
// on garde les identifiants dans le navigateur et on demande au back les infos à jour
// (prix actuel, promotion, configuration incomplète).
// Un PC supprimé du catalogue (réponse 404) est simplement ignoré.
//
// Mémoire hors connexion (règle 5) : avec une clé cacheKey (une par client, ex.
// « smartshop.cache.lea@mail.fr »), chaque fiche reçue est copiée dans le navigateur.
// Si le serveur ne répond plus, on affiche cette copie (offline: true) : la page reste
// lisible, et c'est à elle de griser les boutons (liste en lecture seule).
// Sans clé (null), pas de copie : en cas de panne, la liste est vide avec l'erreur.
export function useConfigs(ids: number[], cacheKey: string | null = null): ConfigsResult {
  // Clé texte de la liste, ex. « 3,5 » : React compare les textes, pas les tableaux
  const key = ids.join(",");

  const [result, setResult] = useState<ConfigsResult>({ configs: [], error: null, loading: true, offline: false });
  const [currentKey, setCurrentKey] = useState(key);

  // Liste changée (ajout, retrait) : on garde les PC déjà affichés qui y sont encore,
  // pour éviter que la page clignote pendant le rechargement
  if (key !== currentKey) {
    setCurrentKey(key);
    setResult({
      configs: result.configs.filter((config) => ids.includes(config.id)),
      error: null,
      loading: true,
      offline: result.offline,
    });
  }

  useEffect(() => {
    let ignore = false;
    const idList = key === "" ? [] : key.split(",").map(Number);

    // Une demande par PC, envoyées en même temps ; Promise.all attend toutes les réponses
    Promise.all(
      idList.map((id) =>
        api<ConfigDetail>(`/configs/${id}/`).catch((error: unknown) => {
          // PC introuvable : on l'ignore ; toute autre erreur arrête le chargement
          if (error instanceof ApiError && error.status === 404) return null;
          throw error;
        }),
      ),
    )
      .then((configs) => {
        if (ignore) return;
        // On enlève les PC introuvables (null)
        const found = configs.filter((config): config is ConfigDetail => config !== null);
        if (cacheKey !== null) saveToCache(cacheKey, found);
        setResult({ configs: found, error: null, loading: false, offline: false });
      })
      .catch((error: unknown) => {
        if (ignore) return;
        const apiError = error instanceof ApiError ? error : new ApiError(0, String(error));
        // Serveur injoignable (0) ou en panne (500 et plus) : on ressort la dernière copie
        const serverDown = apiError.status === 0 || apiError.status >= 500;
        if (serverDown && cacheKey !== null) {
          const cache = readStorage<ConfigCache>(localStorage, cacheKey, {});
          const saved = idList
            .map((id) => cache[id])
            .filter((config): config is ConfigDetail => config !== undefined);
          setResult({ configs: saved, error: apiError, loading: false, offline: true });
        } else {
          setResult({ configs: [], error: apiError, loading: false, offline: false });
        }
      });

    return () => {
      ignore = true;
    };
  }, [key, cacheKey]);

  return result;
}
