import { useEffect, useState } from "react";
import { api, ApiError } from "./api.ts";
import type { ConfigDetail } from "./types.ts";

// Résultat du chargement des PC d'une liste (panier ou liste de souhaits)
export interface ConfigsResult {
  configs: ConfigDetail[]; // les PC trouvés, dans l'ordre de la liste
  error: ApiError | null;
  loading: boolean;
}

// Charge la fiche de chaque PC d'une liste d'identifiants (GET /api/configs/{id}).
// Le back n'a pas encore de route pour le panier ni pour la liste de souhaits :
// on garde les identifiants dans le navigateur et on demande au back les infos à jour
// (prix actuel, promotion, configuration incomplète).
// Un PC supprimé du catalogue (réponse 404) est simplement ignoré.
export function useConfigs(ids: number[]): ConfigsResult {
  // Clé texte de la liste, ex. « 3,5 » : React compare les textes, pas les tableaux
  const key = ids.join(",");

  const [result, setResult] = useState<ConfigsResult>({ configs: [], error: null, loading: true });
  const [currentKey, setCurrentKey] = useState(key);

  // Liste changée (ajout, retrait) : on garde les PC déjà affichés qui y sont encore,
  // pour éviter que la page clignote pendant le rechargement
  if (key !== currentKey) {
    setCurrentKey(key);
    setResult({
      configs: result.configs.filter((config) => ids.includes(config.id)),
      error: null,
      loading: true,
    });
  }

  useEffect(() => {
    let ignore = false;
    const idList = key === "" ? [] : key.split(",").map(Number);

    // Une demande par PC, envoyées en même temps ; Promise.all attend toutes les réponses
    Promise.all(
      idList.map((id) =>
        api<ConfigDetail>(`/configs/${id}`).catch((error: unknown) => {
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
        setResult({ configs: found, error: null, loading: false });
      })
      .catch((error: unknown) => {
        if (ignore) return;
        const apiError = error instanceof ApiError ? error : new ApiError(0, String(error));
        setResult({ configs: [], error: apiError, loading: false });
      });

    return () => {
      ignore = true;
    };
  }, [key]);

  return result;
}
