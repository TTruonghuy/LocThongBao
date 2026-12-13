package com.example.locthongbao.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "user_rules",
    indices = [Index(value = ["packageName", "patternText"], unique = true)]
)
data class UserRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val packageName: String,
    val patternText: String,        // Mẫu câu đã mặt nạ hóa số thành '#'
    val rawSampleTitle: String,     // Tiêu đề mẫu ban đầu
    val rawSampleText: String,      // Nội dung mẫu ban đầu
    val isSpam: Boolean,            // true = Mẫu Rác, false = Mẫu An toàn
    val createdAt: Long = System.currentTimeMillis()
)