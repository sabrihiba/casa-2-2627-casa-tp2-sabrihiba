package fr.unica.miage.komeet.application.chat

import fr.unica.miage.komeet.domain.model.ChatExchange
import fr.unica.miage.komeet.domain.model.ChatMessage
import fr.unica.miage.komeet.domain.model.MessageRole
import fr.unica.miage.komeet.domain.model.Profile
import fr.unica.miage.komeet.domain.repository.ConversationRepository
import fr.unica.miage.komeet.domain.repository.FavoriteRepository
import fr.unica.miage.komeet.domain.repository.ProfileRepository
import fr.unica.miage.komeet.domain.service.AiMessage
import fr.unica.miage.komeet.domain.service.CharacterPromptBuilder
import fr.unica.miage.komeet.domain.service.ChatAiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class ChatValidationException(
    message: String
) : IllegalArgumentException(message)

class ChatForbiddenException(
    message: String
) : RuntimeException(message)

class ChatProfileNotFoundException(
    message: String
) : RuntimeException(message)

class ConversationService(

    private val conversationRepository: ConversationRepository,

    private val profileRepository: ProfileRepository,

    private val favoriteRepository: FavoriteRepository,

    private val aiClient: ChatAiClient

) {

    companion object {

        const val MAX_MESSAGE_LENGTH = 2000

        const val MEMORY_LIMIT = 20
    }

    private val conversationLocks = Array(64) {
        Mutex()
    }

    private fun lockFor(
        userId: String,
        profileId: String
    ): Mutex {

        val index =
            ((userId to profileId).hashCode() and Int.MAX_VALUE) %
                conversationLocks.size

        return conversationLocks[index]
    }

    private fun validateAccess(
        userId: String,
        profileId: String
    ): Profile {

        val profile = profileRepository.findById(profileId)
            ?: throw ChatProfileNotFoundException(
                "Le profil demandé est introuvable."
            )

        if (profile.age < 18) {

            throw ChatForbiddenException(
                "Ce profil ne peut pas participer à la messagerie."
            )
        }

        if (
            !favoriteRepository.exists(
                userId,
                profileId
            )
        ) {

            throw ChatForbiddenException(
                "Ajoutez ce profil à vos favoris pour discuter avec lui."
            )
        }

        return profile
    }

    suspend fun sendMessage(
        userId: String,
        profileId: String,
        content: String
    ): ChatExchange {

        val cleanContent = content.trim()

        if (cleanContent.isBlank()) {

            throw ChatValidationException(
                "Le message ne peut pas être vide."
            )
        }

        if (cleanContent.length > MAX_MESSAGE_LENGTH) {

            throw ChatValidationException(
                "Le message ne peut pas dépasser " +
                    "$MAX_MESSAGE_LENGTH caractères."
            )
        }

        return lockFor(userId, profileId).withLock {

            // Étape 1 : récupérer le profil et son historique.

            val (profile, history) = withContext(
                Dispatchers.IO
            ) {

                val selectedProfile = validateAccess(
                    userId,
                    profileId
                )

                val storedHistory =
                    conversationRepository.getHistory(
                        userId = userId,
                        profileId = profileId,
                        limit = MEMORY_LIMIT
                    )

                selectedProfile to storedHistory
            }

            // Étape 2 : construire le prompt personnalisé.

            val systemInstruction =
                CharacterPromptBuilder.build(profile)

            // Étape 3 : convertir les anciens messages.

            val messages = history.map { message ->

                AiMessage(
                    role = message.role,
                    content = message.content
                )
            }

            // Étape 4 : ajouter le nouveau message.

            val updatedHistory = normalizeMessages(
                messages + AiMessage(
                    role = MessageRole.USER,
                    content = cleanContent
                )
            )

            // Étape 5 : générer la réponse avec Gemini.

            val reply = aiClient.generateReply(
                systemInstruction = systemInstruction,
                messages = updatedHistory
            ).trim()

            if (reply.isBlank()) {

                throw IllegalStateException(
                    "Le service IA a retourné une réponse vide."
                )
            }

            // Étape 6 : enregistrer l'échange dans SQLite.

            withContext(Dispatchers.IO) {

                validateAccess(userId, profileId)

                conversationRepository.saveExchange(
                    userId = userId,
                    profileId = profileId,
                    userContent = cleanContent,
                    assistantContent = reply
                )
            }
        }
    }

    suspend fun getHistory(
        userId: String,
        profileId: String,
        limit: Int = 100,
        beforeId: Long? = null
    ): List<ChatMessage> {

        if (limit !in 1..200) {

            throw ChatValidationException(
                "La limite doit être comprise entre 1 et 200."
            )
        }

        if (beforeId != null && beforeId <= 0) {

            throw ChatValidationException(
                "L'identifiant du message est invalide."
            )
        }

        return withContext(Dispatchers.IO) {

            validateAccess(
                userId,
                profileId
            )

            conversationRepository.getHistory(
                userId = userId,
                profileId = profileId,
                limit = limit,
                beforeId = beforeId
            )
        }
    }

    suspend fun deleteConversation(
        userId: String,
        profileId: String
    ): Boolean {

        return lockFor(userId, profileId).withLock {

            withContext(Dispatchers.IO) {

                conversationRepository.deleteConversation(
                    userId = userId,
                    profileId = profileId
                )
            }
        }
    }

    private fun normalizeMessages(
        messages: List<AiMessage>
    ): List<AiMessage> {

        val validMessages = messages.dropWhile {
            it.role == MessageRole.ASSISTANT
        }

        val normalized = mutableListOf<AiMessage>()

        validMessages.forEach { message ->

            val previous = normalized.lastOrNull()

            if (previous?.role == message.role) {

                normalized[normalized.lastIndex] =
                    previous.copy(
                        content = previous.content +
                            "\n" + message.content
                    )

            } else {

                normalized.add(message)
            }
        }

        return normalized
    }
}