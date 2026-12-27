package com.example.locthongbao.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.locthongbao.data.local.entity.NotificationEntity
import com.example.locthongbao.ui.components.buttons.SwipeActionButton
import com.example.locthongbao.util.formatNotificationDateTime
import com.example.locthongbao.util.getAppIcon
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val SwipeDeleteRed = Color(0xFFC62828)
private val SwipeMarkSpamOrange = Color(0xFFE65100)
private val SwipeMarkSafeGreen = Color(0xFF2E7D32)

@Composable
fun NotificationCardItem(
    item: NotificationEntity,
    modifier: Modifier = Modifier,
    showAppHeader: Boolean = true,
    onDelete: (() -> Unit)? = null,
    onToggleSpam: (() -> Unit)? = null,
    isBlockedScreen: Boolean = false,
    isRevealed: Boolean = false,
    onRevealChange: ((revealed: Boolean) -> Unit)? = null,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val isSpam = item.isFiltered
    val formattedTime = remember(item.postTime) {
        formatNotificationDateTime(item.postTime)
    }

    val isDark = isSystemInDarkTheme()
    val cardBackgroundColor = if (isSpam) {
        if (isDark) Color(0xFF201616) else Color(0xFFFAF3F3)
    } else {
        if (isDark) Color(0xFF151D17) else Color(0xFFF4F9F5)
    }

    val iconBitmap = remember(item.packageName) {
        getAppIcon(item.packageName, context.packageManager)
    }

    val canSwipe = (onDelete != null || onToggleSpam != null) && !isSelectionMode
    val revealWidthDp = 106.dp
    val revealWidthPx = with(density) { revealWidthDp.toPx() }
    val touchSlopPx = with(density) { 14.dp.toPx() }

    var internalRevealed by remember(item.id) { mutableStateOf(false) }
    val effectiveRevealed = if (onRevealChange != null) isRevealed else internalRevealed

    val setRevealed: (Boolean) -> Unit = { next ->
        if (onRevealChange != null) {
            onRevealChange(next)
        } else {
            internalRevealed = next
        }
    }

    val offsetX = remember(item.id) { Animatable(0f) }

    LaunchedEffect(effectiveRevealed, canSwipe) {
        val target = if (canSwipe && effectiveRevealed) -revealWidthPx else 0f
        if (offsetX.value != target) {
            offsetX.animateTo(target, animationSpec = tween(durationMillis = 160))
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
    ) {
        // Lớp nút ẩn bên dưới khi lướt ngang
        if (canSwipe) {
            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(end = 6.dp, top = 4.dp, bottom = 4.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.width(revealWidthDp - 10.dp)
                ) {
                    if (onToggleSpam != null) {
                        SwipeActionButton(
                            text = if (isBlockedScreen) "Không phải rác" else "Đây là rác",
                            textColor = if (isBlockedScreen) SwipeMarkSafeGreen else SwipeMarkSpamOrange,
                            enabled = effectiveRevealed,
                            height = 30.dp,
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            onClick = {
                                setRevealed(false)
                                onToggleSpam()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (onDelete != null) {
                        SwipeActionButton(
                            text = "Xoá",
                            textColor = SwipeDeleteRed,
                            enabled = effectiveRevealed,
                            height = 30.dp,
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            onClick = {
                                setRevealed(false)
                                onDelete()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Thẻ thông báo chính (Xử lý Vuốt ngang + Bấm giữ + Chạm chọn)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .offset { IntOffset(x = offsetX.value.roundToInt(), y = 0) }
                .pointerInput(item.id, isSelectionMode, canSwipe, isSelected) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startTime = System.currentTimeMillis()
                        var totalDx = 0f
                        var totalDy = 0f
                        var isHorizontalSwipe = false
                        var isLongPressTriggered = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            val elapsed = System.currentTimeMillis() - startTime

                            // Bấm giữ > 380ms -> Kích hoạt Chọn nhiều
                            if (!isLongPressTriggered && !isHorizontalSwipe && elapsed >= 380L && abs(totalDx) < touchSlopPx && abs(totalDy) < touchSlopPx) {
                                isLongPressTriggered = true
                                onLongClick?.invoke()
                            }

                            if (!change.pressed) {
                                if (isHorizontalSwipe) {
                                    val shouldOpen = offsetX.value <= -revealWidthPx * 0.45f
                                    setRevealed(shouldOpen)
                                    scope.launch {
                                        offsetX.animateTo(
                                            targetValue = if (shouldOpen) -revealWidthPx else 0f,
                                            animationSpec = tween(durationMillis = 160)
                                        )
                                    }
                                } else if (!isLongPressTriggered && abs(totalDx) < touchSlopPx && abs(totalDy) < touchSlopPx) {
                                    if (isSelectionMode) {
                                        onClick?.invoke()
                                    } else if (effectiveRevealed) {
                                        setRevealed(false)
                                    } else {
                                        onClick?.invoke()
                                    }
                                }
                                break
                            }

                            val delta = change.position - change.previousPosition
                            totalDx += delta.x
                            totalDy += delta.y

                            if (!isHorizontalSwipe && canSwipe) {
                                if (abs(totalDy) > touchSlopPx && abs(totalDy) >= abs(totalDx)) {
                                    break
                                }
                                if (abs(totalDx) > touchSlopPx && abs(totalDx) > abs(totalDy) * 1.35f) {
                                    isHorizontalSwipe = true
                                }
                            }

                            if (isHorizontalSwipe) {
                                change.consume()
                                val nextValue = (offsetX.value + delta.x).coerceIn(-revealWidthPx, 0f)
                                scope.launch {
                                    offsetX.snapTo(nextValue)
                                }
                            }
                        }
                    }
                },
            shape = RoundedCornerShape(12.dp),
            border = if (isSelected) {
                BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.10f))
            },
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            colors = CardDefaults.cardColors(
                containerColor = cardBackgroundColor
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showAppHeader) {
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap,
                                contentDescription = "App Icon",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (item.appName.isNotBlank()) {
                            Text(
                                text = item.appName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                modifier = Modifier
                                    .background(
                                        color = Color.Gray.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (item.title.isNotBlank()) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        softWrap = false
                    )

                    // Hiển thị icon Check khi thẻ được chọn
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Đã chọn",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (item.text.isNotBlank()) {
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}