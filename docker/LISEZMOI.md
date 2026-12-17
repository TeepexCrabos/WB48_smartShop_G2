# Docker

Dockerfiles du back et du front, et configuration nginx (lot 1).
Le fichier `docker-compose.yml` est à la racine du projet.

- Pendant le développement : `docker compose up -d` lance seulement la base, Ollama et le téléchargement des modèles.
  Le back tourne dans IntelliJ, le front avec `npm run dev`.
- Pour la démo (toute l'application) : `docker compose --profile app up -d --build`.
  Le back et le front sont dans le profil « app » : sans `--profile app`, ils ne démarrent pas.
- Vérifier les modèles : `docker exec smartshop-ollama ollama list` (gemma3:4b et nomic-embed-text).
