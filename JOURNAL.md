# Journal

## Lot 1 : socle back (16 décembre 2026)

### Fait
- `pom.xml` : deps, depweb, depsec, pombuild.
- Socle REST ETNC (15 fichiers) et Securite JWT ETNC (19 fichiers, rôles VISITEUR et ADMIN).
- PostgreSQL dans Docker, connexion par variables d'environnement.
- Clé JWT : 32 octets en développement, `JWT_SECRET` obligatoire avec le profil `prod`.
- GET `/api/configs/**` public, CORS pour http://localhost:5173.
- Vérifié sur PostgreSQL 17 : démarrage sans erreur, login admin, `/api/auth/me` = ADMIN, 401 sans jeton.

### En cours
- Relecture et validation du socle par l'équipe, puis commit.

### À faire
- Lot suivant : entités métier (configs, pièces) et données de test réalistes.
- Avant la démo : décider si les données doivent survivre à un redémarrage (`ddl-auto: create` efface tout).

## Lot 1 : Docker Compose (17 décembre 2026)

### Fait
- Services : postgres, ollama (port 11435), ollama-init (télécharge qwen3:4b et nomic-embed-text), et back + front dans le profil « app ».
- Testé chez JOUAN : base et Ollama démarrent, `ollama list` affiche les deux modèles, IntelliJ se connecte sur 5434.
- nginx : `Host $http_host` pour que les POST passent (revue de la PR 5).

### À tester
- Profil « app » complet : impossible tant que le front n'a pas de `package.json`.
