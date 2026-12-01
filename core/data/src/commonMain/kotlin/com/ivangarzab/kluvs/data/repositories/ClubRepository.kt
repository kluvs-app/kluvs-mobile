package com.ivangarzab.kluvs.data.repositories

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.ClubCreateRequestDto
import com.ivangarzab.kluvs.api.models.ClubUpdateRequestDto
import com.ivangarzab.kluvs.data.local.cache.CachePolicy
import com.ivangarzab.kluvs.data.local.cache.recoverWithCache
import com.ivangarzab.kluvs.data.local.cache.CacheTTL
import com.ivangarzab.kluvs.data.local.source.ClubLocalDataSource
import com.ivangarzab.kluvs.data.local.source.MemberLocalDataSource
import com.ivangarzab.kluvs.data.remote.source.ClubRemoteDataSource
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.JoinPolicy

/**
 * Repository for managing Club data.
 *
 * This repository abstracts the data source layer and provides a clean API for accessing
 * club-related data. Currently delegates to remote data source, but can be extended
 * to support local caching and offline capabilities.
 */
interface ClubRepository {

    /**
     * Retrieves a single club by its ID with optional server ID.
     *
     * @param clubId The ID of the club to retrieve
     * @param serverId Optional server ID for Discord integration (defaults to null for mobile-only clubs)
     * @param forceRefresh If true, bypasses cache and fetches fresh data from remote
     * @return Result containing the Club (with nested members, sessions, etc.) if successful,
     *         or an error if the operation failed
     */
    suspend fun getClub(clubId: String, serverId: String? = null, forceRefresh: Boolean = false): Result<Club>

    /**
     * Returns the cached club whatever its age, or null if there is none or it isn't complete
     * (no members loaded). Never touches the network, so a screen can show what's cached at once.
     */
    suspend fun getCachedClub(clubId: String): Club?

    /**
     * Creates a new club. The backend resolves the caller from their auth token and makes
     * them the club's owner, so no member data is sent in the request.
     *
     * @param name The name of the club
     * @param creatorMemberId The creating member's ID (validated as numeric; not sent — the backend derives the owner from the caller)
     * @param serverId Optional server ID for Discord integration (defaults to null for mobile-only clubs)
     * @param discordChannel Optional Discord channel to associate with this club
     * @return Result containing the created Club if successful, or an error if the operation failed
     */
    suspend fun createClub(
        name: String,
        creatorMemberId: String,
        serverId: String? = null,
        discordChannel: String? = null
    ): Result<Club>

    /**
     * Updates an existing club.
     *
     * @param clubId The ID of the club to update
     * @param serverId Optional server ID for Discord integration (defaults to null for mobile-only clubs)
     * @param name Optional new name for the club (null to keep current value)
     * @param discordChannel Optional new Discord channel (null to keep current value)
     * @param joinPolicy Optional new join policy. Setting to INVITE_LINK creates (or reuses) an
     *        active invite token; setting to PRIVATE deactivates all active invites (null to keep current value)
     * @return Result containing the updated Club if successful, or an error if the operation failed
     */
    suspend fun updateClub(
        clubId: String,
        serverId: String? = null,
        name: String? = null,
        discordChannel: String? = null,
        joinPolicy: JoinPolicy? = null
    ): Result<Club>

    /**
     * Deletes a club by its ID.
     *
     * @param clubId The ID of the club to delete
     * @param serverId Optional server ID for Discord integration (defaults to null for mobile-only clubs)
     * @return Result containing success message if deletion was successful, or an error if the operation failed
     */
    suspend fun deleteClub(clubId: String, serverId: String? = null): Result<String>
}

/**
 * Implementation of [ClubRepository] with local caching.
 *
 * Implements TTL-based caching strategy:
 * 1. Checks local cache first (unless forceRefresh=true)
 * 2. Returns cached data if fresh (within TTL) AND complete
 * 3. Fetches from remote if cache is stale, missing, or incomplete
 * 4. Updates cache with fresh data from remote
 *
 * Caching Strategy:
 * - Caches complete club data including members, activeSession, book, and discussions
 * - Validates cache completeness (clubs without members are treated as incomplete)
 * - Incomplete clubs (e.g., those cached via Member responses) trigger a refresh
 */
