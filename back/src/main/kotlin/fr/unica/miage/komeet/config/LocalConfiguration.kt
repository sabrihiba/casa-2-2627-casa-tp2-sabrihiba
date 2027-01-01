package fr.unica.miage.komeet.config

import io.github.cdimascio.dotenv.Dotenv
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.nio.file.StandardOpenOption.CREATE
import java.nio.file.StandardOpenOption.WRITE
import java.security.SecureRandom
import java.util.Base64

internal object LocalConfiguration {
    private const val JWT = "JWT_SECRET"
    private const val GEMINI = "GEMINI_API_KEY"
    private val loopbackHosts = setOf("127.0.0.1", "localhost", "::1")
    private val legacyWildcardHosts = setOf("0.0.0.0", "::")
    private val assignment = Regex("""^\s*([\w.\-]+)\s*=""")

    @Synchronized
    fun load(directory: Path, environment: Map<String, String>, setup: Boolean): Map<String, String> {
        try {
            val file = directory.resolve(".env")
            val initial = read(file)
            val environmentName = (environment["MEETME_ENV"] ?: initial["MEETME_ENV"])
                .orEmpty().trim().ifEmpty { "development" }
            require(environmentName in setOf("development", "production")) {
                "MEETME_ENV doit être development ou production."
            }
            // Deployments use a provisioned secret and never write local configuration.
            if (environmentName == "production") return deploymentSettings(initial, environment, setup)
            val requestedHost = (environment["HOST"] ?: initial["HOST"]).orEmpty().trim().ifEmpty { "127.0.0.1" }
            if (requestedHost !in loopbackHosts && !legacyLocalInstall(initial, environment)) {
                return deploymentSettings(initial, environment, setup)
            }

            FileChannel.open(directory.resolve(".env.lock"), CREATE, WRITE).use { channel ->
                channel.lock().use {
                    val values = read(file)
                    return initializeLocal(file, values, environment, setup)
                }
            }
        } catch (_: IOException) {
            throw IllegalArgumentException("Impossible de lire ou d’écrire la configuration .env dans $directory.")
        }
    }

    private fun deploymentSettings(
        values: Map<String, String>,
        environment: Map<String, String>,
        setup: Boolean
    ): Map<String, String> {
        require(!setup) {
            "L’installation automatique exige HOST=127.0.0.1 en développement. Configurez le déploiement séparément."
        }
        val settings = values + environment
        require(validSecret(settings[JWT]?.trim())) {
            "Définissez un JWT_SECRET privé d’au moins 32 octets en production ou pour une écoute hors de la boucle locale."
        }
        return settings
    }

    private fun initializeLocal(
        file: Path,
        values: Map<String, String>,
        environment: Map<String, String>,
        setup: Boolean
    ): Map<String, String> {
        val settings = values + environment
        val updates = mutableMapOf<String, String>()
        if (legacyLocalInstall(values, environment)) {
            updates["HOST"] = "127.0.0.1"
        } else if (settings["HOST"]?.trim()?.let { it.isNotEmpty() && it !in loopbackHosts } == true ||
            settings["MEETME_ENV"]?.trim() == "production"
        ) {
            return deploymentSettings(values, environment, setup)
        }

        val injectedSecret = environment[JWT]?.trim()?.takeIf(String::isNotEmpty)
        require(injectedSecret == null || validSecret(injectedSecret)) {
            "La variable d’environnement JWT_SECRET est invalide. Retirez-la pour utiliser la clé locale ou fournissez un secret privé d’au moins 32 octets."
        }
        val fileSecret = values[JWT]?.trim()?.takeIf(::validSecret)
        val jwt = injectedSecret ?: fileSecret ?: newSecret()
        if (fileSecret == null && (injectedSecret == null || setup)) updates[JWT] = jwt

        if (setup && values[GEMINI].isNullOrBlank()) {
            environment[GEMINI]?.trim()?.takeIf(String::isNotEmpty)?.let { updates[GEMINI] = it }
        }

        if (updates.isNotEmpty()) write(file, updates)
        return settings + updates + (JWT to jwt)
    }

    private fun read(file: Path): Map<String, String> {
        if (!Files.exists(file)) return emptyMap()
        return try {
            Dotenv.configure()
                .directory(file.parent.toString())
                .ignoreIfMalformed()
                .load()
                .entries(Dotenv.Filter.DECLARED_IN_ENV_FILE)
                .associate { it.key to it.value }
        } catch (_: RuntimeException) {
            throw IllegalArgumentException("Impossible de lire le fichier de configuration .env.")
        }
    }

    private fun write(file: Path, updates: Map<String, String>) {
        val lines = if (Files.exists(file)) Files.readAllLines(file) else emptyList()
        val remaining = updates.toMutableMap()
        val result = lines.mapNotNull { line ->
            val key = assignment.find(line.removePrefix("\uFEFF"))?.groupValues?.get(1)
            if (key == null || key !in updates) line else remaining.remove(key)?.let { "$key=${quoted(it)}" }
        } + remaining.map { (key, value) -> "$key=${quoted(value)}" }

        val temporary = Files.createTempFile(file.parent, ".env.", ".tmp")
        try {
            Files.write(temporary, result)
            try {
                Files.move(temporary, file, ATOMIC_MOVE, REPLACE_EXISTING)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary, file, REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    private fun quoted(value: String): String {
        require(value.none { it == '\n' || it == '\r' || it == '\u0000' }) {
            "Un secret à enregistrer dans .env doit tenir sur une ligne."
        }
        return when {
            '"' !in value -> "\"$value\""
            '\'' !in value -> "'$value'"
            else -> throw IllegalArgumentException("Le secret contient des guillemets incompatibles avec l’enregistrement automatique dans .env.")
        }
    }

    private fun validSecret(value: String?): Boolean =
        value != null && value.toByteArray(Charsets.UTF_8).size >= 32 && !legacySecret(value)

    private fun legacySecret(value: String?): Boolean =
        value?.startsWith("komeet-dev-secret-key-change-in-production-") == true

    private fun legacyLocalInstall(values: Map<String, String>, environment: Map<String, String>): Boolean =
        environment["HOST"]?.trim()?.let { it.isEmpty() || it in loopbackHosts } != false &&
            values["HOST"]?.trim() in legacyWildcardHosts && legacySecret(values[JWT]?.trim())

    private fun newSecret(): String =
        Base64.getEncoder().encodeToString(ByteArray(32).also { SecureRandom().nextBytes(it) })
}
