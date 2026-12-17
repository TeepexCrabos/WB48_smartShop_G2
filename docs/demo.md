# Démo du vendredi 18 décembre : lancement, comptes et plan de secours

Carte Trello : « L3 · Préchauffage du modèle et plan de secours de la démo ».
But : la démo ne doit pas tomber à l'eau si l'IA est lente ou si une machine lâche.

## 1. Lancer l'application

**Démo du 18/12 avec Ollama sur la VM de l'école : NE PAS lancer la commande ci-dessous.** Suivre la section 3 bis,
« Sur le PC de démo » (tunnel, `OLLAMA_URL`, puis lancement avec `--no-deps`, sans l'Ollama du PC).
La commande ci-dessous démarre aussi l'Ollama du PC et télécharge ses modèles (3,6 Go).

Depuis la racine du projet, Docker Desktop démarré :

```bash
# Tout dans Docker : base, Ollama, back et front (site de démo : http://localhost:8081)
docker compose --profile app up -d --build

# Suivre le démarrage du back (Ctrl+C pour arrêter de suivre, le back continue de tourner)
docker compose logs -f backend
```

Variante pour développer : `docker compose up -d` (base et Ollama seulement), puis le back depuis IntelliJ
et le front avec `npm run dev` dans `frontend/` (http://localhost:5173).

La première fois, le conteneur `ollama-init` télécharge les modèles (environ 3 Go). Il faut attendre qu'il ait fini :

```bash
docker compose logs ollama-init     # doit se terminer sans erreur
docker exec smartshop-ollama ollama list   # doit montrer gemma3:4b et nomic-embed-text
```

## 2. Le préchauffage (automatique)

Au démarrage, le back charge lui-même les deux modèles en mémoire (classe `models/ia/PrechauffageOllama`),
et demande à Ollama de les garder 2 h (`keep_alive`). Dans les logs du back, on doit lire :

```
Préchauffage du modèle chat gemma3:4b...
Modèle chat gemma3:4b prêt en 25 s
Préchauffage du modèle embeddings nomic-embed-text...
Modèle embeddings nomic-embed-text prêt en 2 s
Préchauffage d'Ollama terminé : modèles gardés en mémoire pendant 2h
```

Avec `--profile app`, le back attend la fin d'ollama-init : au premier lancement (téléchargement d'environ 3 Go),
le site reste injoignable pendant plusieurs minutes (la commande `up` attend, ce n'est pas un plantage).
Les lancements suivants ne téléchargent aucun modèle. Mais `--build` peut encore avoir besoin d'Internet
(Maven et images de base) si le code a changé. Pour démarrer sans Internet : construire les images une fois
avec Internet après le dernier `git pull`, puis lancer **sans reconstruire** : `docker compose --profile app up -d`.
Si `smartshop-backend` n'apparaît pas dans `docker compose ps`, lire `docker compose logs ollama-init`.

En mode développement (back dans IntelliJ), le back n'attend pas ollama-init. Si on lit « Préchauffage d'Ollama impossible » :
Ollama n'est pas démarré, ou les modèles ne sont pas encore téléchargés. Le site marche quand même, mais la première
réponse du bot sera lente. Redémarrer le back une fois les modèles là.

Vérifier que les modèles sont bien en mémoire :

```bash
docker exec smartshop-ollama ollama ps
```
**Avec la VM (démo du 18/12)** : cette commande regarde l'Ollama du PC. Voir la section 3 bis (`/api/ps` sur le port 11436).

La colonne `UNTIL` dit jusqu'à quand le modèle reste chargé, la colonne `PROCESSOR` dit s'il tourne sur CPU ou GPU.

Réglages dans `application.yaml`, rubrique `app.ia` : noms des modèles, durée `keep-alive`, taille du contexte `num-ctx`
(à garder identique à celle du chatbot), et `prechauffage.actif` (variable `PRECHAUFFAGE_IA=false` pour le couper).

## 2 bis. Le RAG du chatbot (automatique)

Juste après le démarrage, le back range les règles de compatibilité et les configurations du catalogue dans la base
de vecteurs du chatbot (classe `models/ia/ChargementRag`). Dans les logs du back, on doit lire :

```
RAG : 25 morceaux chargés en ... ms
```

Compter jusqu'à une minute au premier lancement. Si on lit « RAG : chargement impossible » : même cause et même remède
que pour le préchauffage (modèles pas encore téléchargés : redémarrer le back une fois les modèles là).

**Le matin de la démo, redémarrer le back** (`docker compose restart backend`) : les prix et les promotions du RAG
sont calculés au démarrage. Une promotion qui a commencé ou fini depuis serait encore fausse dans les réponses du bot.

## 3. Vérifier la machine de démo (la veille)

1. **Mémoire** : 16 Go minimum. Dans Docker Desktop, Settings > Resources : donner au moins 8 Go à Docker.
   Pendant que le bot répond, `docker stats` montre la mémoire prise par `smartshop-ollama`.
   **Avec la VM (démo du 18/12)** : lancer `docker stats smartshop-ollama` dans une session SSH sur la VM
   (celui du PC reste au repos).
2. **Temps de réponse** : une fois le back démarré et préchauffé, mesurer une vraie réponse, avec le même contexte
   que le chatbot (8192). Dans PowerShell :

   ```powershell
   $corps = '{"model":"gemma3:4b","prompt":"Quel PC pour jouer en 1440p avec 1500 euros ?","stream":false,"options":{"num_ctx":8192}}'
   $r = Invoke-RestMethod -Method Post -Uri http://localhost:11435/api/generate -ContentType 'application/json' -Body $corps
   "{0:N1} s au total, dont {1:N1} s de chargement du modèle" -f ($r.total_duration/1e9), ($r.load_duration/1e9)
   ```
   **Avec la VM (démo du 18/12)** : port 11436 au lieu de 11435, voir la section 3 bis.

   Si le préchauffage a marché, le temps de chargement est proche de 0.
   **Objectif de la carte : première réponse du bot en moins de 30 secondes.**
   Résultat : machine VM de l'école (gemma3:4b, 12 fils), temps 19 s à froid puis 7 s.
   **Résultat du 17/12 avec la VM** (gemma3:4b, 12 fils, test `PropositionOllamaTest` lancé depuis le PC par le tunnel 11436) :
   « jouer en 1440p avec 1 500 € », **5 fois sur 5 « Gamer 1440p »**, en **19 s** la 1re fois (modèle pas encore préchauffé
   dans ce test) puis **7 s** les 4 suivantes. Objectif des 30 s tenu.
   Pour relancer ce test dans IntelliJ : variables d'environnement `TEST_IA=true;SPRING_AI_OLLAMA_BASE_URL=http://localhost:11436`.
   Avant : tunnel ouvert (section 3 bis, fenêtre 1) et `docker compose up -d --wait postgres`. Vérifier que le test affiche
   5 fois « Proposition en … s » : s'il est gris (ignoré), Ollama n'a pas répondu, ce n'est pas un succès.

   **Premières mesures (17/12, PC de JOUAN : i3-9100 4 cœurs, 7,6 Go pour Docker, sans GPU utilisé)** :
   - chargement de qwen3:4b en mémoire : environ 15 s (3,9 Go avec `num_ctx` 8192) ;
   - lecture de la question : 30 jetons en 0,2 s ;
   - écriture de la réponse : **2,6 jetons/s**, soit 117 s pour 300 jetons avec `think: false` ;
   - avec la réflexion de qwen3 activée (par défaut), la réponse dépasse 5 minutes.
   Machine trop lente pour la démo avec qwen3:4b. **Décision du 17/12 : Ollama sur la VM avec gemma3:4b, voir la section 3 bis.**
3. Si c'est trop lent : fermer les autres applications (navigateurs, IntelliJ si tout tourne dans Docker),
   brancher le PC sur secteur, et compter sur le streaming et l'indicateur « SmartShop réfléchit… » côté front.

### Réglages du chatbot qui comptent pour la vitesse (pour MICUCCI)
Sans carte graphique, c'est la **longueur de la réponse** qui coûte cher, pas la lecture de la question.
- Modèle de chat : **gemma3:4b** (pas de mode « réflexion »). Il ne gère pas les « tools » de Spring AI : faire choisir la config par le texte de la réponse.
- **Limiter la réponse** (`num-predict` autour de 250 jetons) et demander dans le prompt système une réponse courte.
- **Streaming obligatoire** côté back et front : le premier mot s'affiche en quelques secondes, même si la réponse complète est lente.
- Garder `num-ctx` à 8192, comme `app.ia.num-ctx` (sinon Ollama recharge le modèle).
- Peu d'extraits du RAG par question (3 ou 4) : chaque extrait rallonge le prompt.

## 3 bis. Ollama sur la VM de l'école (démo du 18/12)

Le site tourne sur le PC de démo ; seul Ollama tourne sur la VM (Debian 13, 16 vCPU, 11 Go, sans GPU),
joint par un tunnel SSH. Le code du back ne change pas, seule l'adresse d'Ollama change.

**Pourquoi le tunnel est sur le port 11436 et pas 11435 :**
- dans Docker, le back n'appelle pas `localhost` (dans un conteneur, `localhost` désigne le conteneur lui-même) ;
  il appelle l'adresse de la variable `OLLAMA_URL`, sinon `http://ollama:11434` (l'Ollama du PC) ;
- `host.docker.internal` est le nom du PC vu depuis un conteneur : `http://host.docker.internal:11436` arrive donc
  sur le tunnel, qui l'envoie à la VM (testé le 17/12 : un conteneur du PC liste bien les modèles de la VM) ;
- le port 11435 reste à l'Ollama du PC, que Compose démarre quand même (`ollama-init` en dépend) : pas de conflit.

**Ne jamais toucher aux conteneurs de la classe déjà présents sur la VM ni lancer de `docker … prune`** :
on ne manipule que `smartshop-ollama`, en le nommant.
**Piège** : le conteneur Ollama du PC et celui de la VM s'appellent tous les deux `smartshop-ollama`. Avant chaque commande
`docker`, regarder l'invite : `PS C:\…>` = PC, `…@…:~$` = VM (le 17/12, un `docker stop` tapé sur la VM l'a arrêtée).