internal class ClubRepositoryImpl(
    private val clubRemoteDataSource: ClubRemoteDataSource,
    private val clubLocalDataSource: ClubLocalDataSource,
    private val memberLocalDataSource: MemberLocalDataSource,
    private val cachePolicy: CachePolicy
) : ClubRepository {

    private val clubFetches = SingleFlight<Pair<String, String?>, Result<Club>>()

    override suspend fun getClub(clubId: String, serverId: String?, forceRefresh: Boolean): Result<Club> {
        // Only a complete club (roster loaded) is servable: an incidental row cached from a Member
        // response has no members and would render as an empty club screen.
        // A complete club was fetched by ClubRepository and includes members (possibly empty)
        // and activeSession (null when there is none).
        val cachedClub = clubLocalDataSource.getClub(clubId)?.takeIf { it.members != null }

        // 1. Check local cache (unless force refresh)
        if (!forceRefresh) {
            val lastFetchedAt = clubLocalDataSource.getLastFetchedAt(clubId)
            if (cachedClub != null && cachePolicy.isFresh(lastFetchedAt, CacheTTL.CLUB)) {
                Bark.d("Cache hit for club (ID: $clubId)")
                return Result.success(cachedClub)
            }
            Bark.d("Cache miss for club (ID: $clubId)")
        }

        if (cachedClub != null && cachePolicy.shouldServeCacheOnly(hasServableCache = true, forceRefresh)) {
            Bark.d("Offline: serving cached club (ID: $clubId) without a network attempt")
            return Result.success(cachedClub)
        }

        // 2. Fetch from remote. The club screen reads the same club from several UseCases at
        // once, so concurrent fetches for one club share a single request.
        return clubFetches.run(clubId to serverId) { fetchClub(clubId, serverId, cachedClub) }
    }

    override suspend fun getCachedClub(clubId: String): Club? {
        return try {
            clubLocalDataSource.getClub(clubId)?.takeIf { it.members != null }
        } catch (e: Exception) {
            Bark.e("Failed to read cached club (ID: $clubId).", e)
            null
        }
    }

    private suspend fun fetchClub(clubId: String, serverId: String?, fallback: Club?): Result<Club> {
        val what = "club (ID: $clubId)"
        Bark.d("Fetching $what from remote")
        val result = cachePolicy.fetchRemote(what, hasFallback = fallback != null) {
            timedRemote(what) { clubRemoteDataSource.getClub(clubId, serverId) }
        }

        // 3. Cache on success
        result.onSuccess { club ->
            Bark.d("Caching club (ID: ${club.id})")
            try {
                clubLocalDataSource.insertClub(club)
                Bark.d("Successfully cached club (ID: ${club.id})")
            } catch (e: Exception) {
                Bark.e("Failed to cache club (ID: ${club.id}). Retry on next fetch.", e)
            }
        }

        return result.recoverWithCache(what) { fallback }
    }

    override suspend fun createClub(
        name: String,
        creatorMemberId: String,
        serverId: String?,
        discordChannel: String?
    ): Result<Club> {
        if (creatorMemberId.toIntOrNull() == null) {
            return Result.failure(IllegalArgumentException("Invalid creator member ID: $creatorMemberId"))
        }
        return clubRemoteDataSource.createClub(
            ClubCreateRequestDto(
                name = name,
                serverId = serverId,
                discordChannel = discordChannel
            )
        ).onSuccess { club ->
            // The creator's cached club list doesn't include the new club yet
            invalidate("creator member (ID: $creatorMemberId) after creating club (ID: ${club.id})") {
                memberLocalDataSource.markStale(creatorMemberId)
            }
        }
    }

    override suspend fun updateClub(
        clubId: String,
        serverId: String?,
        name: String?,
        discordChannel: String?,
        joinPolicy: JoinPolicy?
    ): Result<Club> =
        clubRemoteDataSource.updateClub(
            ClubUpdateRequestDto(
                id = clubId,
                serverId = serverId,
                name = name,
                discordChannel = discordChannel,
                joinPolicy = joinPolicy?.let {
                    when (it) {
                        JoinPolicy.PRIVATE -> ClubUpdateRequestDto.JoinPolicy.PRIVATE
                        JoinPolicy.INVITE_LINK -> ClubUpdateRequestDto.JoinPolicy.INVITE_LINK
                    }
                }
            )
        ).onSuccess {
            // The update response is partial (no members or session), so caching it would wipe
            // the club's relationships. Mark it stale so the next read refetches it instead.
            invalidate("club (ID: $clubId) after update") { clubLocalDataSource.markStale(clubId) }
        }

    override suspend fun deleteClub(clubId: String, serverId: String?): Result<String> =
        clubRemoteDataSource.deleteClub(clubId, serverId).onSuccess {
            invalidate("club (ID: $clubId) after deletion") { clubLocalDataSource.deleteClub(clubId) }
        }

    /**
     * Runs a post-mutation cache cleanup. The mutation already succeeded remotely, so a cache
     * failure is logged rather than surfaced; the next forced refresh corrects the cache.
     */
    private suspend fun invalidate(what: String, block: suspend () -> Unit) {
        try {
            block()
            Bark.v("Invalidated cache for $what")
        } catch (e: Exception) {
            Bark.e("Failed to invalidate cache for $what. Pull to refresh will correct it.", e)
        }
    }
}
