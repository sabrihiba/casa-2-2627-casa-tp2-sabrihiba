package fr.unica.miage.komeet.api.chat

import fr.unica.miage.komeet.api.dto.*
import fr.unica.miage.komeet.application.chat.ChatValidationException
import fr.unica.miage.komeet.application.chat.ConversationService
import fr.unica.miage.komeet.plugins.AUTH_JWT
import fr.unica.miage.komeet.plugins.getUserId
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.*

fun Route.chatRoutes(service: ConversationService) {
    route("/api/v1/chat") {
        authenticate(AUTH_JWT) {
            get {
                val (limit, beforeId) = call.request.queryParameters.chatPage(defaultLimit = 30)
                val rows = service.listConversations(call.getUserId(), limit, beforeId)
                val page = rows.take(limit)
                call.respond(ConversationListDto(
                    items = page.map { (profile, preview) ->
                        ConversationPreviewDto(profile.toDto(), preview.lastMessage.toDto())
                    },
                    nextBeforeId = page.lastOrNull()?.second?.lastMessage?.id?.takeIf { rows.size > limit }
                ))
            }

            route("/{profileId}") {
                post("/messages") {
                    val request = call.receive<SendChatMessageRequest>()
                    val exchange = service.sendMessage(
                        call.getUserId(), call.parameters.requireProfileId(), request.content, request.requestId
                    )
                    call.respond(HttpStatusCode.Created, exchange.toDto())
                }
                get("/messages") {
                    val (limit, beforeId) = call.request.queryParameters.chatPage(defaultLimit = 100)
                    val rows = service.getHistoryPage(call.getUserId(), call.parameters.requireProfileId(), limit, beforeId)
                    val page = rows.takeLast(limit)
                    call.respond(ChatHistoryDto(
                        items = page.map { it.toDto() },
                        nextBeforeId = page.firstOrNull()?.id?.takeIf { rows.size > limit }
                    ))
                }
                delete {
                    val deleted = service.deleteConversation(call.getUserId(), call.parameters.requireProfileId())
                    call.respond(DeleteConversationResponse(deleted))
                }
            }
        }
    }
}

private fun Parameters.requireProfileId(): String =
    get("profileId") ?: throw ChatValidationException("Identifiant du profil manquant.")

private fun Parameters.chatPage(defaultLimit: Int): Pair<Int, Long?> {
    val limit = get("limit")?.let {
        it.toIntOrNull() ?: throw ChatValidationException("Le paramètre limit doit être un entier.")
    } ?: defaultLimit
    val beforeId = get("beforeId")?.let {
        it.toLongOrNull() ?: throw ChatValidationException("Le paramètre beforeId est invalide.")
    }
    return limit to beforeId
}
