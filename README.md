# WB48_smartShop_G2
Smart Shop : boutique de tours PC complètes avec un chatbot de conseil en configuration (Spring Boot, Spring AI/Ollama, PostgreSQL, React, Docker). Projet de groupe en formation.

## Démarrer le back

Il faut : Java 25 (Temurin 25.0.5), Docker Desktop lancé, IntelliJ.

**1. Lancer la base de données** (à la racine du projet)

```
docker compose up -d
```

PostgreSQL écoute sur le port **5434** (et non 5432, souvent déjà pris par un PostgreSQL local).

**2. Lancer l'application**

Dans IntelliJ : clic droit sur `backend/pom.xml` > *Add as Maven Project* (la première fois), puis lancer `SmartshopApplication`.
Elle répond sur http://localhost:8080. Les tables sont effacées et recréées à chaque démarrage.

**3. Se connecter**

`POST http://localhost:8080/api/auth/login/`, avec l'en-tête `Content-Type: application/json` et le corps :

```json
{"login": "admin@smartshop.fr", "motDePasse": "admin"}
```

Copier le `token` de la réponse, puis l'envoyer avec chaque requête dans l'en-tête `Authorization: Bearer <token>`.
Pour vérifier : `GET http://localhost:8080/api/auth/me/` répond `{"login":"admin@smartshop.fr","prenom":"Admin","role":"ADMIN"}`.

Comptes de test : `admin@smartshop.fr` / `admin` et `client@smartshop.fr` / `client`. Un jeton dure 15 minutes ;
`POST /api/auth/refresh/` en donne un nouveau grâce au cookie posé à la connexion.
Pour créer un compte client : `POST /api/auth/register/`. Exemples à lancer dans IntelliJ : `backend/api-auth.http`.

Si Postman ou curl répond une erreur 503 du proxy : exclure `localhost` du proxy (`curl --noproxy localhost ...`).

### Variables d'environnement (facultatives en développement)

| Variable | Rôle | Valeur par défaut |
|---|---|---|
| `DB_URL` | adresse de la base | `jdbc:postgresql://localhost:5434/smartshop` |
| `DB_USER` | login de la base | `smartshop` |
| `DB_PASSWORD` | mot de passe de la base | `smartshop` |
| `JWT_SECRET` | clé des jetons, en Base64, 32 octets minimum | clé de développement du kit |

Hors développement : `SPRING_PROFILES_ACTIVE=prod`. `JWT_SECRET` devient alors obligatoire (sinon l'application ne démarre pas).
Pour créer une clé : `openssl rand -base64 32`.

### Arrêter la base

`docker compose down` (les données restent) ou `docker compose down -v` (les données sont effacées).
