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

## Lot 1 : données de test (17 décembre 2026)

### Fait
- `InitData` : 20 marques, 4 sockets, 42 pièces réelles, 8 configurations conformes R1 à R8 (au moins une par usage), 3 promotions dont une terminée.
- Comptes `client@smartshop.fr` (sans commande) et `client1..5@smartshop.fr` (mot de passe `client`), 8 commandes validées pour « Meilleures ventes ».
- `CommandeRepository` : à réutiliser pour le panier.
- Vérifié sur PostgreSQL 16 : 10 tests, routes de la boutique, connexion des clients.

### À faire
- Comptes : passer au rôle CLIENT et aux champs nom, prénom, e-mail avec l'inscription.
- Images des configurations à déposer dans `frontend/public/images/configurations/`.

## Lot 2 : entités et API de la boutique (17 décembre 2026)

### Fait
- Entités du MLD : `Marque`, `Socket`, `Piece` et ses 8 types (héritage JOINED), `Configuration`, `Commande`, `LigneCommande`.
- `PrixService` : prix total, prix remisé, nombre de ventes, état incomplète.
- Routes publiques : `GET /api/configs`, `/{id}`, `/promotions`, `/meilleures-ventes`, `/mieux-notees` (essais : `backend/api-boutique.http`).
- Vérifié sur PostgreSQL 17 : 9 tests de la boutique (`BoutiqueTests`), et appels HTTP sur l'application lancée.

### À faire
- Relecture par l'équipe, puis commit.
- Données de test (JOUAN) : sans elles, la boutique répond des listes vides. `donnees/catalogue.json` n'est pas encore dans le dépôt.
- Carte du panier : règles RG18 à RG22 et index unique partiel sur `commande`.
## Lot 1 : Docker Compose (17 décembre 2026)

### Fait
- Services : postgres, ollama (port 11435), ollama-init (télécharge qwen3:4b et nomic-embed-text), et back + front dans le profil « app ».
- Testé chez JOUAN : base et Ollama démarrent, `ollama list` affiche les deux modèles, IntelliJ se connecte sur 5434.
- nginx : `Host $http_host` pour que les POST passent (revue de la PR 5).

### À tester
- Profil « app » complet : impossible tant que le front n'a pas de `package.json`.


## Lot 3 : préchauffage d'Ollama et plan de secours (17 décembre 2026)

### Fait
- `models/ia/PrechauffageOllama` : au démarrage, charge qwen3:4b et nomic-embed-text (keep_alive 2h, num_ctx 8192), dans un fil à part.
- Préchauffage coupé pendant `mvn test` (`src/test/resources/config/application.yaml`, revue de la PR 9).
- `docs/demo.md` : lancement, vérifications, comptes de démo, scénario en 7 étapes, plan de secours.
- Docker : le back attend la fin d'ollama-init, qui ne télécharge que les modèles absents (démarre aussi hors ligne).
- Mesures sur le PC de JOUAN (i3-9100) : chargement en 15 s, mais 2,6 jetons/s, soit environ 2 min pour 300 jetons (détails dans `docs/demo.md`).

### À faire
- Fait le 17/12 : Ollama sur la VM de l'école (13 à 17 jetons/s avec 12 fils), modèle de chat gemma3:4b (voir `docs/demo.md`, section 3 bis).
- Fait le 17/12 : démo tout dans Docker avec la VM : tunnel SSH sur le port 11436 et `OLLAMA_URL=http://host.docker.internal:11436` avant `docker compose up` (revue de CRABOS sur la PR 20).
- Fait le 17/12 : première réponse du bot mesurée avec la VM : 19 s à froid, puis 7 s, « Gamer 1440p » 5 fois sur 5 (`PropositionOllamaTest`).
- Enregistrer la vidéo de secours du scénario complet.

## Lot 3 : RAG (17 décembre 2026)

