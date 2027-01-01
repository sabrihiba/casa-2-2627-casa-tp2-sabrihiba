# KoMeet - Instructions 

## 1. Objectif

Le backend KoMeet est fourni. Votre travail consiste à
**l'installer, vérifier qu'il fonctionne, explorer son API, puis
compléter l'application mobile fournie**.

Vous n'avez pas à implémenter le serveur. L'objectif est de vous
concentrer sur Android et Kotlin.

## 2. Préparer l'environnement

Installez et vérifiez les outils suivants :

-   Android Studio, avec un SDK Android compatible avec le projet ;
-   un JDK correspondant à la version indiquée dans le `README.md` du
    backend ;
-   Git ;
-   Postman, pour tester les requêtes HTTP.

Récupérez le dépôt du projet : il contient deux répertoires :

- `back/` : le backend Kotlin / Ktor
- `front/` : le front Android en Kotlin / Jetpack Compose

## 3. Lancer le backend

Suivez les instructions du [back/README.md](./back/README.md) pour :

1.  configurer les variables d'environnement à partir de `.env.example`,
    si nécessaire ;
2.  initialiser la base SQLite et les profils de démonstration ;
3.  démarrer le serveur avec le Gradle Wrapper.
4.  tester l'API avec Postman.


## 4. Commencer le front Android

Une partie du front Android est déjà prête à l'emploi dans le dossier
`front/`. 

Suivez les instructions du [front/README.md](./front/README.md) pour savoir quel travail vous avez à faire. 

---

## 5. TD2 — KoMeet v1

Le TD2 complète l'application mobile KoMeet avec les fonctionnalités suivantes :

- Authentification des utilisateurs.
- Découverte et consultation des profils.
- Gestion des favoris.
- Préférences de recherche par âge, pays et genre.
- Personnalisation de l'interface graphique.
- Communication avec le backend Ktor.
- Persistance des données avec SQLite.

La version finale est disponible dans la release `tp2`.

## 6. TD3 — KoMeet v2 (en cours)

### 6.1. Objectif

Faire évoluer KoMeet vers une application intégrant une intelligence artificielle conversationnelle.

L'utilisateur pourra discuter avec les profils virtuels sélectionnés dans ses favoris. Chaque profil possédera une personnalité, une biographie, des centres d'intérêt et un style de conversation distincts.

### 6.2. Choix techniques

- Kotlin et Jetpack Compose pour l'application Android.
- Architecture MVVM pour la gestion des écrans.
- Navigation 3 pour la navigation.
- Koin pour l'injection de dépendances.
- Ktor pour le backend et les communications HTTP.
- SQLite et Exposed pour la persistance.
- Google Gemini API pour la génération des réponses conversationnelles.
- Prompt Engineering pour la personnalisation des réponses.
- Authentification JWT pour la sécurisation des conversations.

L'intégration de Gemini sera réalisée exclusivement dans le backend. La clé API sera configurée par variable d'environnement et ne sera jamais publiée sur GitHub.

### Enrichissement des profils

Chaque profil représente un personnage virtuel disposant :

- De traits de personnalité.
- D'une biographie fictive.
- De centres d'intérêt.
- D'un domaine professionnel.
- D'un style de conversation.

Les personnalités sont générées en Kotlin de manière déterministe
à partir des identifiants des profils et enregistrées dans SQLite.

Une migration automatique permet de conserver les données du TD2
sans recréer la base de données.

Ces informations serviront de contexte à l'intelligence artificielle
afin de produire des conversations personnalisées et cohérentes.
#### Justification du choix technique

Nous avons choisi une génération déterministe en Kotlin plutôt
qu'une génération des biographies par Gemini afin de :

- Réduire le nombre d'appels à l'API Gemini.
- Garantir la stabilité des personnalités.
- Réduire les coûts et le temps de traitement.
- Assurer la cohérence entre les descriptions et les conversations.

Le système repose sur dix archétypes de personnalité fictifs,
avec des variations dans les centres d'intérêt.

Gemini sera utilisé pour générer les réponses personnalisées
pendant les conversations.
### 6.3. Fonctionnalités prévues

- Enrichissement des profils existants avec des caractéristiques fictives et persistantes.
- Affichage des biographies et personnalités dans l'application.
- Conversations avec les profils favoris.
- Réponses naturelles, bienveillantes et adaptées au caractère de chaque profil.
- Cohérence entre le descriptif du profil et ses réponses.
- Enregistrement et récupération de l'historique des conversations.
- Interface de messagerie intégrée à l'application Android.
- Identification des interlocuteurs comme profils virtuels IA.
- Gestion des erreurs et des temps de réponse du service IA.

### Affichage des personnages virtuels

Les profils enrichis sont récupérés depuis SQLite
via le repository Exposed et exposés par l'API REST Ktor.

Les DTO du backend et du frontend ont été enrichis
avec cinq nouveaux attributs :

- personality
- biography
- interests
- occupation
- conversationStyle