**Sur la VM**, le conteneur (déjà créé le 17/12, il redémarre tout seul) :
```bash
docker run -d --name smartshop-ollama --restart unless-stopped \
  --cpuset-cpus=0-11 --memory=6g \
  -p 127.0.0.1:11434:11434 \
  -v smartshop-ollama:/root/.ollama \
  -e OLLAMA_KEEP_ALIVE=2h -e OLLAMA_MAX_LOADED_MODELS=2 -e OLLAMA_NUM_PARALLEL=1 \
  -e HTTPS_PROXY="$https_proxy" -e NO_PROXY=localhost,127.0.0.1 \
  ollama/ollama:0.40.22
```
- `--cpuset-cpus=0-11` et `--memory=6g` : laissent de la place au jeu.
- `OLLAMA_MAX_LOADED_MODELS=2` : au plus le modèle de chat et celui des embeddings. À 3, Linux a tué Ollama (6 Go dépassés).
- Toute commande `ollama` lancée par `docker exec` doit avoir `-e OLLAMA_HOST=127.0.0.1:11434`,
  sinon le client passe par le proxy de l'école et échoue (« something went wrong »).

**Nombre de fils de calcul (le réglage qui compte)** : Ollama voit les 16 vCPU alors qu'il n'en a que 12. Avec trop de fils,
il tombe à 0,25 jeton/s ; avec 12 fils, 13 à 17 jetons/s. On fixe donc `num_thread` **dans les modèles de la VM**
(le back n'envoie rien, donc pas de rechargement et rien à changer sur le PC) :
```bash
for m in gemma3:4b nomic-embed-text; do
  docker exec -e OLLAMA_HOST=127.0.0.1:11434 smartshop-ollama sh -c "printf 'FROM $m\nPARAMETER num_thread 12\n' > /tmp/Modelfile && ollama create $m -f /tmp/Modelfile"
  docker exec -e OLLAMA_HOST=127.0.0.1:11434 smartshop-ollama ollama show $m --parameters
done
```

**Banc d'essai du 17/12 (12 fils, même question, réponse de 5 lignes)** :

| Modèle | Vitesse | Qualité |
|---|---|---|
| qwen2.5:3b | 16,8 jetons/s | réponse fausse (MX330 pour la 1440p) |
| llama3.2:3b | 17,6 jetons/s | moyen, mots en anglais |
| **gemma3:4b** | 13,2 jetons/s | juste, bon français : **retenu** |
| qwen3:4b | — | raisonne toujours en anglais malgré `think: false` |

**Sur le PC de démo** (ssh.exe est fourni avec Windows) :
```powershell
# Fenêtre 1 : le tunnel vers la VM (laisser la fenêtre ouverte pendant toute la démo)
ssh -N -L 11436:127.0.0.1:11434 <utilisateur>@<ip-de-la-VM>

# Fenêtre 2, dans le dossier du projet : vérifier le tunnel (doit lister gemma3:4b et nomic-embed-text)
curl.exe --noproxy "*" http://localhost:11436/api/tags

# Fenêtre 2 : le back appellera la VM ; on démarre la base, puis le back et le front SANS l'Ollama du PC
$env:OLLAMA_URL = "http://host.docker.internal:11436"
docker compose up -d --wait postgres     # --wait : rend la main quand la base est prête
docker compose --profile app up -d --build --no-deps backend frontend
docker compose logs -f backend     # attendre « RAG : 25 morceaux chargés » et « Préchauffage d'Ollama terminé »
```
- `--build` : reconstruit le back et le front après le dernier `git pull`. **Sans Internet** : construire une fois avant
  (avec Internet), puis lancer la même commande **sans `--build`**. `--build` ne touche que les services nommés, donc pas Ollama.
- `--no-deps` : ne démarre pas `ollama` ni `ollama-init` sur le PC (ni l'attente de la base : d'où le `--wait`
  au-dessus). Sans lui, `ollama-init` télécharge les modèles sur le PC (3,6 Go) alors qu'ils ne servent pas : le 17/12, ce téléchargement a rempli le disque C: et bloqué Docker.
  Testé le 17/12 (back dans Docker, Ollama sur la VM) : préchauffage de gemma3:4b en 8 s, nomic en 1 s, RAG chargé en 16 s.
- `$env:OLLAMA_URL` ne vaut que pour **cette fenêtre PowerShell** : relancer `up` depuis une autre fenêtre
  repasserait le back sur l'Ollama du PC. Vérifier avec `docker exec smartshop-backend printenv SPRING_AI_OLLAMA_BASE_URL`.
- **Avec la VM, les vérifications des sections 2 et 3 doivent viser la VM**, pas l'Ollama du PC (port 11435, s'il tourne) :
  mesurer avec `http://localhost:11436/api/generate` (même commande que la section 3, port 11436), et
  regarder les modèles chargés **sur la VM**, par le tunnel, depuis la fenêtre 2 du PC (sans `docker`, pour ne pas viser
  le conteneur du PC qui porte le même nom) : `curl.exe --noproxy "*" http://localhost:11436/api/ps`
  (liste les modèles chargés et leur `expires_at`, comme la colonne `UNTIL` d'`ollama ps`).
- Le back lancé **dans IntelliJ** (pour développer) appelle `localhost:11435` par défaut : garder le tunnel 11436 et ajouter
  `SPRING_AI_OLLAMA_BASE_URL=http://localhost:11436` dans les variables d'environnement de la configuration de lancement.
- `<utilisateur>` et `<ip-de-la-VM>` : voir la note de l'équipe (le dépôt est public, on n'y écrit pas les accès de l'école).
  L'adresse est attribuée automatiquement : la vérifier le matin (`ip -4 addr` sur la VM).
- `--noproxy "*"` : le PC de l'école a une variable `http_proxy`, et sans cette option curl envoie même `localhost`
  au proxy (erreur `SEC_E_INVALID_TOKEN`). Java ne lit pas cette variable : le back n'est pas concerné.

**Après la démo, sur la VM** (supprimer seulement ce qu'on a créé) :
```bash
docker stop smartshop-ollama && docker rm smartshop-ollama
docker volume rm smartshop-ollama
docker image rm ollama/ollama:0.40.22
```

## 4. Comptes de démo

| Rôle | Identifiant | Mot de passe |
|---|---|---|
| Administrateur | `admin@smartshop.fr` | `admin` |
| Client | `client@smartshop.fr` | `client` |

Ils sont créés au démarrage (`InitUtilisateurs`). Attention : `ddl-auto: create` efface et recrée
la base à chaque démarrage du back. Tout ce qui est créé pendant une répétition disparaît au redémarrage.

## 5. Ordre du scénario (7 étapes)

1. **Boutique** sans compte : page d'accueil, page Articles (filtres, pagination), fiche d'une configuration.
2. **Connexion** avec le compte client.
3. **Liste de souhaits** : ajouter une configuration, la retrouver dans la liste.
4. **Panier** : ajouter des configurations, valider la commande (achat simulé), voir l'historique.
5. **Chatbot**, dans les deux modes :
   - « Je cherche une config adaptée… » : répondre aux questions guidées ;
   - « Je sais ce dont j'ai besoin » : décrire un besoin ou une config existante.
   Le bot propose des configurations du catalogue, qu'on ajoute à la liste de souhaits.
6. **Administration** avec le compte admin : supprimer une pièce, puis montrer que la configuration
   qui l'utilisait devient incomplète (ni achetable, ni ajoutable à la liste de souhaits).
7. **Arrêt de la base** (`docker compose stop postgres`) : montrer le comportement du site, puis la relancer
   (`docker compose start postgres`).

Conseil : poser au chatbot, pendant la démo, une question déjà essayée en répétition.

## 6. Plan de secours

- **Vidéo du scénario complet** qui fonctionne, enregistrée la veille sur la machine de démo :
  sous Windows, Win+Alt+R (barre de jeu Xbox) enregistre la fenêtre active ; OBS Studio pour tout l'écran.
  La garder en local sur la machine de démo **et** sur une clé USB ou le Drive.
  Emplacement de la vidéo : ........
- **Captures d'écran** des réponses du chatbot dans les deux modes, à mettre dans le support PowerPoint.
- **Deuxième machine** prête (projet cloné, `docker compose --profile app up -d --build` déjà fait une fois,
  modèles téléchargés) si la première tombe.
- Avant la démo, arrêter les conteneurs des autres projets (`docker ps` pour les voir) : un deuxième Ollama prend de la mémoire et du processeur.
- Si le bot ne répond pas pendant la démo : ne pas attendre en silence, passer à l'étape suivante
  et montrer la vidéo du chatbot à la fin.
