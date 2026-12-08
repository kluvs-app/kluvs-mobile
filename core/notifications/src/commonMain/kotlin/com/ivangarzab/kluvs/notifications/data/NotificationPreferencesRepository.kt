package com.ivangarzab.kluvs.notifications.data

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.data.local.cache.CachePolicy
import com.ivangarzab.kluvs.data.local.cache.CacheTTL
import com.ivangarzab.kluvs.data.local.cache.recoverWithCache
import com.ivangarzab.kluvs.data.repositories.timedRemote
import com.ivangarzab.kluvs.notifications.data.remote.NotificationPreferencesRemoteDataSource
import com.ivangarzab.kluvs.model.NotificationPreferences
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Repository for the signed-in member's push notification preferences.
 *
 * All operations are member-scoped: the backend resolves the member from the caller's auth token,
 * so a signed-in user session is required.
 */
interface NotificationPreferencesRepository {

    /**
     * Gets the member's notification preferences, cache-first.
     *
     * @param forceRefresh If true, skips the cache and fetches from remote
     * @return Result containing the [NotificationPreferences]. When the fetch fails, the cached
     *         preferences are served if there are any; otherwise the failure, as an `AppError`.
     */
    suspend fun get(forceRefresh: Boolean = false): Result<NotificationPreferences>

    /**
     * Saves [preferences] and caches what the backend stored.
     *
     * @return Result containing the stored [NotificationPreferences] if successful
     */
    suspend fun update(preferences: NotificationPreferences): Result<NotificationPreferences>
}

/**
 * Implementation of [NotificationPreferencesRepository] with an in-memory cache.
 *
 * The cache is kept apart per signed-in user, so preferences cached before a sign-out are never
 * served to the next user. Being in memory, it starts empty on every launch.
 */
@OptIn(ExperimentalTime::class)
internal class NotificationPreferencesRepositoryImpl(
    private val notificationPreferencesRemoteDataSource: NotificationPreferencesRemoteDataSource,
    private val authRepository: AuthRepository,
    private val cachePolicy: CachePolicy,
    private val clock: Clock = Clock.System
) : NotificationPreferencesRepository {

    private class CachedPreferences(
        val userId: String,
        val preferences: NotificationPreferences,
        val fetchedAt: Long
    )

    private var cache: CachedPreferences? = null

    override suspend fun get(forceRefresh: Boolean): Result<NotificationPreferences> {
        val what = "notification preferences"
        val cached = cachedForCurrentUser()
        if (!forceRefresh) {
            if (cached != null && cachePolicy.isFresh(cached.fetchedAt, CacheTTL.NOTIFICATION_PREFERENCES)) {
                Bark.d("Cache hit for $what")
                return Result.success(cached.preferences)
            }
            Bark.d("Cache miss for $what")
        }

        if (cached != null && cachePolicy.shouldServeCacheOnly(hasServableCache = true, forceRefresh)) {
            Bark.d("Offline: serving cached $what without a network attempt")
            return Result.success(cached.preferences)
        }

        Bark.d("Fetching $what from remote")
        val result = cachePolicy.fetchRemote(what, hasFallback = cached != null) {
            timedRemote(what) { notificationPreferencesRemoteDataSource.getPreferences() }
        }
        result.onSuccess { store(it) }

        return result.recoverWithCache(what) { cached?.preferences }
    }

    override suspend fun update(preferences: NotificationPreferences): Result<NotificationPreferences> {
        Bark.d("Saving notification preferences")
        return notificationPreferencesRemoteDataSource.updatePreferences(preferences)
            .onSuccess { store(it) }
            .onFailure { error -> Bark.e("Saving notification preferences failed. Retry.", error) }
    }

    private fun cachedForCurrentUser(): CachedPreferences? {
        val userId = authRepository.currentUser.value?.id ?: return null
        return cache?.takeIf { it.userId == userId }
    }

    private fun store(preferences: NotificationPreferences) {
        val userId = authRepository.currentUser.value?.id ?: return
        cache = CachedPreferences(userId, preferences, clock.now().toEpochMilliseconds())
        Bark.v("Notification preferences cached")
    }
}
