package com.example.locthongbao.ui.components.buttons

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.locthongbao.R
import com.example.locthongbao.ui.screens.applist.AppListScreen
import com.example.locthongbao.ui.screens.blocknotifications.BlockedNotificationsScreen
import com.example.locthongbao.ui.screens.notifications.MainDashboardScreen
import com.example.locthongbao.ui.screens.settings.SettingsScreen
import com.example.locthongbao.ui.MainViewModel

enum class BottomTab(val title: String) {
    NOTIFICATION("Thông báo"),
    BLOCK_NOTIFICATION("Đã lọc"),
    APP_LIST("Ứng dụng"),
    SETTINGS("Cài đặt")
}

@Composable
fun AnimatedBottomNavItem(
    label: String,
    @DrawableRes selectedIconRes: Int,
    @DrawableRes unselectedIconRes: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    baseIconSize: Dp = 24.dp,
    offsetYSelected: Dp = (-3).dp

) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.3f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "IconScale"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray,
        animationSpec = tween(durationMillis = 300),
        label = "IconColor"
    )

    // Trượt lên nhẹ có độ nảy khi được chọn, về 0.dp khi bỏ chọn
    val offsetY by animateDpAsState(
        targetValue = if (isSelected) offsetYSelected else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "IconOffsetY"
    )

    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(id = if (isSelected) selectedIconRes else unselectedIconRes),
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier
                .size(baseIconSize)
                .scale(scale)
                .offset(y = offsetY)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun MainAppContainer() {

    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("app_settings", Context.MODE_PRIVATE) }

    //  kiểm tra xem người dùng đã từng xem Hướng dẫn lần đầu chưa
    var showFirstTimeGuide by remember {
        mutableStateOf(!prefs.getBoolean("has_seen_first_onboarding", false))
    }
    var currentTab by remember { mutableStateOf(BottomTab.NOTIFICATION) }
    val viewModel: MainViewModel = viewModel()
    val knownPackages by viewModel.knownPackages.collectAsState()
    val notificationCounts by viewModel.notificationCounts.collectAsState()
    val appConfigs by viewModel.appConfigs.collectAsState()

//    // hiển thị Dialog Hướng dẫn lần đầu (Chỉ hiện 1 lần duy nhất)
//    if (showFirstTimeGuide) {
//        FirstTimeOnboardingDialog(
//            onDismiss = {
//                prefs.edit().putBoolean("has_seen_first_onboarding", true).apply()
//                showFirstTimeGuide = false
//            }
//        )
//    }

    Scaffold(
        bottomBar = {
            Surface(
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(

                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(64.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    AnimatedBottomNavItem(
                    label = BottomTab.APP_LIST.title,
                    selectedIconRes = R.drawable.ic_app_list,
                    unselectedIconRes = R.drawable.ic_app_list,
                    isSelected = currentTab == BottomTab.APP_LIST,
                    onClick = { currentTab = BottomTab.APP_LIST },
                    modifier = Modifier.weight(1f)
                )
                    AnimatedBottomNavItem(
                        label = BottomTab.NOTIFICATION.title,
                        selectedIconRes = R.drawable.ic_notification_list,
                        unselectedIconRes = R.drawable.ic_notification_list,
                        isSelected = currentTab == BottomTab.NOTIFICATION,
                        onClick = { currentTab = BottomTab.NOTIFICATION },
                        modifier = Modifier.weight(1f)
                    )
                    AnimatedBottomNavItem(
                        label = BottomTab.BLOCK_NOTIFICATION.title,
                        selectedIconRes = R.drawable.ic_blocknotification_list,
                        unselectedIconRes = R.drawable.ic_blocknotification_list,
                        isSelected = currentTab == BottomTab.BLOCK_NOTIFICATION,
                        onClick = { currentTab = BottomTab.BLOCK_NOTIFICATION },
                       // baseIconSize = 27.dp,
                        modifier = Modifier.weight(1f)

                    )

                    AnimatedBottomNavItem(
                        label = BottomTab.SETTINGS.title,
                        selectedIconRes = R.drawable.ic_settings,
                        unselectedIconRes = R.drawable.ic_settings,
                        isSelected = currentTab == BottomTab.SETTINGS,
                        onClick = { currentTab = BottomTab.SETTINGS },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                BottomTab.NOTIFICATION -> MainDashboardScreen()
                BottomTab.BLOCK_NOTIFICATION -> BlockedNotificationsScreen()
                BottomTab.APP_LIST -> AppListScreen(
                    knownPackages = knownPackages,
                    notificationCounts = notificationCounts,
                    appConfigs = appConfigs,
                    onToggleSave = { pkg, enabled ->
                        viewModel.toggleSaveNotification(pkg, enabled)
                    },
                    onToggleFilter = { pkg, enabled ->
                        viewModel.toggleFilterNotification(pkg, enabled)
                    }
                )
                BottomTab.SETTINGS -> SettingsScreen()
            }
        }
    }
}

//@Composable
//fun FirstTimeOnboardingDialog(
//    onDismiss: () -> Unit
//) {
//    var step by remember { mutableIntStateOf(1) }
//
//    Dialog(onDismissRequest = {}) {
//        Surface(
//            shape = RoundedCornerShape(20.dp),
//            //color = MaterialTheme.colorScheme.surface,
//            tonalElevation = 6.dp,
//            shadowElevation = 8.dp,
//            modifier = Modifier.fillMaxWidth()
//        ) {
//            Column(
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .padding(20.dp),
//                horizontalAlignment = Alignment.CenterHorizontally,
//                verticalArrangement = Arrangement.spacedBy(16.dp)
//            ) {
//                // 1. Tiêu đề bước
//                Text(
//                    text = if (step == 1) "Cách thao tác với thông báo" else "Cách chọn nhiều thông báo" ,
//                    style = MaterialTheme.typography.titleMedium,
//                    fontWeight = FontWeight.Bold,
//                    textAlign = TextAlign.Center
//                )
//
//                // 2. Khung chứa ảnh minh họa (Sau này bạn chỉ cần chèn Image vào đây)
//                Image(
//                    painter = painterResource(
//                        id = if (step == 1) R.drawable.guide_step1 else R.drawable.guide_step2
//                    ),
//                    contentDescription = "Ảnh hướng dẫn thao tác",
//                    contentScale = ContentScale.Fit, // Hoặc ContentScale.Fit để vừa khít khung
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .height(450.dp)
//                        .clip(RoundedCornerShape(10.dp))
//                )
//
//                // 4. Nút bấm chính giữa bên dưới ("Tiếp theo" -> "Đã hiểu")
//                Box(
//                    modifier = Modifier.fillMaxWidth(),
//                    contentAlignment = Alignment.Center
//                ) {
//                    Button(
//                        onClick = {
//                            if (step == 1) {
//                                step = 2
//                            } else {
//                                onDismiss()
//                            }
//                        },
//                        modifier = Modifier.fillMaxWidth(0.75f),
//                        shape = RoundedCornerShape(12.dp)
//                    ) {
//                        Text(
//                            text = if (step == 1) "Tiếp theo" else "Đã hiểu",
//                            fontWeight = FontWeight.Bold
//                        )
//                    }
//                }
//            }
//        }
//    }
//}