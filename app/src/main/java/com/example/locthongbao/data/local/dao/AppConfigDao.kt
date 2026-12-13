package com.example.locthongbao.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.locthongbao.data.local.entity.AppConfigEntity
import kotlinx.coroutines.flow.Flow


@Dao
interface AppConfigDao {
    @Query("SELECT * FROM app_configs")
    fun observeAllConfigs(): Flow<List<AppConfigEntity>>

    @Query("SELECT * FROM app_configs WHERE packageName = :packageName LIMIT 1")
    suspend fun getConfig(packageName: String): AppConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConfig(config: AppConfigEntity)
}