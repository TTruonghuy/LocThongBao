package com.example.locthongbao.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.locthongbao.data.local.entity.NotificationEntity
import com.example.locthongbao.ui.components.buttons.EdgeActionDockedButton
import com.example.locthongbao.ui.components.buttons.EdgeBackDockedButton
import com.example.locthongbao.ui.components.buttons.EdgeDeleteDockedButton
import com.example.locthongbao.util.getAppIcon
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationListScreen(
    notifications: List<NotificationEntity>,
    emptyMessage: String,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    onBack: (() -> Unit)? = null,
    showAppHeaderOnItem: Boolean = true,
    onDeleteItem: ((NotificationEntity) -> Unit)? = null,
    onToggleSpamItem: ((NotificationEntity) -> Unit)? = null,
    isBlockedScreen: Boolean = false
) {
    val context = LocalContext.current
    var showConfirmDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    var revealedItemId by remember { mutableStateOf<Long?>(null) }

    // Tập hợp ID các thông báo đang được chọn
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val isSelectionMode = selectedIds.isNotEmpty()

    val firstItem = notifications.firstOrNull()
    val appNameText = title?.substringBefore(" (") ?: firstItem?.appName ?: "Thông báo"
    val iconBitmap = remember(firstItem?.packageName) {
        firstItem?.packageName?.let { getAppIcon(it, context.packageManager) }
    }

    var showSwipeHint by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(10000L) // Đếm ngược đúng 4 giây
        showSwipeHint = false // Tự động ẩn nhẹ nhàng sau 4s
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && revealedItemId != null) {
            revealedItemId = null
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Xoá tất cả") },
            text = { Text("Bạn có chắc muốn xoá toàn bộ thông báo trong mục này không?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmDialog = false
                        onClearAll()
                    }
                ) {
                    Text("Xoá")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Huỷ")
                }
            }
        )
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        if (title != null || onBack != null) {
            TopAppBar(
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Quay lại"
                            )
                        }
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap,
                                contentDescription = appNameText,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Column(
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = appNameText,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                val isDark = isSystemInDarkTheme()
                                val badgeText = if (isBlockedScreen) "Đã lọc" else "Đã nhận"
                                val badgeBgColor = if (isBlockedScreen) {
                                    if (isDark) Color(0xFF381C1C) else Color(0xFFFFEBEE)
                                } else {
                                    if (isDark) Color(0xFF1B3320) else Color(0xFFE8F5E9)
                                }
                                val badgeTextColor = if (isBlockedScreen) {
                                    if (isDark) Color(0xFFFF8A80) else Color(0xFFC62828)
                                } else {
                                    if (isDark) Color(0xFF81C784) else Color(0xFF2E7D32)
                                }

                                Surface(
                                    color = badgeBgColor,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = badgeText,
                                        color = badgeTextColor,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(
                                            horizontal = 6.dp,
                                            vertical = 2.dp
                                        )
                                    )
                                }
                            }

                            Text(
                                text = if (isSelectionMode) "Đã chọn ${selectedIds.size}/${notifications.size}" else "${notifications.size} thông báo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )

        AnimatedVisibility(
            visible = showSwipeHint ,//&& hasItems,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 16.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = "Ấn giữ để chọn - Trượt sang trái để thao tác",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        }
        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
        ) {
            if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(emptyMessage)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 12.dp,
                        bottom = 120.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = notifications,
                        key = { it.id }
                    ) { item ->
                        val isSelected = item.id in selectedIds

                        NotificationCardItem(
                            item = item,
                            showAppHeader = showAppHeaderOnItem,
                            isRevealed = revealedItemId == item.id,
                            onRevealChange = { revealed ->
                                revealedItemId = if (revealed) item.id else null
                            },
                            isSelected = isSelected,
                            isSelectionMode = isSelectionMode,
                            onClick = {
                                if (isSelectionMode) {
                                    selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                }
                            },
                            onLongClick = {
                                // 🌟 Bật chế độ chọn khi bấm giữ
                                selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                            },
                            onDelete = onDeleteItem?.let { deleteCallback ->
                                {
                                    revealedItemId = null
                                    deleteCallback(item)
                                }
                            },
                            onToggleSpam = onToggleSpamItem?.let { toggleCallback ->
                                {
                                    revealedItemId = null
                                    toggleCallback(item)
                                }
                            },
                            isBlockedScreen = isBlockedScreen
                        )
                    }
                }
            }

            // --- CỤM 3 NÚT BÁM MÉP DƯỚI BÊN PHẢI ---
            // --- CỤM NÚT BÁM MÉP DƯỚI BÊN PHẢI (Thao tác 1 tay) ---
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 12.dp)
            ) {


                // 🌟 2. Nút "Chọn tất cả" / "Bỏ chọn tất cả" (Xuất hiện khi ở chế độ Chọn nhiều)
                if (isSelectionMode) {
                    val isAllSelected = selectedIds.size == notifications.size
                    val selectAllLabel = if (isAllSelected) "Bỏ chọn tất cả" else "Chọn tất cả"

                    EdgeActionDockedButton(
                        label = selectAllLabel,
                        textColor = MaterialTheme.colorScheme.primary,
                        onClick = {
                            selectedIds = if (isAllSelected) {
                                emptySet() // Bỏ chọn toàn bộ
                            } else {
                                notifications.map { it.id }.toSet() // Chọn toàn bộ thông báo
                            }
                        }
                    )
                }

                // 3. Nút "Đây là rác (N)" / "Không phải rác (N)" (Xuất hiện khi có ít nhất 1 thẻ được chọn)
                if (isSelectionMode && onToggleSpamItem != null) {
                    val spamLabel = if (isBlockedScreen) "Không phải rác (${selectedIds.size})" else "Đây là rác (${selectedIds.size})"
                    val spamColor = if (isBlockedScreen) Color(0xFF2E7D32) else Color(0xFFE65100)

                    EdgeActionDockedButton(
                        label = spamLabel,
                        textColor = spamColor,
                        onClick = {
                            val itemsToToggle = notifications.filter { it.id in selectedIds }
                            itemsToToggle.forEach { onToggleSpamItem(it) }
                            selectedIds = emptySet() // Reset danh sách chọn
                        }
                    )
                }
                // 1. Nút "Quay lại"
                if (onBack != null) {
                    EdgeBackDockedButton(onClick = onBack)
                }

                // 4. Nút Xoá năng động: "Xoá (N)" khi có chọn, hoặc "Xoá (Tổng số)" khi ở bình thường
                if (notifications.isNotEmpty()) {
                    val deleteLabel = if (isSelectionMode) {
                        "Xoá (${selectedIds.size})"
                    } else {
                        "Xoá (${notifications.size})"
                    }

                    EdgeDeleteDockedButton(
                        label = deleteLabel,
                        onClick = {
                            if (isSelectionMode) {
                                val itemsToDelete = notifications.filter { it.id in selectedIds }
                                itemsToDelete.forEach { onDeleteItem?.invoke(it) }
                                selectedIds = emptySet()
                            } else {
                                showConfirmDialog = true // Mở dialog xác nhận xóa tất cả
                            }
                        }
                    )
                }
            }
        }
    }
}