package fr.unica.miage.komeet.api.chat

import fr.unica.miage.komeet.api.dto.ChatHistoryDto
import fr.unica.miage.komeet.api.dto.DeleteConversationResponse
import fr.unica.miage.komeet.api.dto.SendChatMessageRequest
import fr.unica.miage.komeet.api.dto.toDto
import fr.unica.miage.komeet.application.chat.ChatValidationException
import fr.unica.miage.komeet.application.chat.ConversationService
import fr.unica.miage.komeet.plugins.AUTH_JWT
import fr.unica.miage.komeet.plugins.getUserId
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

fun Route.chatRoutes(
    conversationService: ConversationService
) {
    route("/api/v1/chat") {

        authenticate(AUTH_JWT) {

            route("/{profileId}") {

                // Envoyer un message et recevoir la réponse IA

                post("/messages") {

                    val userId = call.getUserId()

                    val profileId = call.parameters["profileId"]
                        ?: throw ChatValidationException(
                            "Identifiant du profil manquant."
                        )

                    val request =
                        call.receive<SendChatMessageRequest>()

                    val exchange = conversationService.sendMessage(
                        userId = userId,
                        profileId = profileId,
                        content = request.content
                    )

                    call.respond(
                        HttpStatusCode.Created,
                        exchange.toDto()
                    )
                }

                // Récupérer l'historique des conversations

                get("/messages") {

                    val userId = call.getUserId()

                    val profileId = call.parameters["profileId"]
                        ?: throw ChatValidationException(
                            "Identifiant du profil manquant."
                        )

                    val limit = call.request
                        .queryParameters["limit"]
                        ?.let {
                            it.toIntOrNull()
                                ?: throw ChatValidationException(
                                    "Le paramètre limit doit être un entier."
                                )
                        } ?: 100

                    val beforeId = call.request
                        .queryParameters["beforeId"]
                        ?.let {
                            it.toLongOrNull()
                                ?: throw ChatValidationException(
                                    "Le paramètre beforeId est invalide."
                                )
                        }

                    val messages = conversationService.getHistory(
                        userId = userId,
                        profileId = profileId,
                        limit = limit,
                        beforeId = beforeId
                    )

                    val nextBeforeId =
                        if (messages.size == limit) {
                            messages.firstOrNull()?.id
                        } else {
                            null
                        }

                    call.respond(
                        HttpStatusCode.OK,
                        ChatHistoryDto(
                            items = messages.map { it.toDto() },
                            nextBeforeId = nextBeforeId
                        )
                    )
                }

                // Supprimer une conversation et ses messages

                delete {

                    val userId = call.getUserId()

                    val profileId = call.parameters["profileId"]
                        ?: throw ChatValidationException(
                            "Identifiant du profil manquant."
                        )

                    val deleted =
                        conversationService.deleteConversation(
                            userId = userId,
                            profileId = profileId
                        )

                    call.respond(
                        HttpStatusCode.OK,
                        DeleteConversationResponse(
                            deleted = deleted
                        )
                    )
                }
            }
        }
    }
}