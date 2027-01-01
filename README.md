# MeetMe

MeetMe est la version personnalisée de KoMeet réalisée pour le TD3 MAD-AI. L’application Android permet de découvrir des personnages fictifs, de constituer une liste de favoris et de discuter avec eux. La version KoMeet du TP2 reste disponible dans la [release tp2](https://github.com/sabrihiba/casa-2-2627-casa-tp2-sabrihiba/releases/tag/tp2).

## Fonctionnalités

- **TP2** · Inscription, connexion et déconnexion, découverte, fiches détaillées, favoris et filtres par âge, pays et genre.
- **TP3** · Cinquante personnages adultes avec portraits, personnalité, biographie, activité, centres d’intérêt et style conversationnel. Les favoris donnent accès à la messagerie et au récapitulatif des conversations.
- **Messagerie** · Réponses Gemini ancrées dans le profil, historique paginé, réessai en cas d’erreur, suppression avec confirmation et récupération de l’historique après redémarrage.
- **Identité visuelle** · Logo à deux bulles, icône et écran de lancement MeetMe, portraits en grand format, raccourcis en bas de l’écran et palettes lavande et prune adaptées aux modes clair et sombre.

<p>
  <img src="docs/screenshots/decouverte.png" alt="Découverte des personnages sur Android" width="205">
  <img src="docs/screenshots/favoris.png" alt="Deux personnages favoris et leurs boutons Discuter" width="205">
  <img src="docs/screenshots/messagerie-sombre.png" alt="Conversation avec Gaëtan en mode sombre" width="205">
</p>

## Lancer sous Windows

Prérequis · JDK 21, Android Studio, SDK Android 36 et un émulateur Android 8 ou ultérieur. Le dépôt contient les deux Gradle Wrappers.

```powershell
git clone https://github.com/sabrihiba/casa-2-2627-casa-tp2-sabrihiba.git
cd casa-2-2627-casa-tp2-sabrihiba
cd back
Copy-Item .env.example .env
```

Renseignez éventuellement `GEMINI_API_KEY` et `JWT_SECRET` dans le fichier local `back/.env`. Les variables d’environnement priment sur ce fichier. Laissez la clé Gemini vide pour explorer les profils, favoris, préférences et historiques sur une installation qui en possède déjà. L’envoi affiche alors le message « Gemini n’est pas configuré sur le serveur ».

```powershell
.\gradlew.bat run
```

| Variable | Valeur ou usage |
| --- | --- |
| `HOST`, `PORT` | `127.0.0.1`, `8080` par défaut |
| `DATABASE_PATH` | `data/komeet.db`, relatif à `back`. Pour réutiliser la base du TP3, indiquez `data/komeet-new.db`. |
| `JWT_SECRET` | Secret aléatoire d’au moins 32 octets pour conserver les sessions au redémarrage. Sans valeur, le serveur local génère un secret temporaire au démarrage. |
| `GEMINI_API_KEY` | Clé Google AI Studio, dans le backend uniquement |
| `GEMINI_MODEL` | `gemini-3.5-flash-lite` par défaut |
| `PROFILE_SEED_SOURCE` | `bundled` pour le catalogue fourni, `randomuser` pour l’ancien import |
| `AUTO_IMPORT_ON_STARTUP` | `true` pour initialiser une base vide |
| `RANDOM_USER_IMPORT_COUNT` | `50` par défaut, nombre maximal de personnages à importer |

Ouvrez le dossier `front` dans Android Studio, sélectionnez JDK 21 pour Gradle, démarrez un émulateur et exécutez la configuration `app`. Android contacte le serveur via `http://10.0.2.2:8080`. Créez un compte, ajoutez un personnage aux favoris, puis ouvrez **Favoris**, **Discuter**.

Pour un téléphone physique connecté en USB, activez le débogage USB, exécutez `adb reverse tcp:8080 tcp:8080` et compilez depuis `front` avec `.\gradlew.bat :app:installDebug -PmeetmeApiUrl=http://127.0.0.1:8080`. Pour un déploiement réseau, configurez une URL HTTPS avec la même propriété Gradle et un JWT secret propre au déploiement.

## Architecture

```mermaid
flowchart LR
    A["Android · Kotlin, Compose, MVVM, Koin"] -->|"JSON / JWT · Ktor Client"| B["API REST · Ktor"]
    B --> C["Services · profils, favoris, conversations"]
    C --> D["SQLite · JetBrains Exposed"]
    C -->|"Consignes du personnage et historique récent"| E["Google Gemini API"]
    B --> F["Portraits WebP embarqués"]
```

Navigation 3 sépare l’inscription et la connexion des écrans du compte. Koin injecte les ViewModels et les repositories. Android conserve la session dans DataStore. Le client Ktor efface le jeton et les données de session quand une requête authentifiée reçoit un 401 pour ce même jeton. La navigation revient alors à la connexion. Une réponse tardive d’une session précédente ne peut pas effacer la nouvelle session.

Le serveur Ktor vérifie la signature, l’émetteur, l’audience, l’expiration et l’existence du compte. Exposed applique les migrations SQLite sur place. Les tables `ConversationEntity` et `ChatMessageEntity` isolent chaque paire compte–personnage. Les messages sont ordonnés par identifiant, et la suppression d’un compte ou d’un personnage entraîne celle des échanges liés. Un envoi relancé avec le même UUID renvoie le même échange.

### Gemini et mémoire

Kotlin attribue un archétype et des variantes de centres d’intérêt à partir de l’identifiant du personnage. Le backend fournit à Gemini son prénom, son âge, sa localisation, sa biographie, ses intérêts, son activité et son ton, puis les vingt derniers messages au maximum et le nouveau texte. Il ne transmet pas le compte, son adresse e-mail, son jeton ou ses préférences. Le texte écrit par l’utilisateur fait partie de l’échange transmis à Google.

Les consignes demandent un ton naturel et bienveillant, une réponse fidèle à la biographie et une présentation claire comme personnage fictif. Les deux messages sont enregistrés ensemble après réception d’une réponse exploitable. Sans clé ou en cas d’échec du fournisseur, l’utilisateur garde son brouillon et peut réessayer.

### Portraits

Les 50 portraits WebP uniques ont été générés avec OpenAI ImageGen. Cinq planches ont été préparées à partir de l’âge, du genre, de l’activité et du caractère de chaque personnage. Les photos retenues ont été découpées en carrés de 352 × 352 pixels et compressées. Chaque fichier porte l’UUID du profil et est servi depuis `/portraits/`. Le client affiche des initiales si le portrait est absent ou inaccessible. Le catalogue repose sur des identifiants compatibles avec la base existante et ne contient aucune coordonnée de compte.

Pour compléter ou remplacer un portrait, générer une photo d’adulte fictif qui correspond au personnage, cadrer le visage et les épaules, exporter en WebP 352 × 352 et enregistrer dans `back/src/main/resources/portraits/<UUID>.webp`. Pour un nouveau personnage du catalogue, ajouter son entrée à `meetme-characters.json` avec le même UUID. La clé Gemini listait également des modèles d’image lors de la validation. Leur génération n’a pas été utilisée dans ce projet.

## API REST

| Méthode et route | Résultat |
| --- | --- |
| `GET /health` | État du serveur et de SQLite |
| `POST /api/v1/auth/register`, `POST /api/v1/auth/login` | Création du compte et obtention d’un JWT |
| `GET /api/v1/profiles`, `GET /api/v1/profiles/{id}` | Catalogue et profil enrichi |
| `GET /api/v1/favorites`, `POST/DELETE /api/v1/favorites/{profileId}` | Gestion des favoris |
| `GET/PUT /api/v1/preferences` | Filtres de découverte |
| `GET /api/v1/chat` | Conversations actives du compte |
| `GET /api/v1/chat/{profileId}/messages` | Page d’historique dans l’ordre chronologique |
| `POST /api/v1/chat/{profileId}/messages` | Envoi et réponse du personnage |
| `DELETE /api/v1/chat/{profileId}` | Suppression de l’historique |

Les routes de chat nécessitent `Authorization: Bearer <jeton>`. L’envoi et la lecture requièrent un personnage adulte actuellement favori. L’historique encore stocké reste supprimable après le retrait du favori. Voir la [spécification OpenAPI](back/docs/openapi.yaml) pour les paramètres, schémas et erreurs.

## Tests et démonstration

```powershell
# Depuis back
.\gradlew.bat build
$env:KOMEET_GEMINI_SMOKE = '1'  # nécessite GEMINI_API_KEY dans l’environnement du processus
.\gradlew.bat test --tests '*GeminiSmokeTest'
Remove-Item Env:KOMEET_GEMINI_SMOKE
# Depuis front
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

La suite backend utilise SQLite temporaire et un faux client IA. Le test Gemini est opt-in. Les [résultats de validation](docs/validation.md) décrivent les vérifications exécutées. Le [scénario de démonstration](docs/demo.md) fournit le déroulé et le texte oral. Le lien vidéo sera ajouté après l’enregistrement.

## Évolutions possibles

Recherche dans les messages, résumés opt-in pour les longs échanges, tests UI sur d’autres tailles d’écran et séparation du catalogue statique et des contenus administrables. La version actuelle cible un serveur Ktor unique qui sérialise les envois par conversation.
