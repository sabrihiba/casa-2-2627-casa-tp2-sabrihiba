package fr.unica.miage.komeet.config

import java.nio.file.Files
import java.nio.file.Path
import java.util.Base64
import java.util.concurrent.Executors
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class AppConfigTest {
    @TempDir
    lateinit var root: Path

    private val envFile get() = root.resolve(".env")

    @Test
    fun `first local run creates a unique persistent JWT without requiring Gemini`() {
        val first = AppConfig.load(root, emptyMap())
        val later = AppConfig.load(root, emptyMap())
        assertEquals(32, Base64.getDecoder().decode(first.jwtSecret).size)
        assertTrue(first.jwtSecret == later.jwtSecret)
        assertTrue(Files.isRegularFile(envFile))
        assertNull(first.geminiApiKey)
        assertEquals("gemini-3.5-flash-lite", first.geminiModel)
        assertEquals(root.resolve("data/komeet.db").toString(), first.databasePath)

        val another = AppConfig.load(Files.createDirectory(root.resolve("another")), emptyMap())
        assertFalse(another.jwtSecret == first.jwtSecret)
    }

    @Test
    fun `simultaneous first runs read a single JWT`() {
        Executors.newFixedThreadPool(4).use { executor ->
            val keys = List(8) { executor.submit<String> { AppConfig.load(root, emptyMap()).jwtSecret } }
            assertEquals(1, keys.map { it.get() }.toSet().size)
        }
    }

    @Test
    fun `setup persists provided credentials and preserves valid file entries`() {
        val original = mapOf("JWT_SECRET" to "a".repeat(40), "GEMINI_API_KEY" to "local-test-credential")
        Files.writeString(envFile, "# Personnalisation\nPORT=8090\n")
        val saved = AppConfig.load(root, original, setup = true)
        val contents = Files.readString(envFile)
        val override = mapOf("JWT_SECRET" to "b".repeat(40), "GEMINI_API_KEY" to "override-test")
        val active = AppConfig.load(root, override, setup = true)
        val stable = AppConfig.load(root, emptyMap())
        assertTrue(saved.jwtSecret == stable.jwtSecret)
        assertTrue(saved.geminiApiKey == stable.geminiApiKey)
        assertTrue(active.jwtSecret == override["JWT_SECRET"])
        assertTrue(active.geminiApiKey == override["GEMINI_API_KEY"])
        assertTrue(contents == Files.readString(envFile))
        assertTrue(contents.startsWith("# Personnalisation"))
        assertEquals(8090, stable.port)
    }

    @Test
    fun `legacy example is repaired once and port plus explicit DB are kept`() {
        Files.writeString(envFile, """
            HOST=0.0.0.0
            JWT_SECRET=komeet-dev-secret-key-change-in-production-placeholder
            PORT=8087
            DATABASE_PATH=data/custom.db
        """.trimIndent())
        val current = AppConfig.load(root, mapOf("HOST" to "127.0.0.1"))
        assertEquals("127.0.0.1", current.host)
        assertEquals(8087, current.port)
        assertEquals(root.resolve("data/custom.db").toString(), current.databasePath)
        assertEquals(32, Base64.getDecoder().decode(current.jwtSecret).size)
        val restarted = AppConfig.load(root, emptyMap())
        assertEquals("127.0.0.1", restarted.host)
        assertTrue(current.jwtSecret == restarted.jwtSecret)
    }

    @Test
    fun `existing TD3 database is preferred and explicit paths take precedence`() {
        val data = Files.createDirectory(root.resolve("data"))
        Files.write(data.resolve("komeet.db"), byteArrayOf(1))
        val existing = Files.write(data.resolve("komeet-new.db"), byteArrayOf(2))
        val auto = AppConfig.load(root, emptyMap())
        assertEquals(existing.toString(), auto.databasePath)
        val memory = AppConfig.load(root, mapOf("DATABASE_PATH" to ":memory:"))
        assertEquals(":memory:", memory.databasePath)
        assertArrayEquals(byteArrayOf(2), Files.readAllBytes(existing))
    }

    @Test
    fun `production and non-loopback startup require a provisioned JWT`() {
        for (environment in listOf(mapOf("MEETME_ENV" to "production"), mapOf("HOST" to "0.0.0.0"))) {
            assertThrows(IllegalArgumentException::class.java) { AppConfig.load(root, environment) }
            assertThrows(IllegalArgumentException::class.java) { AppConfig.load(root, environment + ("JWT_SECRET" to "short")) }
            val valid = AppConfig.load(root, environment + ("JWT_SECRET" to "x".repeat(40)))
            assertTrue(valid.jwtSecret == "x".repeat(40))
            assertFalse(Files.exists(envFile))
        }
        assertThrows(IllegalArgumentException::class.java) {
            AppConfig.load(root, mapOf("JWT_SECRET" to "short"))
        }
    }
}
