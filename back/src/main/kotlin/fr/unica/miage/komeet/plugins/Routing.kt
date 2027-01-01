package fr.unica.miage.komeet.plugins

import fr.unica.miage.komeet.api.auth.authRoutes
import fr.unica.miage.komeet.api.chat.chatRoutes
import fr.unica.miage.komeet.api.favorites.favoriteRoutes
import fr.unica.miage.komeet.api.health.healthRoutes
import fr.unica.miage.komeet.api.preferences.preferencesRoutes
import fr.unica.miage.komeet.api.profiles.profileRoutes
import fr.unica.miage.komeet.api.profiles.discoveryRoutes
import fr.unica.miage.komeet.api.users.userRoutes
import fr.unica.miage.komeet.application.auth.AuthService
import fr.unica.miage.komeet.application.chat.ConversationService
import fr.unica.miage.komeet.application.favorites.FavoriteService
import fr.unica.miage.komeet.application.preferences.PreferencesService
import fr.unica.miage.komeet.application.profiles.ProfileService
import fr.unica.miage.komeet.application.users.UserService
import fr.unica.miage.komeet.config.AppConfig
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.http.content.staticResources
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.response.respondFile
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import java.io.File

fun Application.configureRouting(
    config: AppConfig,
    authService: AuthService,
    userService: UserService,
    profileService: ProfileService,
    favoriteService: FavoriteService,
    preferencesService: PreferencesService,
    conversationService: ConversationService? = null
) {

    install(CORS) {

        allowMethod(HttpMethod.Options)
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Patch)
        allowMethod(HttpMethod.Delete)

        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.ContentType)
        allowHeader(HttpHeaders.Accept)

        if (config.corsAllowedHosts.contains("*")) {
            anyHost()
        } else {
            config.corsAllowedHosts.forEach { host ->
                allowHost(host)
            }
        }
    }

    routing {
        staticResources("/portraits", "portraits")

        get("/") {
            call.respondText(
                "Bienvenue sur l'API MeetMe - Documentation OpenAPI disponible sur /docs/openapi.yaml",
                status = HttpStatusCode.OK
            )
        }

        get("/docs/openapi.yaml") {

            val file = File("docs/openapi.yaml")

            if (file.exists()) {
                call.respondFile(file)
            } else {
                call.respondText(
                    "Fichier OpenAPI non trouvé",
                    status = HttpStatusCode.NotFound
                )
            }
        }

        get("/openapi.yaml") {

            val file = File("docs/openapi.yaml")

            if (file.exists()) {
                call.respondFile(file)
            } else {
                call.respondText(
                    "Fichier OpenAPI non trouvé",
                    status = HttpStatusCode.NotFound
                )
            }
        }

        // TP2 routes

        healthRoutes(profileService)

        authRoutes(authService)

        userRoutes(userService)

        profileRoutes(profileService)
        discoveryRoutes(profileService, preferencesService)

        favoriteRoutes(favoriteService)

        preferencesRoutes(preferencesService)

        // TD3 - AI chat routes

        if (conversationService != null) {
            chatRoutes(conversationService)
        }
    }
}