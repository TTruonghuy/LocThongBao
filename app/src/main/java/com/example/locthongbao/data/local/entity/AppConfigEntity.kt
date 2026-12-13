package com.example.locthongbao.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_configs")
data class AppConfigEntity(
    @PrimaryKey
    val packageName: String,
    val saveNotification: Boolean = true,
    val filterNotification: Boolean = true
)