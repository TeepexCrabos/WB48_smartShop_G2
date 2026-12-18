# Choix techniques hors kit

| Ajout | Fichier | Raison |
|---|---|---|
| PostgreSQL dans Docker | `docker-compose.yml` | Même base, même version pour toute l'équipe, sans installation. |
| Port 5434 | `docker-compose.yml`, `application.yaml` | 5432 (PostgreSQL local) et 5433 (autre conteneur) étaient déjà pris sur un de nos PC. |
| Port 11435 pour Ollama | `docker-compose.yml` | 11434 (port par défaut d'Ollama) était déjà pris sur un de nos PC par un Ollama installé sous Windows. Le back lancé depuis IntelliJ appelle http://localhost:11435 ; dans Docker, il appelle http://ollama:11434. |
| Profil « app » pour le back et le front | `docker-compose.yml` | Pendant le dev, le back tourne dans IntelliJ (port 8080) : `docker compose up -d` ne lance que la base et Ollama. Démo : `docker compose --profile app up -d --build`. |
| Base ouverte sur 127.0.0.1 seulement | `docker-compose.yml` | Le mot de passe de développement est simple : la base ne doit pas être visible sur le réseau. |
| Variables `DB_URL`, `DB_USER`, `DB_PASSWORD` | `application.yaml` | Changer de base sans modifier le code. Valeurs par défaut pour démarrer tout de suite. |
| Profil `prod` | `application.yaml` | La clé JWT par défaut du kit est publique. Avec ce profil, sans `JWT_SECRET`, l'application refuse de démarrer. |
| CORS | `config/CorsConfig.java` | Le navigateur bloque le front (port 5173) si le back ne l'autorise pas. Fichier à part : Spring Security le trouve seul. |
| Routes publiques GET `/api/configs/**` | `config/SecurityConfig.java` (au TODO) | Un client regarde la boutique sans compte. GET seulement : créer, modifier ou supprimer demande un jeton. |
| Préchauffage d'Ollama au démarrage | `models/ia/PrechauffageOllama.java`, `application.yaml` (`spring.ai.ollama.base-url`, `app.ia`) | Le premier appel à Ollama charge le modèle (jusqu'à une minute sans GPU). Le back le fait lui-même au démarrage, dans un fil à part, avec un `keep_alive` de 2 h. Appel HTTP direct (`RestClient`) : marche sans Spring AI. Une panne d'Ollama donne un avertissement, pas une erreur. |
| gemma3:4b au lieu de qwen3:4b | `application.yaml` (`app.ia.modele-chat`), `docker-compose.yml` | Banc d'essai du 17/12 sur la VM : qwen3:4b raisonne toujours (en anglais) malgré `think: false` ; gemma3:4b donne les réponses les plus justes en bon français, à 13 jetons/s. Il ne gère pas les « tools » d'Ollama. |
| Le back attend ollama-init | `docker-compose.yml` (`depends_on`, `service_completed_successfully`) | Sans cela, au premier lancement, le préchauffage demande le modèle pendant son téléchargement et abandonne au bout de 5 minutes. ollama-init ne télécharge que les modèles absents (`ollama show`, sinon `ollama pull`) : il réussit aussi hors ligne, donc le back démarre sans Internet. |

## Génération du socle
Les 34 fichiers ont été produits à partir des modèles de `kit-etnc.zip` avec Velocity (le moteur de modèles d'IntelliJ),
hors de l'IDE, sans réécriture à la main.
Le modèle `SecuriteExceptionHandler` installé dans l'IntelliJ d'un des postes était plus ancien que celui du zip :
c'est celui du zip qui a été pris (401 si personne n'est connecté, comme dans le guide 3.12).

## Lot 2 : entités et API de la boutique

