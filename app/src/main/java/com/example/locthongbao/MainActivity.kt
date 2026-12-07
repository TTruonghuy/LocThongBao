package com.example.locthongbao

import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.locthongbao.data.service.NotiListenerService
import com.example.locthongbao.ui.components.buttons.MainAppContainer
import com.example.locthongbao.ui.permission.PermissionScreen
import com.example.locthongbao.ui.theme.LocThongBaoTheme
import com.example.locthongbao.util.PermissionUtil
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LocThongBaoTheme {
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current

                val isServiceRunning by NotiListenerService.isServiceRunning.collectAsState()

                val listenerComponentName = remember(context) {
                    ComponentName(context, NotiListenerService::class.java)
                }

                var hasNotificationAccess by remember {
                    mutableStateOf(PermissionUtil.isNotificationListenerEnable(context))
                }
                var hasBatteryIgnore by remember {
                    mutableStateOf(PermissionUtil.isIgnoringBatteryOptimizations(context))
                }

                // Trạng thái chờ tự đánh thức dịch vụ
                var isCheckingService by remember { mutableStateOf(true) }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            val granted = PermissionUtil.isNotificationListenerEnable(context)
                            val batteryOk = PermissionUtil.isIgnoringBatteryOptimizations(context)
                            hasNotificationAccess = granted
                            hasBatteryIgnore = batteryOk

                            if (granted) {
                                runCatching {
                                    NotiListenerService.reviveService(context)
                                }
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                val hasAllPermissions = hasNotificationAccess && hasBatteryIgnore

                // Tự động kích hoạt dịch vụ với thời gian CHỜ TỐI ĐA (15 giây).
                // Nếu dịch vụ tự kết nối lại được lúc nào (0.1s, 0.5s, 2s...) thì VÀO THẲNG APP NGAY LÚC ĐÓ, không phải chờ hết 15s.
                LaunchedEffect(hasAllPermissions, isServiceRunning) {
                    if (hasAllPermissions) {
                        if (isServiceRunning) {
                            isCheckingService = false
                        } else {
                            isCheckingService = true
                            runCatching {
                                NotiListenerService.reviveService(context)
                            }
                            // Thời gian chờ TỐI ĐA 15 giây (nếu tự tỉnh lại sớm hơn thì Coroutine tự hủy ngay)
                            delay(15000L)
                            isCheckingService = false
                        }
                    } else {
                        isCheckingService = false
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    when {
                        // 1. Thiếu quyền cơ bản -> Hiện màn xin quyền
                        !hasAllPermissions -> {
                            PermissionScreen(
                                isServiceRunning = isServiceRunning,
                                listenerComponentName = listenerComponentName
                            )
                        }

                        // 2. Dịch vụ ĐÃ TỰ TỈNH LẠI (Dù ở giây thứ 0.1s, 1s hay 5s) -> VÀO THẲNG APP NGAY TẬP TỨC
                        isServiceRunning -> {
                            MainAppContainer()
                        }

                        // 3. Đang trong thời gian chờ TỐI ĐA 15s cho Dịch vụ tự thức dậy -> Hiện màn hình chờ nhẹ nhàng
                        isCheckingService -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(24.dp)
                                ) {
                                    CircularProgressIndicator()
                                    Spacer(modifier = Modifier.height(20.dp))
                                    Text(
                                        text = "Đang kết nối lại dịch vụ...",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Hệ thống đang tự động kích hoạt lại dịch vụ ngầm. Vui lòng chờ trong giây lát...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(24.dp))
                                    TextButton(
                                        onClick = { isCheckingService = false }
                                    ) {
                                        Text(
                                            text = "Xử lý thủ công ngay",
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        // 4. Hết 15 giây TỐI ĐA mà Dịch vụ VẪN KHÔNG THỂ tự tỉnh lại -> Hiện cảnh báo Tắt/Bật thủ công
                        else -> {
                            PermissionScreen(
                                isServiceRunning = false,
                                listenerComponentName = listenerComponentName
                            )
                        }
                    }
                }
            }
        }
    }
}