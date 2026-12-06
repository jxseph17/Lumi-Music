package com.lumi.music.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        HistoryEntity::class,
        SearchQueryEntity::class,
        ArtistEntity::class,
        AlbumEntity::class,
        DownloadEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LumiDatabase : RoomDatabase() {
    abstract fun dao(): LumiDao

    companion object {
        @Volatile
        private var instance: LumiDatabase? = null

        fun get(context: Context): LumiDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                LumiDatabase::class.java,
                "lumi-music.db"
            ).fallbackToDestructiveMigration().build().also { instance = it }
        }
    }
}