| Choix | Fichier | Raison |
|---|---|---|
| Colonne `supprime` sur `piece` et `configuration`, à la place de `date_archive` | `Piece`, `Configuration`, `ServicePieceImpl`, `ServiceConfigurationImpl` | Hibernate cache les lignes archivées par `date_archive` : une pièce supprimée disparaîtrait de sa configuration, qu'on ne pourrait plus afficher « incomplète » (RG16). La colonne `date_archive` du socle existe toujours dans ces tables, mais reste vide. **Supprimer toujours par `deleteById` du service, jamais par le repository.** Les listes doivent filtrer `supprime = false`. |
| Pas de fichiers générés par IntelliJ pour ces entités | `models/entities` | Le modèle du kit crée une classe simple avec une clé unique ; il ne gère ni l'héritage JOINED, ni un nom non unique. Ses conventions sont suivies (couches, noms, DTO, assembleur). |
| `type_piece` rempli par Hibernate (`@DiscriminatorColumn`) | `Piece` | Une pièce ne peut pas avoir un type différent de sa classe. |
| `@SuperBuilder` au lieu de `@Builder` | `ConfigResumeDto`, `ConfigDetailDto` | La fiche hérite de la miniature ; `@Builder` ne gère pas l'héritage. |
| `PagedModel` au lieu de `Page` | `ControllerConfiguration` | Spring déconseille de renvoyer `Page` en JSON. Réponse : `{content: [...], page: {size, number, totalElements, totalPages}}`. |
| Note avec une décimale (`numeric(2,1)`) | `Configuration` | Le schéma Mermaid dit « int », mais les cartes donnent des notes comme 4,5/5. |
| `promoPourcentage` vide hors promotion en cours | `ConfigurationDtoAssembler` | Le front n'affiche pas une remise passée ou future par erreur. |
| `Commande` et `LigneCommande` au minimum | `models/entities` | `nbVentes` en a besoin. Les règles et l'index unique du panier viendront avec la carte du panier. `date_creation` du MLD est la colonne `date_create` du socle. |
| Usages : JEU, STREAM, CREATION, BUREAUTIQUE, PETIT_PC, POLYVALENT | `UsagePrincipal` | Public visé du cahier des charges (section 4). Un seul usage JEU, comme dans le filtre `usage=JEU` de la carte. |
| Catalogue de test écrit en Java dans `InitData`, et non lu dans `donnees/catalogue.json` | `init/InitData` | Le compilateur vérifie les noms de champs et les types ; pas de lecteur JSON à écrire. `catalogue.json` n'a jamais été poussé. Le calcul R7 de chaque config est en commentaire. |
| Un seul DTO `PieceAdminDto` pour les 8 types de pièces | `dtos/admin`, `AdminDtoAssembler` | Un seul formulaire côté front, qui affiche les champs du type choisi. Les champs du type sont contrôlés par l'assembleur (400 avec un message clair). Le type ne change pas après la création (héritage JOINED). |

## Lot 2 : liste de souhaits et historique des commandes

| Choix | Fichier | Raison |
|---|---|---|
| `ListeSouhait` et `ListeSouhaitId` écrits à la main | `models/entities` | Clé composée (client + configuration) du MLD : le modèle « Entite REST DTO ETNC » ne la gère pas. Elle empêche les doublons (RG17). |
| Pas d'assembleur pour `CommandeDto` | `ServiceCommandeImpl` | Lecture seule et peu de champs : la conversion tient dans le service. |
| 404 et 409 avec `ResponseStatusException` | `ServiceListeSouhaitImpl`, `ServiceCommandeImpl` | `ServiceException` répondrait 400, alors que la carte demande 409 pour une configuration incomplète. |
| Liste triée par nom de configuration | `ListeSouhaitRepository` | Sans tri, l'ordre peut changer d'un appel à l'autre. Le MLD n'a pas de date d'ajout. |

## Lot 2 : sécurité et inscription

Fichiers du kit modifiés, comme demandé par la carte Trello « Back : sécurité JWT, rôles CLIENT et ADMIN, inscription » :

