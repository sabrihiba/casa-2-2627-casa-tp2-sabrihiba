package fr.unica.miage.komeet.config

import java.nio.file.Files
import java.nio.file.Path

data class AppConfig(
    val port: Int,
    val host: String,
    val databasePath: String,
    val jwtSecret: String,
    val jwtIssuer: String,
    val jwtAudience: String,
    val jwtExpirationHours: Long,
    val randomUserApiUrl: String,
    val randomUserNationality: String,
    val randomUserImportCount: Int,
    val randomUserSeed: String,
    val autoImportOnStartup: Boolean,
    val corsAllowedHosts: List<String>,
    val useRandomUserSeed: Boolean = false,
    val geminiApiKey: String? = null,
    val geminiModel: String = "gemini-3.5-flash-lite"
) {
    companion object {
        fun load(
            directory: Path = Path.of("").toAbsolutePath(),
            environment: Map<String, String> = System.getenv(),
            setup: Boolean = false
        ): AppConfig {
            val settings = LocalConfiguration.load(directory, environment, setup)
            fun get(key: String, default: String): String =
                settings[key]?.trim()?.takeIf(String::isNotEmpty) ?: default

            val port = get("PORT", "8080").toIntOrNull() ?: 8080
            val host = get("HOST", "127.0.0.1")
            val defaultDatabase = if (Files.isRegularFile(directory.resolve("data/komeet-new.db"))) {
                "data/komeet-new.db"
            } else {
                "data/komeet.db"
            }
            val configuredPath = get("DATABASE_PATH", defaultDatabase)
            val databasePath = if (configuredPath == ":memory:") configuredPath
                else directory.resolve(configuredPath).toAbsolutePath().normalize().toString()
            val jwtSecret = settings.getValue("JWT_SECRET").trim()
            val jwtIssuer = get("JWT_ISSUER", "http://0.0.0.0:8080/")
            val jwtAudience = get("JWT_AUDIENCE", "komeet-api")
            val jwtExpirationHours = get("JWT_EXPIRATION_HOURS", "24").toLongOrNull() ?: 24L
            val randomUserApiUrl = get("RANDOM_USER_API_URL", "https://randomuser.me/api/")
            val randomUserNationality = get("RANDOM_USER_NATIONALITY", "fr")
            val randomUserImportCount = get("RANDOM_USER_IMPORT_COUNT", "50").toIntOrNull() ?: 50
            val randomUserSeed = get("RANDOM_USER_SEED", "komeet2027")
            val autoImportOnStartup = get("AUTO_IMPORT_ON_STARTUP", "true").toBoolean()
            val corsRaw = get("CORS_ALLOWED_HOSTS", "*")
            val corsAllowedHosts = corsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }

            return AppConfig(
                port = port,
                host = host,
                databasePath = databasePath,
                jwtSecret = jwtSecret,
                jwtIssuer = jwtIssuer,
                jwtAudience = jwtAudience,
                jwtExpirationHours = jwtExpirationHours,
                randomUserApiUrl = randomUserApiUrl,
                randomUserNationality = randomUserNationality,
                randomUserImportCount = randomUserImportCount,
                randomUserSeed = randomUserSeed,
                autoImportOnStartup = autoImportOnStartup,
                corsAllowedHosts = corsAllowedHosts,
                useRandomUserSeed = get("PROFILE_SEED_SOURCE", "bundled").equals("randomuser", ignoreCase = true),
                geminiApiKey = get("GEMINI_API_KEY", "").trim().ifEmpty { null },
                geminiModel = get("GEMINI_MODEL", "gemini-3.5-flash-lite").trim().ifEmpty { "gemini-3.5-flash-lite" }
            )
        }
    }
}
