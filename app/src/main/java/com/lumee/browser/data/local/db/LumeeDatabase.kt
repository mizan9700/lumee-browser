package com.lumee.browser.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.lumee.browser.data.local.db.dao.BookmarkDao
import com.lumee.browser.data.local.db.dao.DownloadDao
import com.lumee.browser.data.local.db.dao.HistoryDao
import com.lumee.browser.data.local.db.dao.RecentSearchDao
import com.lumee.browser.data.local.db.dao.ShortcutDao
import com.lumee.browser.data.local.db.dao.SitePermissionDao
import com.lumee.browser.data.local.db.dao.TabDao
import com.lumee.browser.data.local.db.entities.BookmarkEntity
import com.lumee.browser.data.local.db.entities.BookmarkFolderEntity
import com.lumee.browser.data.local.db.entities.DownloadEntity
import com.lumee.browser.data.local.db.entities.HistoryEntity
import com.lumee.browser.data.local.db.entities.RecentSearchEntity
import com.lumee.browser.data.local.db.entities.ShortcutEntity
import com.lumee.browser.data.local.db.entities.SitePermissionEntity
import com.lumee.browser.data.local.db.entities.TabEntity

@Database(
    entities = [
        BookmarkEntity::class,
        BookmarkFolderEntity::class,
        HistoryEntity::class,
        DownloadEntity::class,
        TabEntity::class,
        SitePermissionEntity::class,
        ShortcutEntity::class,
        RecentSearchEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class LumeeDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao
    abstract fun downloadDao(): DownloadDao
    abstract fun tabDao(): TabDao
    abstract fun sitePermissionDao(): SitePermissionDao
    abstract fun shortcutDao(): ShortcutDao
    abstract fun recentSearchDao(): RecentSearchDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE history ADD COLUMN visitCount INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE history ADD COLUMN syncId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE history ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bookmarks ADD COLUMN syncId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE bookmarks ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bookmark_folders ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bookmark_folders ADD COLUMN syncId TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `shortcuts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `url` TEXT NOT NULL,
                        `badge` TEXT NOT NULL,
                        `accentHex` INTEGER NOT NULL,
                        `orderIndex` INTEGER NOT NULL,
                        `isDefault` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_shortcuts_url` ON `shortcuts` (`url`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_shortcuts_orderIndex` ON `shortcuts` (`orderIndex`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recent_searches` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `query` TEXT NOT NULL,
                        `searchedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_recent_searches_query` ON `recent_searches` (`query`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recent_searches_searchedAt` ON `recent_searches` (`searchedAt`)")
            }
        }

        fun create(context: Context): LumeeDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                LumeeDatabase::class.java,
                "lumee_browser.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
        }
    }
}
