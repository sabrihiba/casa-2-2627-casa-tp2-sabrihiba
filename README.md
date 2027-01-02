# MeetMe

MeetMe est la version personnalisée de KoMeet réalisée pour le TD3 MAD-AI. L’application Android permet de découvrir des personnages fictifs, de constituer une liste de favoris et de discuter avec eux. La version KoMeet du TP2 reste disponible dans la [release tp2](https://github.com/sabrihiba/casa-2-2627-casa-tp2-sabrihiba/releases/tag/tp2).

## Fonctionnalités

- **TP2** · Inscription, connexion et déconnexion, découverte, fiches détaillées, favoris et filtres par âge, pays et genre.
- **TP3** · Cinquante personnages adultes avec portraits, personnalité, biographie, activité, centres d’intérêt et style conversationnel. Les favoris donnent accès à la messagerie et au récapitulatif des conversations.
- **Découverte** · Les profils passés, ajoutés aux favoris ou déjà contactés sont exclus par compte avant l’application de la pagination. Les filtres d’âge, de genre et de pays suivent les préférences enregistrées. Une fiche simplement consultée reste disponible.
- **Messagerie** · Réponses Gemini ancrées dans le profil, historique paginé, réessai en cas d’erreur, suppression avec confirmation et récupération de l’historique après redémarrage.
- **Apparence** · Dans **Profil → Apparence**, choisissez **Mode clair**, **Mode sombre** ou **Suivre le système**. Le thème s’applique immédiatement à toute l’application et le choix reste enregistré sur l’appareil.

Quand la découverte est terminée, **Revoir les profils passés** réinitialise uniquement les passages. Les favoris et conversations restent dans leurs onglets. L’en-tête de conversation affiche la photo et le nom du personnage. Sa fiche indique qu’il est virtuel. Les [captures du mode clair](docs/screenshots/apparence-clair.webp) et du [mode sombre](docs/screenshots/apparence-sombre.webp) montrent le sélecteur dans l’application.

<p>
  <img src="docs/screenshots/decouverte.png" alt="Découverte des personnages sur Android" width="205">
  <img src="docs/screenshots/favoris.png" alt="Deux personnages favoris et leurs boutons Discuter" width="205">
  <img src="docs/screenshots/messagerie-sombre.png" alt="Conversation avec Gaëtan en mode sombre" width="205">
</p>

## Première installation sous Windows

Utilisez la [release tp3 à jour](https://github.com/sabrihiba/casa-2-2627-casa-tp2-sabrihiba/releases/tag/TP3) ou la branche `main`. Prérequis · JDK 21, Android Studio, SDK Android 36 et un émulateur Android 8 ou ultérieur. Les deux Gradle Wrappers sont fournis.

```powershell
git clone https://github.com/sabrihiba/casa-2-2627-casa-tp2-sabrihiba.git
cd casa-2-2627-casa-tp2-sabrihiba
cd back
.\setup.ps1
.\run.ps1
```

Le script prépare `back/.env` et crée une clé JWT aléatoire si nécessaire. Il propose d’activer Gemini quand aucune clé utilisable n’est configurée. Répondez `o` et saisissez votre propre clé Google AI Studio dans la saisie masquée. La clé reste dans le fichier local `.env`, ignoré par Git. Vous pouvez choisir de continuer sans Gemini ou exécuter `.\setup.ps1 -SansGemini` pour une installation sans invite. Si une clé existe déjà dans l’environnement et que le fichier local n’en contient aucune, `setup.ps1` la conserve dans `.env`.

Ouvrez ensuite `front` dans Android Studio, sélectionnez JDK 21 pour Gradle, démarrez un émulateur et exécutez la configuration `app`. Android contacte `http://10.0.2.2:8080`. Créez un compte une fois, ajoutez un personnage aux favoris puis choisissez **Discuter**.

## Lancements suivants

Depuis `back`, exécutez simplement `.\run.ps1` ou `.\gradlew.bat run` et lancez MeetMe depuis Android Studio. Le serveur réutilise la clé JWT de `.env`, donc les sessions valides restent utilisables après redémarrage. Les comptes, favoris et conversations restent dans SQLite.

Les variables d’environnement priment sur `.env`, puis viennent les valeurs par défaut. `.env.example` documente les réglages facultatifs.

| Variable | Valeur ou usage |
| --- | --- |
| `MEETME_ENV` | `development` par défaut. En `production`, fournissez un JWT secret privé et persistant, y compris pour une écoute locale. |
| `HOST`, `PORT` | `127.0.0.1` et `8080` par défaut |
| `DATABASE_PATH` | Chemin relatif à `back` ou absolu. Sans valeur explicite, MeetMe reprend `data/komeet-new.db` si elle existe, sinon utilise `data/komeet.db`. |
| `JWT_SECRET` | Clé locale générée et conservée dans `.env`. En production ou pour écouter hors de la boucle locale, fournissez un secret privé d’au moins 32 octets. |
| `GEMINI_API_KEY`, `GEMINI_MODEL` | Clé propre à l’installation, côté serveur. Modèle `gemini-3.5-flash-lite` par défaut. |
| `PROFILE_SEED_SOURCE`, `AUTO_IMPORT_ON_STARTUP` | Catalogue embarqué `bundled` et import sur base vide activé par défaut. |
| `RANDOM_USER_IMPORT_COUNT`, `RANDOM_USER_SEED` | Jusqu’à 50 personnages. Seed `komeet2027` pour le mode d’import facultatif `randomuser`. |

### Dépannage

- **Secret JWT invalide** · En développement local, relancez `.\setup.ps1`. Une variable d’environnement invalide est prioritaire. Retirez-la avec `Remove-Item Env:JWT_SECRET` si vous souhaitez revenir à la clé locale. Une ancienne configuration d’exemple qui écoute sur toutes les interfaces est ramenée en boucle locale lors de sa migration.
- **Compte ou historique absent** · Vérifiez le chemin SQLite affiché au démarrage. Une variable ou une ligne `DATABASE_PATH` explicite reste prioritaire.
- **Gemini indisponible** · Sans clé, les profils, favoris, préférences et historiques restent accessibles. L’envoi indique que Gemini n’est pas configuré. Relancez `.\setup.ps1` pour activer Gemini ou modifiez `GEMINI_MODEL` dans `.env`.
- **Scripts bloqués ou port occupé** · Lancez un script du dépôt avec `powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\setup.ps1` si nécessaire. Après installation, `.\gradlew.bat run` peut lancer directement le serveur. Si le port 8080 est occupé, libérez-le ou configurez le même port dans le serveur et l’URL de l’application Android.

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

Le serveur Ktor vérifie la signature, l’émetteur, l’audience, l’expiration et l’existence du compte. Exposed applique les migrations SQLite sur place. La table `DiscoveryInteractionEntity` mémorise les passages et les rencontres par compte. Elle reprend les favoris présents et les conversations qui contiennent déjà des messages. Une rencontre enregistrée reste exclue de Découverte après le retrait du favori ou la suppression de l’historique. Les passages effectués avant cette version étaient locaux à l’écran et ne peuvent pas être récupérés. Les tables `ConversationEntity` et `ChatMessageEntity` isolent chaque paire compte–personnage. Les messages sont ordonnés par identifiant, et la suppression d’un compte ou d’un personnage entraîne celle des échanges liés. Un envoi relancé avec le même UUID renvoie le même échange.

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
| `GET /api/v1/discovery` | Liste paginée des profils disponibles pour le compte et ses préférences |
| `PUT /api/v1/discovery/passed/{profileId}` | Enregistrement d’un passage |
| `DELETE /api/v1/discovery/passed` | Réinitialisation des passages du compte |
| `GET /api/v1/favorites`, `POST/DELETE /api/v1/favorites/{profileId}` | Gestion des favoris |
| `GET/PUT /api/v1/preferences` | Filtres de découverte |
| `GET /api/v1/chat` | Conversations actives du compte |
| `GET /api/v1/chat/{profileId}/messages` | Page d’historique dans l’ordre chronologique |
| `POST /api/v1/chat/{profileId}/messages` | Envoi et réponse du personnage |
| `DELETE /api/v1/chat/{profileId}` | Suppression de l’historique |

Les routes de chat nécessitent `Authorization: Bearer <jeton>`. L’envoi et la lecture requièrent un personnage adulte actuellement favori. L’historique encore stocké reste supprimable après le retrait du favori. Voir la [spécification OpenAPI](back/docs/openapi.yaml) pour les paramètres, schémas et erreurs.

## Tests

```powershell
# Depuis back
.\gradlew.bat build
$env:KOMEET_GEMINI_SMOKE = '1'  # nécessite GEMINI_API_KEY dans l’environnement du processus
.\gradlew.bat test --tests '*GeminiSmokeTest'
Remove-Item Env:KOMEET_GEMINI_SMOKE
# Depuis front
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

La suite backend utilise SQLite temporaire et un faux client IA. Le test Gemini est opt-in. Les [résultats de validation](docs/validation.md) décrivent les vérifications exécutées.

## Vidéo de démonstration

[Regarder la démonstration de MeetMe sur YouTube](https://youtu.be/0j7RoKImwnc?si=xpgafhUj_SHtA2Zr)

Le [scénario de démonstration](docs/demo.md) fournit le déroulé et le texte oral.

## Évolutions possibles

Recherche dans les messages, résumés opt-in pour les longs échanges, tests UI sur d’autres tailles d’écran et séparation du catalogue statique et des contenus administrables. La version actuelle cible un serveur Ktor unique qui sérialise les envois par conversation.
