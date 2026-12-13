package com.example.locthongbao.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.locthongbao.data.local.entity.UserRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserRuleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: UserRuleEntity)

    @Query("SELECT * FROM user_rules WHERE packageName = :packageName")
    suspend fun getRulesForPackage(packageName: String): List<UserRuleEntity>

    @Query("SELECT * FROM user_rules WHERE packageName = :packageName")
    fun observeRulesForPackage(packageName: String): Flow<List<UserRuleEntity>>

    @Query("DELETE FROM user_rules WHERE id = :id")
    suspend fun deleteRuleById(id: Long)
}