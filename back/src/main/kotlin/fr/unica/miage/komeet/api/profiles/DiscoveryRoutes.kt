package fr.unica.miage.komeet.api.profiles

import fr.unica.miage.komeet.application.preferences.PreferencesService
import fr.unica.miage.komeet.application.profiles.ProfileService
import fr.unica.miage.komeet.domain.repository.ProfileSearchParams
import fr.unica.miage.komeet.plugins.AUTH_JWT
import fr.unica.miage.komeet.plugins.getUserId
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.response.respond
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable

@Serializable
data class ResetPassesResponse(val resetCount: Int)

fun Route.discoveryRoutes(profiles: ProfileService, preferences: PreferencesService) {
    route("/api/v1/discovery") {
        authenticate(AUTH_JWT) {
            get {
                val userId = call.getUserId()
                val filters = preferences.getPreferences(userId)
                val query = call.request.queryParameters
                call.respond(profiles.listProfiles(ProfileSearchParams(
                    minAge = filters.minAge,
                    maxAge = filters.maxAge,
                    gender = filters.gender,
                    country = filters.country,
                    page = query["page"]?.toIntOrNull() ?: 1,
                    pageSize = query["pageSize"]?.toIntOrNull() ?: 20,
                    excludeInteractionsFor = userId
                )))
            }
            put("/passed/{profileId}") {
                profiles.passProfile(call.getUserId(), call.parameters["profileId"].orEmpty())
                call.respond(HttpStatusCode.NoContent)
            }
            delete("/passed") {
                call.respond(ResetPassesResponse(profiles.resetPassedProfiles(call.getUserId())))
            }
        }
    }
}