| Choix | Fichier | Raison |
|---|---|---|
| VISITEUR renommé CLIENT | `Role`, `ControllerAuth` | Ne pas confondre le client connecté avec le visiteur sans compte. |
| `login` remplacé par `email`, ajout de nom, prénom et actif | `Utilisateur`, `UtilisateurRepository`, `ServiceUtilisateurImpl`, `InitUtilisateurs` | MLD de JOUAN. `getLogin()` renvoie l'e-mail : le reste de la sécurité du kit marche sans changement. |
| Le corps de `/api/auth/login` garde le champ `login` (on y met l'e-mail) | `LoginDto` | Décision de la carte : routes du kit gardées telles quelles. |
| E-mail enregistré en minuscules | `Utilisateur.normaliserEmail` | `Lea@mail.fr` et `lea@mail.fr` sont la même personne : un seul compte (RG1). |
| Prénom dans les réponses de `login`, `refresh` et `me` | `TokenDto`, `UtilisateurConnecteDto`, `ControllerAuthImpl`, `ControllerRefreshImpl` | Le menu du site l'affiche. |
| Compte désactivé refusé partout (RG3) | `UtilisateurDetailsService`, `JwtAuthenticationFilter`, `SecuriteExceptionHandler`, `ServiceRefreshTokenImpl` | Refus au login avec un message clair, mais aussi pour un jeton ou un refresh token déjà donné. |
| Règles d'accès par adresse | `SecurityConfig` | Une route oubliée sans `@RoleRequis` reste protégée. |

Ajouts hors kit :

| Ajout | Fichier | Raison |
|---|---|---|
| Désactiver un compte, jamais le supprimer | `ControllerAdmin` (`PATCH /utilisateurs/{id}/actif`) | RG3. La suppression logique du socle garderait l'e-mail pris (contrainte UNIQUE) : la personne ne pourrait plus se réinscrire. **Ne pas ajouter de DELETE sur les utilisateurs.** Un admin ne peut pas désactiver son propre compte. |
| Inscription `POST /api/auth/register` | `ControllerInscription`, `InscriptionDto` | Le kit ne la fournit pas. Fichiers à part, pour ne pas toucher à `ControllerAuth`. Le rôle n'est pas dans le DTO : toujours CLIENT. |
| Réponse 409 pour un e-mail déjà pris | `EmailDejaUtiliseException`, `InscriptionExceptionHandler` | Le handler du kit répond 400 pour toute `ServiceException`. |
| Mot de passe limité à 72 octets | `InscriptionDto` | Limite de BCrypt : au-delà, le hachage lève une erreur (500). |

Le modèle « Refresh Token ETNC » (7 fichiers) a été généré comme le socle, à partir de `kit-etnc.zip` et hors de l'IDE, avec le nom de cookie par défaut `refresh_token`.

## Lot 3 : RAG du chatbot

| Choix | Fichier | Raison |
|---|---|---|
| Spring AI 2.1.0 (BOM) avec `spring-ai-starter-model-ollama` et `spring-ai-vector-store` | `backend/pom.xml` | Spring AI 2.1.0 est construit pour Spring Boot 4.2.0 (validé par MICUCCI). La BOM fixe la version de toutes les dépendances Spring AI à un seul endroit. |
| Modèles de Spring AI repris de `app.ia` | `application.yaml` (`spring.ai.ollama.chat`, `spring.ai.ollama.embedding`) | Un seul endroit pour changer de modèle ou de `num-ctx` : le préchauffage et Spring AI restent d'accord. |
| `SimpleVectorStore` (vecteurs en mémoire), rempli à chaque démarrage | `models/ia/RagConfig`, `models/ia/ChargementRag` | Quelques dizaines de morceaux : pas besoin de pgvector. Limite : les textes sont écrits au démarrage. Une modification de l'admin (prix, configuration), mais aussi une promotion qui commence ou finit après le démarrage, n'arrive dans le RAG qu'au redémarrage : redémarrer le back le matin de la démo (`docs/demo.md`). |
| Chargement à l'événement `ApplicationReadyEvent` | `models/ia/ChargementRag` | Envoyé après tous les `CommandLineRunner` : le catalogue de `InitData` est déjà en base, sans toucher à `InitData`. |
| Un morceau par section `##` de `regles-compatibilite.md`, sans l'en-tête ; un morceau par configuration complète | `models/ia/ChargementRag` | Le RAG n'envoie que quelques morceaux : chacun doit se comprendre seul. Une configuration incomplète (RG16) n'est pas chargée, le bot ne doit pas la conseiller. |
| `regles-compatibilite.md` copié dans le .jar par le pom.xml (dossier `rag/`), au lieu d'une copie dans `src/main/resources` | `backend/pom.xml`, `docker/backend.Dockerfile` | Un seul fichier à tenir à jour (`donnees/`). Le Dockerfile copie aussi `donnees/regles-compatibilite.md`. |
| Ollama absent au démarrage : avertissement, pas d'erreur | `models/ia/ChargementRag` | La boutique doit démarrer même sans IA. Coupé pendant `mvn test` (`app.ia.rag.actif: false`). |
| `RechercheRag.chercher(question)` au lieu du `QuestionAnswerAdvisor` | `models/ia/RechercheRag` | Point d'entrée pour le chatbot : renvoie les `app.ia.rag.nb-morceaux` (6, carte : 6 à 8) morceaux les plus proches, avec leurs métadonnées (`source`, `titre`, `idConfiguration`). Liste vide (et avertissement) si Ollama ne répond pas, pour éviter une erreur 500. Plus simple à expliquer et à tester qu'un advisor. |
| Pas de document par pièce (écart à l'étape 2 de la carte) | `models/ia/ChargementRag` | Smart Shop ne vend pas de pièces seules, et chaque pièce utilisée est déjà décrite dans le texte de sa configuration (41 pièces sur 42 ; seul le disque WD Blue 2 To, dans aucune configuration, n'y est pas). |
| Préfixes `search_document: ` / `search_query: ` ajoutés au calcul des vecteurs | `models/ia/EmbeddingNomic`, `models/ia/RagConfig` | nomic-embed-text a été entraîné avec ces préfixes. Sans eux (test du 17/12), la règle R7 passait derrière les conseils de jeu pour une question sur l'alimentation. Le texte envoyé au modèle de chat ne change pas. |

## Lot 3 : proposition de configurations

| Choix | Fichier | Raison |
|---|---|---|
| Le modèle choisit, Java vérifie | `models/ia/ServiceProposition` | Une configuration supprimée, incomplète ou incompatible (R1 à R8) n'est même pas montrée au modèle, et un id inventé est écarté. |
| Conversation lue dans le bean `ChatMemory` de Spring AI | `ServiceProposition` | Il existe déjà (créé par Spring AI) : la route `/api/chat/` n'a qu'à y écrire avec le même `conversationId`. Déprécié en 2.1, mais c'est l'option B de la carte du lot 1. Si MICUCCI prend la Session API, une seule ligne à changer (`chatMemory.get`). |
| Repères `[RECHERCHE]` et `[ANALYSE]` à la fin d'une réponse du chatbot | `guide.st`, `libre.st`, `ServiceChat` | Le modèle ne dit jamais deux fois la même phrase : le front a besoin d'un texte fixe pour savoir quand appeler `/proposer/` ou `/analyser/` (revue de la PR 26). |
| Question et réponse mémorisées ensemble, à la fin du flux | `ServiceChat` | Si Ollama tombe en panne, la conversation ne garde pas une question sans réponse (revue de la PR 26). |
| Le RAG cherche avec les 3 derniers messages du client | `ServiceChat` (`questionPourRag`) | En mode guidé, une réponse seule (« 1440p ») ne disait pas de quoi on parle : le RAG ramenait des morceaux au hasard. Les réponses du modèle ne sont pas prises, elles répètent les questions. |
| Mode guidé réduit à 4 questions (usage, écran, budget, taille de tour) | `prompts/guide.st` | Les 8 questions de la carte Trello faisaient 8 allers-retours de plusieurs secondes avec le modèle. Stockage, préférences et évolution ne servent pas à choisir parmi les 8 configurations du catalogue. Les jeux cités par le client sont gardés avec la question sur l'usage. |
| Vouvoiement, et aucune liste de réponses écrite par le modèle | `prompts/guide.st`, `prompts/libre.st` | Essai du 18/12 sur la VM : le bot tutoyait après l'accueil du site au « vous », et recopiait la liste des usages sous une autre question. Le site affiche déjà les réponses en boutons, reconnues par un mot de la question (`quickReplies.ts`) : le prompt impose ce mot. |
| Historique et modes du chatbot gardés en mémoire, pas en base | `ServiceChat` | Un rechargement de la page garde la conversation, mais un redémarrage du back l'efface : ce n'est pas un bug, c'est acceptable pour la démo. On garde les 20 derniers messages. |
| Prix lus en base, et non dans le RAG | `ServiceProposition` | Le RAG est rempli une fois au démarrage. Il sert à mettre en premier les configurations les plus proches de la demande. |
| `usage` et `budgetMax` ajoutés à `PropositionIa` | `PropositionIa` | Nécessaires pour trouver la configuration la plus proche si le choix du modèle ne vaut rien. |
| Délai maximum de 2 minutes (`app.ia.proposition.delai-max`) | `ModeleProposition` | Sur un PC lent, le client attendrait sans fin. Au-delà, ou si Ollama est arrêté, le back propose lui-même une configuration, sans relancer le modèle. |
| Controller dans `models/ia` | `ControllerProposition` | Tout le code de l'IA est dans ce paquet, à part du socle. |

## Lot 3 : analyse d'une configuration décrite

| Choix | Fichier | Raison |
|---|---|---|
| Le modèle recopie des noms, Java cherche et vérifie | `models/ia/ServiceAnalyse`, `RapprochementPieces` | Le modèle ne connaît pas notre catalogue. Une référence que le client n'a pas écrite est ignorée. |
| Rapprochement plus strict que la carte | `RapprochementPieces` | « Un nom contient l'autre » et « 3 lettres d'écart » confondent RX 9070 et RX 9070 XT, ou RM750e et RM850e. Le numéro de modèle doit être identique (processeur, carte graphique), et une faute de frappe n'est acceptée que dans les lettres. |
| Nom vague, marque seule ou plusieurs pièces possibles : « non vérifiable » | `RapprochementPieces` | « 16 Go de DDR5 » ou « une alim Seasonic » : choisir serait deviner, même si le catalogue n'a qu'une pièce de la marque (revue de la PR 25). |
| Carte mère citée par son seul chipset (« B760 ») : seul le socket est retenu | `RapprochementPieces` (`parChipset`) | Le chipset donne le socket, donc R1 est sûre. Mais une B760 existe en DDR4 et en DDR5, et dans plusieurs formats : R2 à R4 ne sont pas vérifiées, et l'explication dit « socket seulement » (revue de la PR 25). |
| Pas de relance du modèle pendant une analyse | `ServiceAnalyse`, `ServiceProposition` | Deux appels de 2 minutes au maximum, sous les 5 minutes de `docker/nginx.conf`. Avec la relance de `/proposer/`, le client pourrait recevoir une erreur 504. |
| Carte graphique « manquante » seulement si le processeur n'a pas de graphique intégré | `ServiceAnalyse` | Elle est facultative (RG11, R6). |
| Ollama en panne : réponse 200 qui dit que rien n'a été vérifié | `ServiceAnalyse` | Des listes vides seules feraient croire que tout est compatible. Le modèle n'est pas rappelé : le client n'attend pas deux fois le délai. |

## Routes avec un « / » final

Toutes les routes acceptent l'adresse avec et sans `/` final, comme celles du kit (`{"/login", "/login/"}`). L'adresse à utiliser est celle avec `/`. `RoutesTests` échoue si une nouvelle route oublie la règle.

## Lot 2 : panier et validation de commande

| Choix | Fichier | Raison |
|---|---|---|
| Index unique partiel écrit dans l'entité, colonne entre parenthèses | `models/entities/Commande` | Un seul panier par client (RG18), garanti par la base. Les tables sont recréées à chaque démarrage : un script SQL à part serait perdu. Sans les parenthèses, Hibernate écrit une contrainte, que PostgreSQL refuse avec `where`. |
| Verrou sur le panier pendant une modification | `models/repository/CommandeRepository` (`verrouillerPanier`) | Double clic ou deux onglets : la deuxième demande attend la première. Sans lui, une ligne sans prix pourrait entrer dans une commande en cours de validation. |
| Panier créé par une requête SQL `insert ... on conflict do nothing` | `CommandeRepository` (`creerPanierSiAbsent`) | Au premier ajout, il n'y a pas encore de panier à verrouiller : sans cela, un double clic recevait un 409 incompréhensible (revue de la PR 23). |
| Ajouter et retirer renvoient le panier à jour (200) | `ControllerPanier` | Le front affiche le nouveau total sans deuxième appel. |
| Configuration retirée du catalogue : marquée `incomplete` dans le panier, validation refusée (409) | `ServicePanierImpl` | Cas non prévu par la carte : on ne vend pas ce qui n'est plus au catalogue. |
| 404 et 409 avec `ResponseStatusException` | `ServicePanierImpl` | Comme la liste de souhaits de MICUCCI. `ServiceException` répondrait 400. |

## Front : panier, session et administration

| Choix | Fichier | Raison |
|---|---|---|
| Copie du panier et de la liste de souhaits dans `localStorage`, une clé par e-mail | `frontend/src/data/useCustomerLists.ts` | Si le serveur ne répond pas, le client voit encore ses listes, en lecture seule (règle 5). La copie reste après la déconnexion. |
| Jeton expiré renouvelé tout seul, avec une seule demande partagée | `frontend/src/data/api.ts` | Le jeton ne vit que 15 minutes. Le cookie de session ne sert qu'une fois : deux demandes en même temps fermeraient la session. |
| Session finie annoncée par un évènement du navigateur, écouté par `App.tsx` | `api.ts`, `App.tsx` | La session concerne tout le site : le client est déconnecté à un seul endroit, quelle que soit la page (revue de la PR 27). |
| `window.confirm` avant une suppression | `AdminPiecesPage`, `AdminConfigsPage` | Fenêtre fournie par le navigateur : rien à coder, et la suppression est logique (on peut restaurer). |
| « Mes commandes » lit le catalogue en une requête | `OrdersPage.tsx` | Au lieu d'une requête par PC acheté (revue de la PR 27). Suffisant jusqu'à 100 configurations. |

## Front : page ChatBot

| Choix | Fichier | Raison |
|---|---|---|
| Flux lu avec `fetch` et `getReader()`, sans bibliothèque | `frontend/src/data/chat.ts` | `EventSource`, prévu pour ces flux, ne sait pas envoyer de POST. |
| Réponses rapides choisies par mot-clé (« budget », « écran »...) | `frontend/src/rules/quickReplies.ts` | L'assistant écrit ses questions avec ses propres mots. Si aucun mot-clé n'est reconnu, le client écrit sa réponse. |
| Boutons « Voir les configurations » et « Vérifier ma configuration » | `ChatPanel.tsx` | Un petit modèle peut oublier son repère : le client n'est jamais bloqué. |
| Identifiant de conversation avec `crypto.getRandomValues` | `chat.ts` | Aussi difficile à deviner que `crypto.randomUUID()`, mais marche aussi en http hors de localhost. |
| Dernière proposition dans `sessionStorage` | `useChat.ts` | Le back ne garde que les messages. Le client la retrouve après s'être connecté. |
