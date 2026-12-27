package com.lumee.browser.di

import android.content.Context
import com.lumee.browser.browser.BrowserDownloadManager
import com.lumee.browser.browser.GeckoRuntimeManager
import com.lumee.browser.data.local.datastore.SettingsDataStore
import com.lumee.browser.data.local.db.LumeeDatabase
import com.lumee.browser.data.local.db.dao.BookmarkDao
import com.lumee.browser.data.local.db.dao.DownloadDao
import com.lumee.browser.data.local.db.dao.HistoryDao
import com.lumee.browser.data.local.db.dao.RecentSearchDao
import com.lumee.browser.data.local.db.dao.ShortcutDao
import com.lumee.browser.data.local.db.dao.SitePermissionDao
import com.lumee.browser.data.local.db.dao.TabDao
import com.lumee.browser.data.repository.BookmarkRepository
import com.lumee.browser.data.repository.DownloadRepository
import com.lumee.browser.data.repository.HistoryRepository
import com.lumee.browser.data.repository.PermissionRepository
import com.lumee.browser.data.repository.RecentSearchRepository
import com.lumee.browser.data.repository.SettingsRepository
import com.lumee.browser.data.repository.ShortcutRepository
import com.lumee.browser.data.repository.TabRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object LumeeModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LumeeDatabase =
        LumeeDatabase.create(context)

    @Provides
    fun provideBookmarkDao(db: LumeeDatabase): BookmarkDao = db.bookmarkDao()

    @Provides
    fun provideHistoryDao(db: LumeeDatabase): HistoryDao = db.historyDao()

    @Provides
    fun provideDownloadDao(db: LumeeDatabase): DownloadDao = db.downloadDao()

    @Provides
    fun provideTabDao(db: LumeeDatabase): TabDao = db.tabDao()

    @Provides
    fun provideSitePermissionDao(db: LumeeDatabase): SitePermissionDao = db.sitePermissionDao()

    @Provides
    fun provideShortcutDao(db: LumeeDatabase): ShortcutDao = db.shortcutDao()

    @Provides
    fun provideRecentSearchDao(db: LumeeDatabase): RecentSearchDao = db.recentSearchDao()

    @Provides
    @Singleton
    fun provideSettingsDataStore(@ApplicationContext context: Context): SettingsDataStore =
        SettingsDataStore(context)

    @Provides
    @Singleton
    fun provideSettingsRepository(dataStore: SettingsDataStore): SettingsRepository =
        SettingsRepository(dataStore)

    @Provides
    @Singleton
    fun provideBookmarkRepository(dao: BookmarkDao): BookmarkRepository =
        BookmarkRepository(dao)

    @Provides
    @Singleton
    fun provideHistoryRepository(dao: HistoryDao): HistoryRepository =
        HistoryRepository(dao)

    @Provides
    @Singleton
    fun provideDownloadRepository(dao: DownloadDao): DownloadRepository =
        DownloadRepository(dao)

    @Provides
    @Singleton
    fun provideTabRepository(dao: TabDao): TabRepository =
        TabRepository(dao)

    @Provides
    @Singleton
    fun providePermissionRepository(dao: SitePermissionDao): PermissionRepository =
        PermissionRepository(dao)

    @Provides
    @Singleton
    fun provideShortcutRepository(
        dao: ShortcutDao,
        settingsDataStore: SettingsDataStore
    ): ShortcutRepository = ShortcutRepository(dao, settingsDataStore)

    @Provides
    @Singleton
    fun provideRecentSearchRepository(dao: RecentSearchDao): RecentSearchRepository =
        RecentSearchRepository(dao)

    @Provides
    @Singleton
    fun provideGeckoRuntimeManager(@ApplicationContext context: Context): GeckoRuntimeManager =
        GeckoRuntimeManager(context)

    @Provides
    @Singleton
    fun provideBrowserDownloadManager(
        @ApplicationContext context: Context,
        downloadRepository: DownloadRepository
    ): BrowserDownloadManager = BrowserDownloadManager(context, downloadRepository)
}
