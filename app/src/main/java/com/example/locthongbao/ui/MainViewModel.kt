package com.example.locthongbao.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.locthongbao.data.local.entity.AppConfigEntity
import com.example.locthongbao.data.local.AppDatabase
import com.example.locthongbao.data.local.entity.NotificationEntity
import com.example.locthongbao.data.local.entity.UserRuleEntity
import com.example.locthongbao.ui.screens.applist.AppNotificationConfig
import com.example.locthongbao.util.NotificationMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getDatabase(application).notificationDao()
    private val appConfigDao = AppDatabase.getDatabase(application).appConfigDao()

    private val appConfigPrefs = application.getSharedPreferences(
        "app_notification_configs",
        Context.MODE_PRIVATE
    )

    private val userRuleDao = AppDatabase.getDatabase(application).userRuleDao()

    // 1. Quản lý StateFlow cấu hình app
    val appConfigs: StateFlow<Map<String, AppNotificationConfig>> =
        appConfigDao.observeAllConfigs()
            .map { list ->
                list.associate { entity ->
                    entity.packageName to AppNotificationConfig(
                        saveNotification = entity.saveNotification,
                        filterNotification = entity.filterNotification
                    )
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyMap()
            )

    // 2. Hàm bật/tắt LƯU thông báo
    fun toggleSaveNotification(packageName: String, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = appConfigDao.getConfig(packageName) ?: AppConfigEntity(packageName = packageName)
            appConfigDao.upsertConfig(current.copy(saveNotification = enabled))
        }
    }

    // 3. Hàm bật/tắt LỌC thông báo
    fun toggleFilterNotification(packageName: String, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = appConfigDao.getConfig(packageName) ?: AppConfigEntity(packageName = packageName)
            appConfigDao.upsertConfig(current.copy(filterNotification = enabled))
        }
    }

    val notifications: StateFlow<List<NotificationEntity>?> = dao.getAllNotifications()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    // Danh sách thông báo cho qua (chưa bị chặn)
    val allowedNotifications: StateFlow<List<NotificationEntity>?> = notifications
        .map { list -> list?.filter { !it.isFiltered } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    // Danh sách thông báo bị chặn
    val blockedNotifications: StateFlow<List<NotificationEntity>?> = notifications
        .map { list -> list?.filter { it.isFiltered } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val notificationCounts: StateFlow<Map<String, Int>> =
        dao.observeNotificationCounts()
            .map { list ->
                list.associate {
                    it.packageName to it.total
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyMap()
            )


    val knownPackages: StateFlow<Set<String>> =
        notificationCounts
            .map { it.keys }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptySet()
            )


    init {
        viewModelScope.launch(Dispatchers.IO) {
            dao.cleanSystemGarbage()
        }
    }


    fun clearAllowedNotifications() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.clearAllowedNotifications()
        }
    }

    fun clearBlockedNotifications() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.clearBlockedNotifications()
        }
    }

    fun deleteAllowedGroup(packageName: String) {
        viewModelScope.launch {
            dao.deleteAllowedByPackage(packageName)
        }
    }

    fun deleteBlockedGroup(packageName: String) {
        viewModelScope.launch {
            dao.deleteBlockedByPackage(packageName)
        }
    }

    fun deleteNotificationById(id: Long) {
        viewModelScope.launch {
            dao.deleteById(id)
        }
    }

    fun onToggleSpamItem(item: NotificationEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val nextFiltered = !item.isFiltered
            val nextReason = if (nextFiltered) {
                "Người dùng đánh dấu: Rác"
            } else {
                "Người dùng đánh dấu: Bình thường"
            }

            // 1. Cập nhật bản ghi thông báo hiện tại
            dao.updateManualClassification(
                id = item.id,
                isFiltered = nextFiltered,
                reason = nextReason
            )

            // 2. TẠO HOẶC CẬP NHẬT MẪU CÂU TỰ HỌC (GỘP MẪU THÔNG MINH)
            val newPattern = NotificationMatcher.normalizeAndMask("${item.title} ${item.text}")
            if (newPattern.isNotBlank()) {
                val existingRules = userRuleDao.getRulesForPackage(item.packageName)
                val fullText = "${item.title} ${item.text}"

                // Tìm mẫu cũ có độ tương đồng >= 85%
                val similarRule = existingRules.find { rule ->
                    NotificationMatcher.calculateSimilarity(fullText, "${rule.rawSampleTitle} ${rule.rawSampleText}") >= 0.85f
                }

                if (similarRule != null) {
                    // 🔄 ĐÃ CÓ MẪU TƯƠNG ĐỒNG -> GHI ĐÈ / CẬP NHẬT QUYẾT ĐỊNH MỚI NHẤT
                    userRuleDao.insertRule(
                        similarRule.copy(
                            patternText = newPattern,
                            rawSampleTitle = item.title,
                            rawSampleText = item.text,
                            isSpam = nextFiltered, // Cập nhật theo ý chí mới nhất của người dùng
                            createdAt = System.currentTimeMillis()
                        )
                    )
                } else {
                    // ➕ MẪU MỚI HOÀN TOÀN -> THÊM MỚI
                    userRuleDao.insertRule(
                        UserRuleEntity(
                            packageName = item.packageName,
                            patternText = newPattern,
                            rawSampleTitle = item.title,
                            rawSampleText = item.text,
                            isSpam = nextFiltered
                        )
                    )
                }
            }
        }
    }


}