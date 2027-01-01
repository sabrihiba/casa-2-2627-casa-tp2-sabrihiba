# Validation de MeetMe TP3

## Découverte, messagerie et apparence

- **Backend** · 41 tests automatisés réussis. Le test Gemini opt-in était désactivé pour cette exécution. Les nouveaux tests vérifient les interactions par compte, la migration des favoris et des conversations existants, la pagination avec filtres et la réinitialisation des seuls passages.
- **Android** · APK debug compilé, 13 tests réussis en debug et 13 en release. Le test DataStore rouvre le fichier entre les sélections clair, sombre et système.
- **Émulateur** · Sur Pixel 7, une fiche consultée est restée disponible. Un passage a persisté après relance, un nouveau favori est resté dans Favoris, et l’écran de fin a proposé de revoir les profils passés. La fiche gardait la mention « Personnage IA ». Le chat affichait la photo, le nom et l’historique, avec un en-tête sans mention IA.
- **Apparence** · Bascule clair–sombre et retour au clair sans redémarrage manuel. Le thème sombre est resté sélectionné après relance. Le mode automatique a suivi les deux réglages Android. La lisibilité a été vérifiée sur Découverte, la fiche, Favoris, Messages, le chat, les préférences, la connexion et l’inscription.
- **SQLite** · Le backend a été redémarré sur la même base de test. Le JWT précédent, l’exclusion du profil passé, les favoris et la conversation sont restés accessibles. Réinitialiser les passages a rendu le profil passé disponible. La base principale a été préservée.

[Mode clair](screenshots/apparence-clair.webp) · [Mode sombre](screenshots/apparence-sombre.webp) · [Découverte terminée](screenshots/decouverte-terminee.webp) · [Chat clair](screenshots/messagerie.png) · [Chat sombre](screenshots/messagerie-sombre.png)

## Validation de la configuration persistante

- Un premier `gradlew.bat run` dans une copie isolée sans `.env` ni variables MeetMe a créé la clé JWT locale et la base SQLite. Les 50 profils enrichis et les 50 portraits étaient accessibles. Le chat sans clé Gemini a renvoyé HTTP 503 avec `AI_NOT_CONFIGURED`.
- `setup.ps1` a conservé la clé JWT et enregistré la clé Gemini déjà fournie à l’environnement. La branche interactive a été vérifiée avec une saisie simulée de type `SecureString` et une clé de test. Relancer le script n’a pas redemandé de clé.
- Deux autres démarrages, avec `run.ps1` et `gradlew.bat run` dans de nouveaux processus PowerShell, ont accepté le JWT initial et retrouvé le même compte, le favori et l’historique. Le chat a utilisé Gemini réel et a conservé les accents et l’emoji du message.
- Une copie de `komeet-new.db` a été sélectionnée automatiquement. Tous les champs d’origine des comptes, profils, favoris, préférences, conversations et messages ont été comparés après lancement. La base originale a été ouverte en lecture seule.
- Sur le Pixel 7 virtuel, MeetMe a retrouvé le compte, le favori et la conversation Gemini. Après relance d’Android, la session était toujours ouverte et l’historique restait accessible.
- **38 tests backend réussis** dans la suite standard, avec le test Gemini opt-in sauté. Le parcours REST a exercé Gemini réel séparément. Les **12 tests Android debug et 12 tests release** ont été réexécutés avec succès. La tâche Gradle `assembleDebug` a également réussi.

## Validation initiale du TP3

## Backend et API

