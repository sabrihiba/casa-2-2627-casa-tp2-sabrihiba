package fr.unica.miage.komeet.plugins

import fr.unica.miage.komeet.api.dto.ErrorDetails
import fr.unica.miage.komeet.api.dto.ErrorEnvelope
import fr.unica.miage.komeet.application.chat.ChatValidationException
import fr.unica.miage.komeet.domain.error.ChatForbiddenException
import fr.unica.miage.komeet.application.chat.ChatProfileNotFoundException
import fr.unica.miage.komeet.domain.error.DomainException
import fr.unica.miage.komeet.domain.service.ChatAiException
import fr.unica.miage.komeet.domain.service.ChatAiUnavailableException
import fr.unica.miage.komeet.infrastructure.ai.GeminiException
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.ContentTransformationException
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import org.slf4j.LoggerFactory

private suspend fun ApplicationCall.respondError(
    status: HttpStatusCode,
    code: String,
    message: String,
    details: List<String> = emptyList()
) {
    respond(
        status = status,
        message = ErrorEnvelope(
            error = ErrorDetails(
                code = code,
                message = message,
                details = details
            )
        )
    )
}

fun Application.configureStatusPages() {

    val logger = LoggerFactory.getLogger(
        "fr.unica.miage.komeet.StatusPages"
    )

    install(StatusPages) {

        // Existing domain errors

        exception<DomainException> { call, cause ->

            logger.warn(
                "Domain exception: ${cause.code} - ${cause.message}"
            )

            call.respond(
                status = cause.statusCode,
                message = ErrorEnvelope(
                    error = ErrorDetails(
                        code = cause.code,
                        message = cause.message
                            ?: "Une erreur est survenue",
                        details = cause.details
                    )
                )
            )
        }

        // TD3 - Chat validation errors

        exception<ChatValidationException> { call, cause ->

            call.respondError(
                status = HttpStatusCode.BadRequest,
                code = "CHAT_VALIDATION_ERROR",
                message = cause.message
                    ?: "Message ou paramètres invalides."
            )
        }

        // TD3 - Chat access errors

        exception<ChatForbiddenException> { call, cause ->

            call.respondError(
                status = HttpStatusCode.Forbidden,
                code = "CHAT_FORBIDDEN",
                message = cause.message
                    ?: "Ce profil n'est pas accessible."
            )
        }

        // TD3 - Profile not found

        exception<ChatProfileNotFoundException> { call, cause ->

            call.respondError(
                status = HttpStatusCode.NotFound,
                code = "CHAT_PROFILE_NOT_FOUND",
                message = cause.message
                    ?: "Profil introuvable."
            )
        }

        // TD3 - Gemini errors

        exception<ChatAiUnavailableException> { call, _ ->
            call.respondError(HttpStatusCode.ServiceUnavailable, "AI_NOT_CONFIGURED", "Gemini n’est pas configuré sur le serveur.")
        }

        exception<ChatAiException> { call, _ ->
            call.respondError(HttpStatusCode.BadGateway, "AI_SERVICE_ERROR", "Le personnage ne peut pas répondre pour le moment.")
        }

        exception<GeminiException> { call, _ ->

            logger.warn("Gemini could not generate a reply.")

            call.respondError(
                status = HttpStatusCode.BadGateway,
                code = "AI_SERVICE_ERROR",
                message = "Le personnage ne peut pas répondre pour le moment. Réessayez dans quelques instants."
            )
        }

        // Invalid request body

        exception<ContentTransformationException> { call, _ ->

            logger.warn("Content transformation error.")

            call.respondError(
                status = HttpStatusCode.BadRequest,
                code = "INVALID_REQUEST_BODY",
                message = "Le corps de la requête est manquant ou invalide."
            )
        }

        exception<BadRequestException> { call, _ ->

            logger.warn("Bad request.")

            call.respondError(
                status = HttpStatusCode.BadRequest,
                code = "BAD_REQUEST",
                message = "Requête invalide."
            )
        }

        exception<SerializationException> { call, _ ->

            logger.warn("JSON serialization error.")

            call.respondError(
                status = HttpStatusCode.BadRequest,
                code = "SERIALIZATION_ERROR",
                message = "Format JSON invalide ou champs incompatibles."
            )
        }

        exception<CancellationException> { _, cause ->
            throw cause
        }

        exception<Throwable> { call, cause ->

            logger.error(
                "Unhandled internal server error: ${cause.javaClass.simpleName}"
            )

            call.respondError(
                status = HttpStatusCode.InternalServerError,
                code = "INTERNAL_SERVER_ERROR",
                message = "Une erreur interne inattendue est survenue."
            )
        }

        status(HttpStatusCode.Unauthorized) { call, status ->

            call.respondError(
                status = status,
                code = "UNAUTHORIZED",
                message = "Jeton d'authentification manquant, invalide ou expiré."
            )
        }
    }
}