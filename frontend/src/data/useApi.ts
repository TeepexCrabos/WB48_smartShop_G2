import { useEffect, useState } from "react";
import { api, ApiError } from "./api.ts";

// Résultat d'un chargement : les données, ou une erreur, et l'état « en cours »
export interface ApiResult<T> {
  data: T | null;
  error: ApiError | null;
  loading: boolean;
}

// Hook maison : charge une adresse de l'API à l'affichage de la page,
// et la recharge quand l'adresse change (ex. on passe à la page 2).
// Avec une adresse null, rien n'est chargé.
//
// Exemple : const { data, error, loading } = useApi<ConfigDetail>(`/configs/${id}/`);
export function useApi<T>(path: string | null): ApiResult<T> {
  const [result, setResult] = useState<ApiResult<T>>({
    data: null,
    error: null,
    loading: path !== null,
  });

  // Adresse du résultat actuel : si elle change, on repasse « en cours »
  // tout de suite (méthode de React pour « ajuster un état quand une prop change »)
  const [currentPath, setCurrentPath] = useState(path);
  if (path !== currentPath) {
    setCurrentPath(path);
    setResult({ data: null, error: null, loading: path !== null });
  }

  useEffect(() => {
    if (path === null) return;

    // Si l'adresse change avant la réponse, la réponse arrivée trop tard est ignorée
    let ignore = false;
    api<T>(path)
      .then((data) => {
        if (!ignore) setResult({ data, error: null, loading: false });
      })
      .catch((error: unknown) => {
        if (ignore) return;
        const apiError = error instanceof ApiError ? error : new ApiError(0, String(error));
        setResult({ data: null, error: apiError, loading: false });
      });

    return () => {
      ignore = true;
    };
  }, [path]);

  return result;
}
