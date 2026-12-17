# Smart Shop : mémoire du projet

À relire au début de chaque session, avec JOURNAL.md (avancement) et CHOIX.md (choix hors kit).

## Projet
Vente de tours PC complètes (pas de pièces à l'unité), avec un chatbot de conseil ajouté plus tard.
Groupe de 5 développeurs. Rendu : vendredi 18 décembre 2026 à 10h.

## Stack
- Back (`backend/`) : Java 25 (Temurin 25.0.5), Spring Boot 4.2.0, Spring Web, JPA, Spring Security + JWT (JJWT 0.13.0), Lombok, Datafaker.
- Base : PostgreSQL 17 dans Docker (`docker-compose.yml`), port 5434 sur le PC.
- Front (`frontend/`) : React avec Vite, http://localhost:5173.
- Spring AI + Ollama : plus tard, dans `models.ia` seulement.

## Paquet de base
`net.ent.etnc.smartshop`

## Conventions du kit ETNC
Guide : `GUIDE.md` dans `kit-etnc.zip` (sections 0, 3.8, 3.11 et 3.12).
- Ne pas modifier, renommer ni déplacer un fichier généré par le kit. Exceptions : `application.yaml` et le TODO de `SecurityConfig` (routes publiques). Sinon : expliquer et attendre l'accord de l'équipe.
- Nouvelle entité : clic droit sur `models/entities` > New > **Entite REST DTO ETNC**. L'API échange des DTO, jamais des entités.
- Champs : abréviations `chs`, `chn`, `che`... dans l'entité, `dtoc` dans le DTO, puis compléter l'assembleur.
- Messages de validation écrits pour le client (« Le prix est obligatoire »).
- `ServiceException` seulement pour les règles métier (réponse 400). Les erreurs techniques remontent telles quelles.
- Constructeur public pour une entité simple ; une fabrique seulement pour une construction complexe.
- Suppression logique : un DELETE remplit `date_archive`, `PATCH /{id}/restore` restaure.
- Routes : toujours avec le `/` final, en acceptant aussi l'adresse sans : `@GetMapping({"/pieces", "/pieces/"})`. Le front appelle l'adresse avec `/`. Vérifié par `RoutesTests`.
- Droits : `@RoleRequis(Role.X)` (abréviation `rr`). Rôles : CLIENT < ADMIN (le VISITEUR du kit a été renommé CLIENT).
- Données de départ : `init/InitData`.

## Sécurité
- Public : POST `/api/auth/login`, `refresh`, `logout` et `register` (inscription), GET `/api/configs/**`, et `/api/chat/**`. Le reste demande un jeton (401 sinon).
- CLIENT et ADMIN : `/api/liste-souhaits/**`, `/api/panier/**`, `/api/commandes/**`. ADMIN seulement : `/api/admin/**` (403 sinon).
- Le login est l'e-mail. Un compte `actif = false` ne peut plus se connecter (401).
- Attention : ne pas mettre `@RoleRequis` sur les GET des configs, cela redemanderait un jeton. Dans le modèle, laisser la lecture sans rôle et retirer `@RoleRequis` des GET si besoin.

## Comptes de test
`admin@smartshop.fr` / `admin` (ADMIN) et `client@smartshop.fr` / `client` (CLIENT), créés au démarrage par `InitUtilisateurs`.

## Règles de travail
- Commentaires en français, pour des débutants.
- Ne rien pousser sur GitHub sans l'accord de l'équipe : proposer le message de commit et attendre.
- Si un test échoue : montrer l'erreur, ne rien contourner en silence.
