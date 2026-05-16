package com.xiong.focuslauncher.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.xiong.focuslauncher.data.local.dao.AppFrictionDao
import com.xiong.focuslauncher.data.local.dao.FocusSessionDao
import com.xiong.focuslauncher.data.local.dao.PinnedAppDao
import com.xiong.focuslauncher.data.local.entity.AppFriction
import com.xiong.focuslauncher.data.local.entity.Converters
import com.xiong.focuslauncher.data.local.entity.FocusSession
import com.xiong.focuslauncher.data.local.entity.PinnedApp

@Database(
    entities = [FocusSession::class, AppFriction::class, PinnedApp::class],
    version = 6,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun appFrictionDao(): AppFrictionDao
    abstract fun pinnedAppDao(): PinnedAppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "focus_launcher_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