L'interface Jetpack Compose affiche désormais les
personnalités sur les cartes de découverte et les
informations complètes dans les fiches détaillées.

Les profils sont identifiés comme des personnages
virtuels afin de distinguer les futures conversations
générées par intelligence artificielle.

Les fonctionnalités du TD2 sont conservées.

### Gestion des conversations et de l'historique

Le TD3 introduit deux nouvelles tables SQLite :

- ConversationEntity : association entre un utilisateur
  et un personnage virtuel.
- ChatMessageEntity : stockage des messages échangés.

Chaque utilisateur possède une conversation distincte
avec chaque personnage.

Les messages contiennent leur rôle (USER ou ASSISTANT),
leur contenu et leur date de création.

Un repository basé sur Exposed permet de créer,
récupérer et supprimer les conversations ainsi que
d'enregistrer et consulter leur historique.

L'historique est conçu pour fournir un contexte aux
futures réponses générées par Gemini.

### Intégration de Gemini AI

KoMeet v2 utilise Google Gemini pour générer les réponses
des personnages virtuels.

#### Choix techniques

- Modèle : Gemini 3.5 Flash-Lite.
- Communication : API REST.
- Client HTTP : Ktor Client avec CIO.
- Sérialisation : Kotlinx Serialization.
- Interface d'abstraction : ChatAiClient.
- Implémentation : GeminiClient.

#### Sécurité

La clé API est configurée via GEMINI_API_KEY et le modèle
via GEMINI_MODEL.

Aucune clé API n'est stockée dans le code source
ou dans l'application Android.

### Personnalisation des conversations et mémoire

KoMeet utilise le Prompt Engineering pour adapter
les réponses générées par Gemini à chaque personnage.

Le prompt contient :

- Le prénom, l'âge et le genre du personnage.
- Sa personnalité et sa biographie.
- Ses centres d'intérêt.
- Son activité.
- Son style de conversation.

Les 20 derniers messages sont transmis au modèle
afin de maintenir la cohérence des échanges.

L'intégralité des conversations reste enregistrée
dans SQLite.

Le service ConversationService assure :

- La vérification des favoris.
- La validation des messages.
- La construction du prompt.
- La récupération de l'historique.
- La génération des réponses avec Gemini.
- La sauvegarde transactionnelle des échanges.

Les coordonnées personnelles des profils ne sont
pas incluses dans le prompt.

### Étape 7 — API REST de messagerie intelligente

Le backend Ktor expose de nouveaux endpoints permettant aux
utilisateurs authentifiés de discuter avec leurs profils favoris.

#### Endpoints

| Méthode | Endpoint | Description |
|---|---|---|
| POST | /api/v1/chat/{profileId}/messages | Envoyer un message et obtenir une réponse IA |
| GET | /api/v1/chat/{profileId}/messages | Récupérer l'historique des messages |
| DELETE | /api/v1/chat/{profileId} | Supprimer une conversation |

#### Fonctionnalités

- Authentification JWT.
- Vérification de l'appartenance du profil aux favoris.
- Génération de réponses personnalisées avec Gemini.
- Prise en compte de la personnalité, de la biographie et des intérêts.
- Conservation de l'historique dans SQLite.
- Pagination de l'historique par curseur.
- Isolation des conversations entre les comptes utilisateurs.
- Gestion des erreurs de validation et des erreurs du service IA.

#### Configuration

Variables d'environnement nécessaires au lancement :

- GEMINI_API_KEY : clé API Gemini.
- GEMINI_MODEL : modèle de génération utilisé.
- DATABASE_PATH : chemin de la base de données SQLite.

Le modèle choisi est gemini-3.5-flash-lite.

La clé API est conservée exclusivement côté backend et ne doit
jamais être publiée sur GitHub.

#### Choix techniques

L'intégration repose sur une architecture en couches séparant
les routes REST, les services métier, les repositories et le
client Gemini.

Cette séparation facilite les tests, la maintenance et le
remplacement éventuel du fournisseur d'intelligence artificielle.

#### Possibilités d'évolution

- Mémoire conversationnelle à long terme.
- Résumé automatique des anciennes conversations.
- Personnalisation avancée des personnages.
- Génération des réponses en streaming.
#### Possibilités d'évolution

- Intégration d'autres modèles de langage.
- Utilisation d'un LLM local.
- Mémoire conversationnelle avancée.
- Streaming des réponses.

Documentation :
https://ai.google.dev/api/generate-content
### 6.4. Possibilités d'évolution

- Conversations vocales avec Speech-to-Text et Text-to-Speech.
- Résumé automatique des conversations longues.
- Prise en charge de plusieurs fournisseurs IA.
- Personnalisation avancée des profils virtuels.
- Recherche dans l'historique des conversations.

### 6.5. Livraison

- Repository GitHub commun aux TD2 et TD3.
- Release `tp2` pour la version initiale.
- Release `tp3` pour la version conversationnelle.
- Vidéo de démonstration du produit fonctionnel.

Date limite : 3 janvier 2027.