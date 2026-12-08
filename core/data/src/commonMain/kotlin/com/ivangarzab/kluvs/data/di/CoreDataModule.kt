package com.ivangarzab.kluvs.data.di

import com.ivangarzab.kluvs.data.domain.CheckUpdateRequiredUseCase
import com.ivangarzab.kluvs.data.domain.RecordNotificationPermissionAnswerUseCase
import com.ivangarzab.kluvs.data.domain.RecordNotificationPromptAnswerUseCase
import com.ivangarzab.kluvs.data.domain.RegisterBookUseCase
import com.ivangarzab.kluvs.data.domain.RegisterPushTokenUseCase
import com.ivangarzab.kluvs.data.domain.SearchBooksUseCase
import com.ivangarzab.kluvs.data.domain.ShouldPromptForNotificationsUseCase
import com.ivangarzab.kluvs.data.domain.UnregisterPushTokenUseCase
import com.ivangarzab.kluvs.data.local.cache.CachePolicy
import com.ivangarzab.kluvs.data.local.source.BookEnrichmentLocalDataSource
import com.ivangarzab.kluvs.data.local.source.BookEnrichmentLocalDataSourceImpl
import com.ivangarzab.kluvs.data.local.source.BookLocalDataSource
import com.ivangarzab.kluvs.data.local.source.BookLocalDataSourceImpl
import com.ivangarzab.kluvs.data.local.source.ClubLocalDataSource
import com.ivangarzab.kluvs.data.local.source.ClubLocalDataSourceImpl
import com.ivangarzab.kluvs.data.local.source.DiscussionAttendanceLocalDataSource
import com.ivangarzab.kluvs.data.local.source.DiscussionAttendanceLocalDataSourceImpl
import com.ivangarzab.kluvs.data.local.source.DiscussionLocalDataSource
import com.ivangarzab.kluvs.data.local.source.DiscussionLocalDataSourceImpl
import com.ivangarzab.kluvs.data.local.source.DiscussionNoteLocalDataSource
import com.ivangarzab.kluvs.data.local.source.DiscussionNoteLocalDataSourceImpl
import com.ivangarzab.kluvs.data.local.source.LikeLocalDataSource
import com.ivangarzab.kluvs.data.local.source.LikeLocalDataSourceImpl
import com.ivangarzab.kluvs.data.local.source.MemberLocalDataSource
import com.ivangarzab.kluvs.data.local.source.MemberLocalDataSourceImpl
import com.ivangarzab.kluvs.data.local.source.ProgressLocalDataSource
import com.ivangarzab.kluvs.data.local.source.ProgressLocalDataSourceImpl
import com.ivangarzab.kluvs.data.local.source.PushDeviceDataSource
import com.ivangarzab.kluvs.data.local.source.ServerLocalDataSource
import com.ivangarzab.kluvs.data.local.source.ServerLocalDataSourceImpl
import com.ivangarzab.kluvs.data.local.source.SessionLocalDataSource
import com.ivangarzab.kluvs.data.local.source.SessionLocalDataSourceImpl
import com.ivangarzab.kluvs.data.local.source.ShelfLocalDataSource
import com.ivangarzab.kluvs.data.local.source.ShelfLocalDataSourceImpl
import com.ivangarzab.kluvs.data.remote.api.AvatarService
import com.ivangarzab.kluvs.data.remote.api.AvatarServiceImpl
import com.ivangarzab.kluvs.data.remote.api.BoardPostService
import com.ivangarzab.kluvs.data.remote.api.BoardPostServiceImpl
import com.ivangarzab.kluvs.data.remote.api.BookEnrichmentService
import com.ivangarzab.kluvs.data.remote.api.BookEnrichmentServiceImpl
import com.ivangarzab.kluvs.data.remote.api.BookService
import com.ivangarzab.kluvs.data.remote.api.BookServiceImpl
import com.ivangarzab.kluvs.data.remote.api.ClubService
import com.ivangarzab.kluvs.data.remote.api.ClubServiceImpl
import com.ivangarzab.kluvs.data.remote.api.ConfigService
import com.ivangarzab.kluvs.data.remote.api.ConfigServiceImpl
import com.ivangarzab.kluvs.data.remote.api.DeviceTokenService
import com.ivangarzab.kluvs.data.remote.api.DeviceTokenServiceImpl
import com.ivangarzab.kluvs.data.remote.api.DiscussionAttendanceService
import com.ivangarzab.kluvs.data.remote.api.DiscussionAttendanceServiceImpl
import com.ivangarzab.kluvs.data.remote.api.DiscussionNoteService
import com.ivangarzab.kluvs.data.remote.api.DiscussionNoteServiceImpl
import com.ivangarzab.kluvs.data.remote.api.DiscussionReadyService
import com.ivangarzab.kluvs.data.remote.api.DiscussionReadyServiceImpl
import com.ivangarzab.kluvs.data.remote.api.DiscussionService
import com.ivangarzab.kluvs.data.remote.api.DiscussionServiceImpl
import com.ivangarzab.kluvs.data.remote.api.JoinService
import com.ivangarzab.kluvs.data.remote.api.JoinServiceImpl
import com.ivangarzab.kluvs.data.remote.api.LikeService
import com.ivangarzab.kluvs.data.remote.api.LikeServiceImpl
import com.ivangarzab.kluvs.data.remote.api.MemberService
import com.ivangarzab.kluvs.data.remote.api.MemberServiceImpl
import com.ivangarzab.kluvs.data.remote.api.NotificationPreferencesService
import com.ivangarzab.kluvs.data.remote.api.NotificationPreferencesServiceImpl
import com.ivangarzab.kluvs.data.remote.api.ProgressService
import com.ivangarzab.kluvs.data.remote.api.ProgressServiceImpl
import com.ivangarzab.kluvs.data.remote.api.ShelfService
import com.ivangarzab.kluvs.data.remote.api.ShelfServiceImpl
import com.ivangarzab.kluvs.data.remote.api.ServerService
import com.ivangarzab.kluvs.data.remote.api.ServerServiceImpl
import com.ivangarzab.kluvs.data.remote.api.SessionService
import com.ivangarzab.kluvs.data.remote.api.SessionServiceImpl
import com.ivangarzab.kluvs.data.remote.source.AvatarRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.AvatarRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.BoardRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.BoardRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.BookEnrichmentRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.BookEnrichmentRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.BookRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.BookRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.ClubRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.ClubRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.ConfigRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.ConfigRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.DeviceTokenRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.DeviceTokenRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.DiscussionAttendanceRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.DiscussionAttendanceRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.DiscussionNoteRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.DiscussionNoteRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.DiscussionRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.DiscussionRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.JoinRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.JoinRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.LikeRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.LikeRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.MemberRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.MemberRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.NotificationPreferencesRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.NotificationPreferencesRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.ProgressRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.ProgressRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.ServerRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.ServerRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.SessionRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.SessionRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.remote.source.ShelfRemoteDataSource
import com.ivangarzab.kluvs.data.remote.source.ShelfRemoteDataSourceImpl
import com.ivangarzab.kluvs.data.repositories.AvatarRepository
import com.ivangarzab.kluvs.data.repositories.AvatarRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.BoardRepository
import com.ivangarzab.kluvs.data.repositories.BoardRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.BookEnrichmentRepository
import com.ivangarzab.kluvs.data.repositories.BookEnrichmentRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.BookRepository
import com.ivangarzab.kluvs.data.repositories.BookRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.data.repositories.ClubRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.ConfigRepository
import com.ivangarzab.kluvs.data.repositories.ConfigRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.ConnectivityRepository
import com.ivangarzab.kluvs.data.repositories.ConnectivityRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.DiscussionAttendanceRepository
import com.ivangarzab.kluvs.data.repositories.DiscussionAttendanceRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.DiscussionNoteRepository
import com.ivangarzab.kluvs.data.repositories.DiscussionNoteRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.DiscussionRepository
import com.ivangarzab.kluvs.data.repositories.DiscussionRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.JoinRepository
import com.ivangarzab.kluvs.data.repositories.JoinRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.LikeRepository
import com.ivangarzab.kluvs.data.repositories.LikeRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.data.repositories.MemberRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.NotificationPreferencesRepository
import com.ivangarzab.kluvs.data.repositories.NotificationPreferencesRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.NotificationPromptRepository
import com.ivangarzab.kluvs.data.repositories.NotificationPromptRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.ProgressRepository
import com.ivangarzab.kluvs.data.repositories.ProgressRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.PushTokenRepository
import com.ivangarzab.kluvs.data.repositories.PushTokenRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.ServerRepository
import com.ivangarzab.kluvs.data.repositories.ServerRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.SessionRepository
import com.ivangarzab.kluvs.data.repositories.SessionRepositoryImpl
import com.ivangarzab.kluvs.data.repositories.ShelfRepository
import com.ivangarzab.kluvs.data.repositories.ShelfRepositoryImpl
import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.auth.persistence.SecureStorage
import com.ivangarzab.kluvs.database.KluvsDatabase
import com.ivangarzab.kluvs.network.client.KluvsClient
import com.ivangarzab.kluvs.network.status.OfflineStatus
import io.github.jan.supabase.SupabaseClient
import org.koin.core.module.Module
import org.koin.dsl.module
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
val coreDataModule = module {
    // Database - platform-specific module
    includes(databaseModule)

    // Push device (token and notification permission) - platform-specific module
    includes(pushDeviceModule)

    // Cache Policy
    single<CachePolicy> {
        val offlineStatus = get<OfflineStatus>()
        CachePolicy(isOffline = { offlineStatus.isOffline.value })
    }

    // Local Data Sources
    single<ClubLocalDataSource> { ClubLocalDataSourceImpl(get<KluvsDatabase>()) }
    single<ServerLocalDataSource> { ServerLocalDataSourceImpl(get<KluvsDatabase>()) }
    single<MemberLocalDataSource> { MemberLocalDataSourceImpl(get<KluvsDatabase>()) }
    single<SessionLocalDataSource> { SessionLocalDataSourceImpl(get<KluvsDatabase>()) }
    single<BookLocalDataSource> { BookLocalDataSourceImpl(get<KluvsDatabase>()) }
    single<BookEnrichmentLocalDataSource> { BookEnrichmentLocalDataSourceImpl(get<KluvsDatabase>()) }
    single<ShelfLocalDataSource> { ShelfLocalDataSourceImpl(get<KluvsDatabase>()) }
    single<LikeLocalDataSource> { LikeLocalDataSourceImpl(get<KluvsDatabase>()) }
    single<ProgressLocalDataSource> { ProgressLocalDataSourceImpl(get<KluvsDatabase>()) }
    single<DiscussionNoteLocalDataSource> { DiscussionNoteLocalDataSourceImpl(get<KluvsDatabase>()) }
    single<DiscussionAttendanceLocalDataSource> { DiscussionAttendanceLocalDataSourceImpl(get<KluvsDatabase>()) }
    single<DiscussionLocalDataSource> { DiscussionLocalDataSourceImpl(get<KluvsDatabase>()) }

    // Services
    single<BookService> { BookServiceImpl(get<SupabaseClient>()) }
    single<BookEnrichmentService> { BookEnrichmentServiceImpl(get<SupabaseClient>()) }
    single<ClubService> { ClubServiceImpl(get<SupabaseClient>()) }
    single<MemberService> { MemberServiceImpl(get<SupabaseClient>()) }
    single<ServerService> { ServerServiceImpl(get<SupabaseClient>()) }
    single<SessionService> { SessionServiceImpl(get<SupabaseClient>()) }
    single<AvatarService> { AvatarServiceImpl(get<SupabaseClient>()) }
    single<ShelfService> { ShelfServiceImpl(get<SupabaseClient>()) }
    single<LikeService> { LikeServiceImpl(get<SupabaseClient>()) }
    single<ProgressService> { ProgressServiceImpl(get<SupabaseClient>()) }
    single<DiscussionService> { DiscussionServiceImpl(get<SupabaseClient>()) }
    single<DiscussionNoteService> { DiscussionNoteServiceImpl(get<SupabaseClient>()) }
    single<DiscussionAttendanceService> { DiscussionAttendanceServiceImpl(get<SupabaseClient>()) }
    single<BoardPostService> { BoardPostServiceImpl(get<SupabaseClient>()) }
    single<DiscussionReadyService> { DiscussionReadyServiceImpl(get<SupabaseClient>()) }
    single<JoinService> { JoinServiceImpl(get<SupabaseClient>()) }
    single<ConfigService> { ConfigServiceImpl(get<SupabaseClient>()) }
    single<DeviceTokenService> { DeviceTokenServiceImpl(get<SupabaseClient>()) }
    single<NotificationPreferencesService> { NotificationPreferencesServiceImpl(get<SupabaseClient>()) }

    // Remote Data Sources
    single<AvatarRemoteDataSource> { AvatarRemoteDataSourceImpl(get<AvatarService>()) }
    single<BookRemoteDataSource> { BookRemoteDataSourceImpl(get<BookService>()) }
    single<BookEnrichmentRemoteDataSource> { BookEnrichmentRemoteDataSourceImpl(get<BookEnrichmentService>()) }
    single<ClubRemoteDataSource> { ClubRemoteDataSourceImpl(get<ClubService>()) }
    single<MemberRemoteDataSource> { MemberRemoteDataSourceImpl(get<MemberService>()) }
    single<ServerRemoteDataSource> { ServerRemoteDataSourceImpl(get<ServerService>()) }
    single<SessionRemoteDataSource> { SessionRemoteDataSourceImpl(get<SessionService>()) }
    single<ShelfRemoteDataSource> { ShelfRemoteDataSourceImpl(get<ShelfService>()) }
    single<LikeRemoteDataSource> { LikeRemoteDataSourceImpl(get<LikeService>()) }
    single<ProgressRemoteDataSource> { ProgressRemoteDataSourceImpl(get<ProgressService>()) }
    single<DiscussionRemoteDataSource> { DiscussionRemoteDataSourceImpl(get<DiscussionService>()) }
    single<DiscussionNoteRemoteDataSource> { DiscussionNoteRemoteDataSourceImpl(get<DiscussionNoteService>()) }
    single<DiscussionAttendanceRemoteDataSource> { DiscussionAttendanceRemoteDataSourceImpl(get<DiscussionAttendanceService>()) }
    single<BoardRemoteDataSource> {
        BoardRemoteDataSourceImpl(
            get<BoardPostService>(),
            get<DiscussionReadyService>()
        )
    }
    single<JoinRemoteDataSource> { JoinRemoteDataSourceImpl(get<JoinService>()) }
    single<ConfigRemoteDataSource> { ConfigRemoteDataSourceImpl(get<ConfigService>()) }
    single<DeviceTokenRemoteDataSource> { DeviceTokenRemoteDataSourceImpl(get<DeviceTokenService>()) }
    single<NotificationPreferencesRemoteDataSource> {
        NotificationPreferencesRemoteDataSourceImpl(get<NotificationPreferencesService>())
    }

    // Repositories
    single<ConnectivityRepository> { ConnectivityRepositoryImpl(get<OfflineStatus>()) }
    single<AvatarRepository> { AvatarRepositoryImpl(get<AvatarRemoteDataSource>()) }
    single<BookRepository> {
        BookRepositoryImpl(
            get<BookRemoteDataSource>(),
            get<BookLocalDataSource>()
        )
    }
    single<BookEnrichmentRepository> { BookEnrichmentRepositoryImpl(
            get<BookEnrichmentRemoteDataSource>(),
            get<BookEnrichmentLocalDataSource>(),
            get<CachePolicy>()
        )
    }
    single<ServerRepository> {
        ServerRepositoryImpl(
            get<ServerRemoteDataSource>(),
            get<ServerLocalDataSource>(),
            get<CachePolicy>()
        )
    }
    single<ClubRepository> {
        ClubRepositoryImpl(
            get<ClubRemoteDataSource>(),
            get<ClubLocalDataSource>(),
            get<MemberLocalDataSource>(),
            get<CachePolicy>()
        )
    }
    single<MemberRepository> {
        MemberRepositoryImpl(
            get<MemberRemoteDataSource>(),
            get<MemberLocalDataSource>(),
            get<CachePolicy>()
        )
    }
    single<SessionRepository> {
        SessionRepositoryImpl(
            get<SessionRemoteDataSource>(),
            get<SessionLocalDataSource>(),
            get<CachePolicy>()
        )
    }
    single<ShelfRepository> {
        ShelfRepositoryImpl(
            get<ShelfRemoteDataSource>(),
            get<ShelfLocalDataSource>(),
            get<CachePolicy>()
        )
    }
    single<LikeRepository> {
        LikeRepositoryImpl(
            get<LikeRemoteDataSource>(),
            get<LikeLocalDataSource>(),
            get<CachePolicy>()
        )
    }
    single<ProgressRepository> {
        ProgressRepositoryImpl(
            get<ProgressRemoteDataSource>(),
            get<ProgressLocalDataSource>(),
            get<CachePolicy>()
        )
    }
    single<DiscussionRepository> {
        DiscussionRepositoryImpl(
            get<DiscussionRemoteDataSource>(),
            get<DiscussionLocalDataSource>(),
            get<CachePolicy>()
        )
    }
    single<DiscussionNoteRepository> {
        DiscussionNoteRepositoryImpl(
            get<DiscussionNoteRemoteDataSource>(),
            get<DiscussionNoteLocalDataSource>()
        )
    }
    single<DiscussionAttendanceRepository> {
        DiscussionAttendanceRepositoryImpl(
            get<DiscussionAttendanceRemoteDataSource>(),
            get<DiscussionAttendanceLocalDataSource>()
        )
    }
    single<BoardRepository> { BoardRepositoryImpl(get<BoardRemoteDataSource>()) }
    single<JoinRepository> { JoinRepositoryImpl(get<JoinRemoteDataSource>()) }
    single<ConfigRepository> { ConfigRepositoryImpl(get<ConfigRemoteDataSource>()) }
    single<PushTokenRepository> {
        PushTokenRepositoryImpl(
            get<DeviceTokenRemoteDataSource>(),
            get<PushDeviceDataSource>()
        )
    }
    single<NotificationPreferencesRepository> {
        NotificationPreferencesRepositoryImpl(
            get<NotificationPreferencesRemoteDataSource>(),
            get<AuthRepository>(),
            get<CachePolicy>()
        )
    }
    single<NotificationPromptRepository> { NotificationPromptRepositoryImpl(get<SecureStorage>()) }

    // Use Cases shared across features
    factory<SearchBooksUseCase> { SearchBooksUseCase(get<BookRepository>()) }
    factory<RegisterBookUseCase> { RegisterBookUseCase(get<BookRepository>()) }

    // Use Cases for the app shell
    factory<RegisterPushTokenUseCase> { RegisterPushTokenUseCase(get<PushTokenRepository>()) }
    factory<UnregisterPushTokenUseCase> { UnregisterPushTokenUseCase(get<PushTokenRepository>()) }
    factory<ShouldPromptForNotificationsUseCase> {
        ShouldPromptForNotificationsUseCase(
            authRepository = get<AuthRepository>(),
            memberRepository = get<MemberRepository>(),
            clubRepository = get<ClubRepository>(),
            notificationPromptRepository = get<NotificationPromptRepository>(),
            pushTokenRepository = get<PushTokenRepository>()
        )
    }
    factory<RecordNotificationPermissionAnswerUseCase> {
        RecordNotificationPermissionAnswerUseCase(get<PushTokenRepository>(), get<RegisterPushTokenUseCase>())
    }
    factory<RecordNotificationPromptAnswerUseCase> {
        RecordNotificationPromptAnswerUseCase(get<NotificationPromptRepository>())
    }
    factory<CheckUpdateRequiredUseCase> {
        CheckUpdateRequiredUseCase(
            configRepository = get<ConfigRepository>(),
            installedVersion = get<KluvsClient>().version
        )
    }
}

expect val databaseModule: Module

expect val pushDeviceModule: Module