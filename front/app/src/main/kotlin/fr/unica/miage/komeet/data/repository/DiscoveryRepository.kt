package fr.unica.miage.komeet.data.repository

import fr.unica.miage.komeet.data.remote.KoMeetRemoteSource

class DiscoveryRepository(private val remote: KoMeetRemoteSource) {
    // Interactions shrink the server's result set. Read from the start each time
    // so an offset calculated before a pass or a favorite cannot skip a profile.
    suspend fun nextProfile() = remote.getDiscovery(pageSize = 1).items.firstOrNull()

    suspend fun favorite(profileId: String) {
        remote.addFavorite(profileId)
    }

    suspend fun pass(profileId: String) = remote.passProfile(profileId)

    suspend fun resetPasses(): Int = remote.resetPassedProfiles().resetCount
}
