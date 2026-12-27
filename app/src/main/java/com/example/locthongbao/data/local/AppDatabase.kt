package com.example.locthongbao.data.local
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.locthongbao.data.local.dao.AppConfigDao
import com.example.locthongbao.data.local.dao.NotificationDao
import com.example.locthongbao.data.local.dao.UserRuleDao
import com.example.locthongbao.data.local.entity.AppConfigEntity
import com.example.locthongbao.data.local.entity.NotificationEntity
import com.example.locthongbao.data.local.entity.UserRuleEntity



@Database(
    entities = [NotificationEntity::class, AppConfigEntity::class, UserRuleEntity::class],
    version = 4,
    exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun notificationDao(): NotificationDao
    abstract fun appConfigDao(): AppConfigDao
    abstract fun userRuleDao(): UserRuleDao
    companion object{
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this){
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "locthongbao_db"
                )   .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                INSTANCE  = instance
                instance
            }
        }
    }
}