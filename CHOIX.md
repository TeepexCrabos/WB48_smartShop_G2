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

## Génération du socle
Les 34 fichiers ont été produits à partir des modèles de `kit-etnc.zip` avec Velocity (le moteur de modèles d'IntelliJ),
hors de l'IDE, sans réécriture à la main.
Le modèle `SecuriteExceptionHandler` installé dans l'IntelliJ d'un des postes était plus ancien que celui du zip :
c'est celui du zip qui a été pris (401 si personne n'est connecté, comme dans le guide 3.12).