### Fait
- Spring AI 2.1.0 ajouté (starter Ollama + SimpleVectorStore).
- `models/ia/ChargementRag` : au démarrage, 17 morceaux de règles (un par section `##`) + 8 configurations écrites en texte = 25 morceaux, vectorisés avec nomic-embed-text.
- `models/ia/RechercheRag.chercher(question)` : les 6 morceaux les plus proches, pour le chatbot (liste vide si Ollama ne répond pas).
- `models/ia/EmbeddingNomic` : préfixes `search_document:` / `search_query:` de nomic-embed-text (R7 passée de 4e à 1re).
- Section « pièce inconnue » de `regles-compatibilite.md` réécrite comme une question de client (elle n'était pas trouvée).
- Tests : `ChargementRagTests` (découpage et textes des configurations, sans Ollama) ; `RechercheRagOllamaTest` (questions réelles, vrai Ollama, ignoré si Ollama ne répond pas) : 12/12 sur le PC de JOUAN avec 4 morceaux, le 17/12.
- Docker (`--profile app`) : « RAG : 25 morceaux chargés en 54648 ms » (premier chargement de nomic-embed-text, pendant le préchauffage).

### À faire
- Relancer `RechercheRagOllamaTest` avec 6 morceaux et la question « 1440p → Gamer 1440p » (revue de la PR 13).
- Le chatbot (CRABOS, MICUCCI) : appeler `RechercheRag.chercher` et coller les textes dans le prompt.

## Lot 5 : API d'administration (17 décembre 2026)

### Fait
- `/api/admin` (rôle ADMIN) : marques, sockets, pièces (CRUD, restauration), configurations (CRUD, restauration), commandes validées, utilisateurs. Essais : `backend/api-admin.http`.
- Suppression d'une pièce : la réponse donne le nombre de configurations devenues incomplètes.
- Refus (400, message clair) : champ du type manquant, pièce du mauvais type ou supprimée, promotion incohérente, changement de type.
- Vérifié sur PostgreSQL 16 : chaque route appelée avec les jetons admin, client et sans jeton ; `AdminTests` (6 tests MockMvc : 401, 403, 200, prix invalide → 400, PUT id inconnu → 404, suppression d'une pièce → config incomplète puis restaurée).

### À faire
- ~~Brancher le service de compatibilité R1 à R8 de MICUCCI~~ : fait (voir plus bas).

## Lot 2 : liste de souhaits et historique des commandes (17 décembre 2026)

### Fait
- `GET /api/liste-souhaits/`, `POST` et `DELETE /api/liste-souhaits/{idConfiguration}/` : sans doublon, 409 si la configuration est incomplète, triée par nom. Une configuration supprimée par l'admin n'apparaît plus.
- `GET /api/commandes/` : commandes validées du client, avec les prix payés.
- `retirerConfigurations` : à appeler par la validation du panier (RG22).
- `ListeSouhaitTests` : routes et sécurité (401 sans jeton, un client ne voit pas la liste d'un autre, l'admin passe).

## Lot 2 : sécurité, rôles et inscription (17 décembre 2026)

### Fait
- Rôles CLIENT et ADMIN ; `Utilisateur` selon le MLD (nom, prénom, e-mail unique, actif).
- `POST /api/auth/register` : 201, 400 si un champ est invalide, 409 si l'e-mail est déjà pris. Essais : `backend/api-auth.http`.
- `POST /api/auth/refresh` et `/logout` : modèle « Refresh Token ETNC » du kit (cookie `httpOnly`).
- Compte désactivé : 401 avec un message clair (RG3). L'admin désactive ou réactive avec `PATCH /api/admin/utilisateurs/{id}/actif` (revue de la PR 11).
- Routes `/api/liste-souhaits`, `/api/panier` et `/api/commandes` réservées aux comptes, `/api/chat` public. Leurs controllers restent à écrire.
- **Les comptes de test changent** : `admin@smartshop.fr` / `admin` et `client@smartshop.fr` / `client`.
- Vérifié sur PostgreSQL 17 : `SecuriteTests` (19 tests), et appels HTTP sur l'application lancée.

### À faire
- Front : envoyer l'e-mail dans le champ `login` de `/api/auth/login`.


## Lot 5 : règles R1 à R8 dans l'API d'administration (17 décembre 2026)

### Fait
- Création et modification d'une configuration par l'admin : `ServiceCompatibilite.verifier()` est appelé avant l'enregistrement. Si une règle n'est pas respectée : 400 « Configuration incompatible : » suivi de toutes les erreurs, et rien n'est enregistré.
- `AdminTests` : 3 tests de plus (config compatible acceptée, config incompatible refusée, modification refusée). `AdminAnnulationTests` (sans `@Transactional`) vérifie en base qu'une modification refusée ne change rien. Suite complète : 61 tests, tous passent.
- `api-admin.http` : exemple de config incompatible (R1, R2, R6) pour la démo.
- `PATCH /api/admin/utilisateurs/{id}/actif` quand `Utilisateur` aura le champ actif (inscription).

## Lot 3 : proposition de configurations par l'IA (17 décembre 2026)

### Fait
- `POST /api/chat/proposer/` (public) : `{ conversationId }` → `{ configurations, explication }`, de 1 à 3 configurations. 400 si la conversation est vide ou inconnue. Exemple : `backend/api-chat.http`.
- Garde-fou : configuration supprimée, incomplète ou incompatible jamais renvoyée ; une relance si aucun id n'est valable ; sinon la configuration la plus proche, en le disant. Ollama arrêté ou trop lent (2 minutes) : même choix de secours.
- Scénario « jouer en 1440p avec 1 500 € » avec le vrai `qwen3:4b`, sans carte graphique : « Gamer 1440p » 5 fois sur 5, en 16 à 66 s (`PropositionOllamaTest`, lancé seulement avec `TEST_IA=true`).
- Piège rencontré : le modèle se répétait dans l'explication jusqu'à couper le JSON (1 essai réussi sur 5). L'explication est limitée à 400 caractères dans le schéma envoyé à Ollama.
- Toutes les routes acceptent le `/` final (il manquait sur `/api/admin`). Vérifié par `RoutesTests`.

### À faire
- ~~MICUCCI : écrire la conversation dans le bean `ChatMemory` depuis `/api/chat/`~~ : fait (voir plus bas).
- Si JOUAN change de modèle de chat : relancer `PropositionOllamaTest`.
- Le premier chargement du modèle a pris 19 minutes sur un PC presque à court de mémoire : le charger avant la démo.

## Lot 2 : panier et validation de commande (17 décembre 2026)

### Fait
- `GET /api/panier/`, `POST` et `DELETE /api/panier/{idConfiguration}/`, `POST /api/panier/valider/` (CLIENT et ADMIN, client lu dans le jeton). Exemples : `backend/api-panier.http`.
- Validation en une seule transaction : prix figés, statut VALIDEE, date, configurations retirées de la liste de souhaits (`retirerConfigurations` de MICUCCI).
- 409 avec un message : panier vide, configuration incomplète ou retirée du catalogue.
- `PanierTests` : parcours complet, un seul panier, prix figé, annulation complète si une étape échoue, double clic sur Valider et sur Ajouter (revue de la PR 23).
- Essai sur l'application lancée : les 7 requêtes de `backend/api-panier.http` répondent 200.

### À faire
- Front : afficher « à retirer pour valider » sur une ligne `incomplete`. Son prix compte dans le total du panier, et elle bloque la validation.

## Lot 3 : analyse d'une configuration décrite par le client (17 décembre 2026)

### Fait
- `POST /api/chat/analyser/` (public) : `{ conversationId }` → `{ problemes, manquantes, nonVerifiables, configurations, explication }`. 400 si la conversation est vide ou inconnue. Exemple : `backend/api-chat.http`.
- Le modèle relève les pièces citées, Java les retrouve dans le catalogue, puis applique R1 à R8 (`verifierPartielle`). Dans le doute, la pièce est « non vérifiable ».
- Corrections de la revue de la PR 25 : marque seule non vérifiable, chipset seul = socket seulement (R1), pas de relance du modèle pendant une analyse.
- Messages de compatibilité : numéro de la règle devant, et sockets nommés dans R1 (visible aussi dans l'administration).
- `AppelModele` : appel au modèle avec délai, partagé par la proposition et l'analyse.
- Vérifié sur PostgreSQL 17, sans Ollama : suite complète, 149 tests passent (2 tests Ollama ignorés).

### À faire
- Relancer `PropositionOllamaTest` (JOUAN) : l'appel au modèle est passé dans `AppelModele`.
- Essayer avec le vrai modèle sur la VM : « J'ai un Ryzen 7 7800X3D, une carte mère B760 et 16 Go de DDR5 ».
- ~~MOHR : encadré « Ce que j'ai vérifié » dans le chat~~ : fait (voir plus bas).

## Lot 3 : conversation du chatbot (17 décembre 2026)

### Fait
- `POST /api/chat/` (public) : `{ conversationId, mode, message }`, mode GUIDE ou LIBRE, réponse au fil de l'eau (`text/event-stream`). Exemple : `backend/api-chat.http`.
- Même mémoire (`ChatMemory`, 20 messages) et même RAG pour les deux modes ; seul le prompt change (`guide.st`, `libre.st`).
- `GET /api/chat/{conversationId}/historique/` (public) : `[{ role, texte, mode }]` dans l'ordre, liste vide si la conversation est inconnue. `DELETE /api/chat/{conversationId}/` : nouvelle conversation (204).
- Corrections de la revue de la PR 28 : « / » final des deux routes, test des modes quand la mémoire déborde.
- Corrections de la revue de la PR 26 : repères de fin, message mémorisé avec sa réponse seulement, tailles limitées (100 et 2 000 caractères), tests `ChatTests` sans Ollama.

### À faire
- ~~Brancher la page ChatBot~~ : fait (voir plus bas).
- Essayer avec le vrai modèle (repères, une question à la fois) et noter le temps de réponse moyen dans `CHOIX.md`.

## Front : administration, panier, achat et commandes (17 décembre 2026)

### Fait
- Panier, liste de souhaits et achat branchés sur le back, avec affichage hors ligne en lecture seule.
- Écrans Admin : pièces, configurations (erreurs R1 à R8 une par ligne), commandes, utilisateurs.
- Page « Mes commandes » : prix payés, écart avec le prix actuel, « Plus en vente ».
- Corrections de la revue de la PR 27 : client déconnecté quand sa session expire, une seule requête pour le catalogue dans « Mes commandes », documentation.

### À faire
- ~~Brancher la page ChatBot~~ : fait (voir plus bas).

## Front : page ChatBot branchée sur l'IA du back (17 décembre 2026)

### Fait
- Deux modes, une seule conversation : réponse au fil de l'eau, réponses rapides en mode guidé, texte d'attente.
- Repère `[RECHERCHE]` ou `[ANALYSE]` : le site appelle `/proposer/` ou `/analyser/`. Deux boutons font la même chose si le modèle oublie le repère.
- PC proposés en cartes, avec « Ajouter au panier » et la liste de souhaits. Encadré « Ce que j'ai vérifié » pour une configuration décrite.
- Après un rechargement ou une connexion, la conversation et la dernière proposition reviennent.
- IA arrêtée : « Le conseiller est indisponible », et le message du client revient dans la zone de saisie.
- Réponses simulées supprimées (`recommend.ts`).
- Corrections de la revue de la PR 30 : une réponse vide (IA arrêtée) est traitée comme une panne, clés de l'encadré « Ce que j'ai vérifié ». L'espace après `data:` reste enlevé : Spring 7.1.0 l'ajoute bien (`ChatTests`).

### À faire
- Essayer les deux modes avec le vrai modèle (gemma3:4b).

## Lot 3 : chatbot plus rapide et RAG plus juste (18 décembre 2026)

### Fait
- Le RAG cherche avec les 3 derniers messages du client, et pas seulement le dernier (`ServiceChat.questionPourRag`, test `ragChercheAvecLesDerniersMessagesDuClient`).
- Mode guidé : 4 questions au lieu de 8 (usage, écran, budget, taille de tour).
- Prompts : vouvoiement imposé ; le modèle n'écrit plus la liste des réponses (le site les affiche en boutons) ; la question 1, posée par l'accueil du site, n'est plus reposée (défauts vus sur la VM le 18/12).
- Mode guidé : une réponse sans rapport avec la question (« banane » au budget) fait reposer la question, sans inventer de valeur.
- 18/12 10h20, essai sur la VM : le modèle recopiait « (mot « servir » ou « usage ») » et reposait la question sur l'usage. `guide.st` : la question sur l'usage n'est plus dans la liste (posée par l'accueil du site), plus aucune indication entre parenthèses ; si le premier message ne donne pas d'usage, le modèle le demande une fois (revue de la PR 33).
- Vérifié sans Ollama : `ChatTests` passe.

### À faire
- Essayer le mode guidé sur la VM avec gemma3:4b : 4 questions au plus, puis des cartes. Répondre « banane » au budget : la question doit revenir.
- Essai VM de la PR 33 : bouton « Montage ou 3D » → question sur l'écran directement ; « Bonjour » en premier message → question sur l'usage.
