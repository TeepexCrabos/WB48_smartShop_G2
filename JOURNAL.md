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
