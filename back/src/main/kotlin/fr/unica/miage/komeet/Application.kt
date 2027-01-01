package fr.unica.miage.komeet

import fr.unica.miage.komeet.application.auth.AuthService
import fr.unica.miage.komeet.application.chat.ConversationService
import fr.unica.miage.komeet.application.favorites.FavoriteService
import fr.unica.miage.komeet.application.preferences.PreferencesService
import fr.unica.miage.komeet.application.profiles.ProfileService
import fr.unica.miage.komeet.application.users.UserService
import fr.unica.miage.komeet.config.AppConfig
import fr.unica.miage.komeet.infrastructure.ai.GeminiClient
import fr.unica.miage.komeet.infrastructure.database.DatabaseFactory
import fr.unica.miage.komeet.infrastructure.randomuser.BundledCharacterSource
import fr.unica.miage.komeet.infrastructure.randomuser.KtorRandomUserClient
import fr.unica.miage.komeet.infrastructure.randomuser.RandomUserDataSource
import fr.unica.miage.komeet.infrastructure.repository.ExposedConversationRepository
import fr.unica.miage.komeet.infrastructure.repository.ExposedFavoriteRepository
import fr.unica.miage.komeet.infrastructure.repository.ExposedImportMetadataRepository
import fr.unica.miage.komeet.infrastructure.repository.ExposedPreferencesRepository
import fr.unica.miage.komeet.infrastructure.repository.ExposedProfileRepository
import fr.unica.miage.komeet.infrastructure.repository.ExposedUserRepository
import fr.unica.miage.komeet.infrastructure.security.BCryptPasswordHasher
import fr.unica.miage.komeet.infrastructure.security.JwtService
import fr.unica.miage.komeet.plugins.configureRouting
import fr.unica.miage.komeet.plugins.configureSecurity
import fr.unica.miage.komeet.plugins.configureSerialization
import fr.unica.miage.komeet.plugins.configureStatusPages
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.calllogging.CallLogging
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import org.slf4j.event.Level
import kotlin.system.exitProcess

fun Application.komeetModule(
    config: AppConfig,
    authService: AuthService,
    userService: UserService,
    profileService: ProfileService,
    favoriteService: FavoriteService,
    preferencesService: PreferencesService,
    jwtService: JwtService,
    conversationService: ConversationService? = null
) {
    install(CallLogging) {
        level = Level.INFO
    }

    configureSerialization()
    configureStatusPages()
    configureSecurity(jwtService, userService::exists)

    configureRouting(
        config = config,
        authService = authService,
        userService = userService,
        profileService = profileService,
        favoriteService = favoriteService,
        preferencesService = preferencesService,
        conversationService = conversationService
    )
}

fun main() {

    val logger =
        LoggerFactory.getLogger("fr.unica.miage.komeet.Main")

    val config = try {
        AppConfig.load()
    } catch (error: IllegalArgumentException) {
        logger.error(error.message)
        exitProcess(1)
    }

    logger.info("Starting MeetMe API server...")
    logger.info("Database path: ${config.databasePath}")
    logger.info("Host: ${config.host}, Port: ${config.port}")

    val database =
        DatabaseFactory.connect(config.databasePath)

    // Repositories

    val userRepository =
        ExposedUserRepository(database)

    val profileRepository =
        ExposedProfileRepository(database)

    val favoriteRepository =
        ExposedFavoriteRepository(
            database,
            profileRepository
        )

    val preferencesRepository =
        ExposedPreferencesRepository(database)

    val importMetadataRepository =
        ExposedImportMetadataRepository(database)

    val conversationRepository =
        ExposedConversationRepository(database)

    // Security

    val passwordHasher = BCryptPasswordHasher()
    val jwtService = JwtService(config)

    val randomUserDataSource: RandomUserDataSource = if (config.useRandomUserSeed) {
        KtorRandomUserClient.createDefault(config.randomUserApiUrl)
    } else {
        BundledCharacterSource
    }

    // Existing services

    val authService =
        AuthService(
            userRepository,
            passwordHasher,
            jwtService
        )

    val userService = UserService(userRepository)

    val profileService =
        ProfileService(
            profileRepository,
            randomUserDataSource,
            importMetadataRepository
        )

    val favoriteService =
        FavoriteService(
            favoriteRepository,
            profileRepository
        )

    val preferencesService =
        PreferencesService(preferencesRepository)

    // Initial profiles import

    if (
        config.autoImportOnStartup &&
        profileService.count() == 0L
    ) {
        runBlocking {

            logger.info(
                "SQLite est vide. Import du catalogue de personnages."
            )

            profileService.importProfiles(
                count = config.randomUserImportCount,
                seed = config.randomUserSeed,
                nationality = config.randomUserNationality,
                force = false
            )
        }
    }

    // TD3 - Gemini and conversation service

    val apiKey = config.geminiApiKey

    val model = config.geminiModel

    val geminiClient = GeminiClient(
        apiKey = apiKey,
        model = model
    )

    val conversationService =
        ConversationService(
            conversationRepository = conversationRepository,
            profileRepository = profileRepository,
            favoriteRepository = favoriteRepository,
            aiClient = geminiClient
        )

    if (apiKey == null) logger.info("Gemini non configuré.")
    else logger.info("MeetMe utilise le modèle Gemini $model.")

    try {

        embeddedServer(
            Netty,
            port = config.port,
            host = config.host
        ) {
            komeetModule(
                config = config,
                authService = authService,
                userService = userService,
                profileService = profileService,
                favoriteService = favoriteService,
                preferencesService = preferencesService,
                jwtService = jwtService,
                conversationService = conversationService
            )
        }.start(wait = true)

    } finally {
        geminiClient.close()
    }
}