- `gradlew.bat build installDist --offline` a réussi. La suite comporte **32 tests réussis** et un test réel Gemini désactivé par défaut. Les tests SQLite utilisent des fichiers temporaires.
- Le test Gemini opt-in a réussi séparément avec `gemini-3.5-flash-lite`. Un échange REST réel a conservé exactement la saisie « À Nice, j’aime la pêche et les randonnées 🥾🌿 » avec sa suite de texte. L’historique REST et les messages enregistrés concordent.
- Les tests couvrent le JWT manquant ou expiré, les favoris requis, les entrées invalides, la pagination, les prompts et la mémoire, l’isolation par compte et personnage, l’idempotence, les envois concurrents, la suppression, la révocation d’accès pendant la génération et les erreurs IA sans écriture partielle.
- Une base vide a été initialisée avec 50 profils et les 50 WebP ont été vérifiés par HTTP sur une copie de la base existante. La migration ajoute `requestId` et conserve les lignes des tables existantes. La base d’origine a été ouverte en lecture seule.
- Le démarrage sans clé Gemini a permis la connexion et les favoris. L’envoi a renvoyé un HTTP 503 avec `AI_NOT_CONFIGURED` et l’historique est resté vide.
- OpenAPI a été chargé comme YAML et les références internes ont été résolues.

### UTF-8 sous Windows

Les octets HTTP se décodent en UTF-8 et la réponse JSON est servie avec `Content-Type: application/json`. Si Windows PowerShell 5 affiche des accents déformés dans la propriété `Content`, on peut décoder le flux brut avant de lire le JSON.

```powershell
$response = Invoke-WebRequest -UseBasicParsing http://127.0.0.1:8080/api/v1/profiles
[Text.Encoding]::UTF8.GetString($response.RawContentStream.ToArray()) | ConvertFrom-Json
```

## Android

L’APK debug standard a été compilé. Les **12 tests unitaires** ont réussi en debug et les mêmes **12 tests** ont réussi en release, dont le scénario de 401 concurrents et la relance d’un envoi avec le même identifiant. La version de validation a été installée sur le Pixel 7 virtuel `emulator-5554` (Android 17), avec un identifiant distinct et un compte de test.

| Parcours | Observation |
| --- | --- |
| Inscription, découverte et favoris | Création d’un compte, consultation de fiches et ajout de deux personnages depuis l’émulateur. |
| Chat avec deux interlocuteurs | Gaëtan a repris la Lune et le dimanche au second tour. Pierre a répondu sur son plat préféré avec un ton plus chaleureux. Les historiques sont distincts. |
| Persistance | Conversations retrouvées après relance de l’application, redémarrage de l’émulateur et redémarrage du backend sur le même fichier SQLite. |
| Préférences | Enregistrement du filtre `Femmes`, d’un âge minimum de 25 ans et du pays `France`. La découverte a affiché un profil correspondant. |
| Session expirée | Un JWT de durée nulle a déclenché un 401 protégé. Android a effacé la session et affiché la connexion avec le message d’expiration. Un mauvais mot de passe avait affiché son erreur propre. La reconnexion avec un JWT normal a rouvert la session. |
| Suppression | Annuler a conservé la conversation. Confirmer a retiré l’historique de Pierre et laissé celui de Gaëtan intact. Le retrait du favori a également été vérifié. |
| Visuels | Captures examinées en modes clair et sombre. Portraits lisibles, identifiant « Personnage IA » visible et champ de saisie utilisable avec le clavier. À environ 320 dp, le bouton Discuter, la saisie et l’envoi restent accessibles. Aucun crash MeetMe n’a été relevé dans Logcat pendant ces parcours. |

## Captures de l’émulateur

[Connexion](screenshots/connexion.png) · [Inscription](screenshots/inscription.png) · [Découverte](screenshots/decouverte.png) · [Fiche personnage](screenshots/profil.png) · [Favoris](screenshots/favoris.png) · [Liste des messages](screenshots/messages.png) · [Conversation avec Gaëtan](screenshots/messagerie.png) · [Conversation avec Pierre](screenshots/conversation-pierre.png) · [Messagerie sombre](screenshots/messagerie-sombre.png) · [Préférences](screenshots/preferences.png) · [Filtres enregistrés](screenshots/preferences-filtres.png) · [Session expirée](screenshots/session-expiree.png).
