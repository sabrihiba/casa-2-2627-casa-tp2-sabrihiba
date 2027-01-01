# Backend MeetMe

Le serveur Kotlin et Ktor expose l’API REST, stocke les comptes, préférences, favoris et messages dans SQLite avec Exposed, et appelle Gemini depuis le backend. Consultez le [README du projet](../README.md) pour les paramètres de configuration, l’architecture et le lancement complet.

```powershell
Copy-Item .env.example .env
.\gradlew.bat build
.\gradlew.bat run
```

Au premier lancement, le serveur charge le catalogue embarqué si SQLite est vide. Pour une base existante, définissez `DATABASE_PATH` avant le lancement. Les migrations ajoutent les champs manquants et activent les contraintes de clés étrangères. Le répertoire de données est ignoré par Git.

[Spécification OpenAPI](docs/openapi.yaml) · [Collection Postman TP2](docs/postman/KoMeet.postman_collection.json) · [Validation](../docs/validation.md).
