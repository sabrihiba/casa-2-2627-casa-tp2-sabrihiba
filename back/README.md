# Backend MeetMe

Le serveur Kotlin et Ktor expose l’API REST, stocke les comptes, préférences, favoris et messages dans SQLite avec Exposed, et appelle Gemini depuis le backend. Le [README principal](../README.md) présente la configuration et le lancement d’Android.

```powershell
.\setup.ps1
.\run.ps1
```

`setup.ps1` prépare la clé JWT locale persistante et propose de stocker votre clé Gemini dans `.env`. Depuis un nouveau terminal, `.\run.ps1` ou `.\gradlew.bat run` charge la configuration et démarre le backend. Les variables d’environnement priment sur `.env`, puis sur les valeurs par défaut. En production, fournissez un secret JWT persistant d’au moins 32 octets.

Le chemin SQLite par défaut reprend `data/komeet-new.db` si ce fichier existe. Une base vide est initialisée avec le catalogue embarqué. Une base existante est migrée sur place.

[Spécification OpenAPI](docs/openapi.yaml) · [Collection Postman TP2](docs/postman/KoMeet.postman_collection.json) · [Validation](../docs/validation.md).
