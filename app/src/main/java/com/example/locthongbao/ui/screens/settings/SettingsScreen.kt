package com.example.locthongbao.ui.screens.settings

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.AlertDialogDefaults.containerColor
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.locthongbao.R
import com.example.locthongbao.util.PermissionUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboardManager = LocalClipboardManager.current
    val prefs = remember { context.getSharedPreferences("app_settings", Context.MODE_PRIVATE) }

    // 🔄 Tự động làm mới trạng thái quyền khi quay lại từ Cài đặt hệ thống (ON_RESUME)
    var resumeTrigger by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTrigger++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 1. Lưu thời gian giữ thông báo (Mặc định khi mới tải về là 7 ngày; 0 = không xóa)
    var retentionDays by remember { mutableIntStateOf(prefs.getInt("retention_days", 7)) }

    fun updateRetention(days: Int) {
        retentionDays = days
        prefs.edit().putInt("retention_days", days).apply()
    }

    // State cho mục Quyền sổ xuống (Expandable)
    var isPermissionsExpanded by remember { mutableStateOf(false) }

    // State cho các Dialog Hướng dẫn, Chính sách, Giới thiệu
    var showGuideDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Cài đặt", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // ==========================================
            // MỤC 1: THỜI GIAN LƯU TRỮ (MẶC ĐỊNH 7 NGÀY)
            // ==========================================
            SettingSectionHeader(title = "Tự động dọn dẹp bộ nhớ")
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_setting_time),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary, // 🎨 Tương thích Dark/Light Mode
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Thời gian lưu trữ thông báo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Tự động xóa các thông báo cũ hơn thời gian đã chọn",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Các nút chọn trực tiếp 3 / 7 / 30 / Không xóa
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val options = listOf(
                            3 to "3 ngày",
                            7 to "7 ngày",
                            30 to "30 ngày",
                            0 to "Không xóa"
                        )
                        options.forEach { (days, label) ->
                            val isSelected = (retentionDays == days)


                                val containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        }
                            val contentColor = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }

                            Surface(
                                onClick = { updateRetention(days) },
                                shape = RoundedCornerShape(10.dp),
                                color = containerColor,
                                border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier.weight(1.1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 9.dp, horizontal = 2.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = contentColor,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================
            // MỤC 2: DANH SÁCH QUYỀN APP (SỔ XUỐNG DROP DOWN)
            // ==========================================
            SettingSectionHeader(title = "Quyền ứng dụng")
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isPermissionsExpanded = !isPermissionsExpanded }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_permision),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary, // 🎨 Tương thích Dark/Light Mode
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Danh sách quyền của app",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Nhấn để xem chi tiết và kiểm tra trạng thái quyền",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (isPermissionsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Tự động làm mới dữ liệu quyền khi resume từ Cài đặt hệ thống
                    val isNotiOk = remember(resumeTrigger) {
                        PermissionUtil.isNotificationListenerEnable(context)
                    }
                    val isBatteryOk = remember(resumeTrigger) {
                        PermissionUtil.isIgnoringBatteryOptimizations(context)
                    }

                    AnimatedVisibility(visible = isPermissionsExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HorizontalDivider()

                            PermissionDetailRow(
                                title = "1. Quyền truy cập thông báo",
                                description = "Bắt buộc để nhận dạng và lọc thông báo rác.",
                                isGranted = isNotiOk,
                                onGrantClick = { PermissionUtil.openNotificationAccessSettings(context) }
                            )

                            PermissionDetailRow(
                                title = "2. Quyền không hạn chế Pin",
                                description = "Khuyên dùng để duy trì chạy ngầm ổn định.",
                                isGranted = isBatteryOk,
                                onGrantClick = { PermissionUtil.requestIgnoreBatteryOptimizations(context) }
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }

            // ==========================================
            // MỤC 3: HƯỚNG DẪN SỬ DỤNG
            // ==========================================
            SettingSectionHeader(title = "Hướng dẫn & Trợ giúp")
            SettingDrawableCard(
                drawableResId = R.drawable.ic_guider,
                title = "Hướng dẫn sử dụng",
                subtitle = "Xem hình ảnh minh họa các thao tác vuốt trái, đánh dấu rác...",
                onClick = { showGuideDialog = true }
            )

            // ==========================================
            // MỤC 4: CHÍNH SÁCH BẢO MẬT
            // ==========================================
            SettingDrawableCard(
                drawableResId = R.drawable.ic_security,
                title = "Chính sách bảo mật",
                subtitle = "Cam kết xử lý dữ liệu thông báo cục bộ 100% trên thiết bị",
                onClick = { showPrivacyDialog = true }
            )

            // ==========================================
            // MỤC 5: GIỚI THIỆU ỨNG DỤNG & TÁC GIẢ
            // ==========================================
            SettingDrawableCard(
                drawableResId = R.drawable.ic_about,
                title = "Giới thiệu ứng dụng & Tác giả",
                subtitle = "Thông tin chi tiết ứng dụng v1.0.0 và nhà phát triển",
                onClick = { showAboutDialog = true }
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // ==========================================
    // DIALOG HƯỚNG DẪN SỬ DỤNG
    // ==========================================
    if (showGuideDialog) {
        AlertDialog(
            onDismissRequest = { showGuideDialog = false },
            title = {
                Text(
                    text = "Hướng dẫn thao tác",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    GuideStepItem(
                        stepNumber = "1",
                        title = "Vuốt sang trái để thao tác nhanh",
                       // description = "Vuốt thẻ ứng dụng sang trái để hiển thị lựa chọn Xoá nhóm hoặc Xem tất cả.",
                        imageResId = R.drawable.guide_step11,
                        imageResId2 = R.drawable.guide_step12
                    )

                    GuideStepItem(
                        stepNumber = "2",
                        title = "Bấm giữ để chọn nhiều thông báo",
                        //description = "Bấm giữ vào thông báo để chọn nhiều thông báo và thao tác với các thông báo đã chọn.",
                        imageResId = R.drawable.guide_step2
                    )

                    //ảnh 2 phầnhướng dẫn đã để fit nhưng ảnh bề ngang quá nhỏ (tăng chiều dài "cho lăn để xem"), tăng chiều dài làm sao cho ảnh bề ngang gần bằng dialog

                }
            },
            confirmButton = {
                TextButton(onClick = { showGuideDialog = false }) { Text("Đóng") }
            }
        )
    }

    // ==========================================
    // DIALOG CHÍNH SÁCH BẢO MẬT
    // ==========================================
    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Chính sách bảo mật", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("1. Xử lý cục bộ 100%:", fontWeight = FontWeight.Bold)
                    Text("Toàn bộ thông báo được đọc, phân tích và lưu trữ ngay trên thiết bị của bạn. Không có bất kỳ dữ liệu nào được tải lên máy chủ ngoài.", style = MaterialTheme.typography.bodyMedium)

                    Text("2. Không thu thập dữ liệu cá nhân:", fontWeight = FontWeight.Bold)
                    Text("Ứng dụng không thu thập thông tin định danh, danh bạ hay vị trí của người dùng.", style = MaterialTheme.typography.bodyMedium)

                    Text("3. Quyền truy cập thông báo:", fontWeight = FontWeight.Bold)
                    Text("Quyền được sử dụng duy nhất cho mục đích hỗ trợ lọc và quản lý thông báo rác.", style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Đã hiểu") }
            }
        )
    }

    // ==========================================
    // DIALOG GIỚI THIỆU (RÕ RÀNG 2 PHẦN: CÔNG NGHỆ APP & TÁC GIẢ)
    // ==========================================
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Giới thiệu ứng dụng", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Lọc Thông Báo v1.0.0",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider()

                    // PHẦN 1: GIỚI THIỆU VỀ ỨNG DỤNG
                    Text(
                        text = "Về ứng dụng Lọc Thông Báo",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "• Tự động nhận diện, gom nhóm và loại bỏ các thông báo rác, quảng cáo hệ thống theo thời gian thực.\n" +
                                "• Tích hợp thuật toán tự học thông minh: Tự động ghi nhớ mẫu câu rác khi bạn đánh dấu để tự lọc cho các lần sau.\n" +
                                "• Quản lý khay thông báo gọn gàng, hỗ trợ tìm kiếm và lọc danh sách theo từng ứng dụng.\n" +
                                "• Tôn trọng riêng tư tuyệt đối: Dữ liệu được phân tích và lưu trữ cục bộ 100% trên điện thoại của bạn.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // PHẦN 2: GIỚI THIỆU VỀ TÁC GIẢ
                    Text(
                        text = "Về nhà phát triển",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "• Phát triển bởi: Trần Văn Trường Huy (TRHUY)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Email có thể nhấn để sao chép
                    val emailText = "tranvtruonghuy@gmail.com"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable {
                                clipboardManager.setText(AnnotatedString(emailText))
                                Toast.makeText(context, "Đã sao chép email: $emailText", Toast.LENGTH_SHORT).show()
                            }
                            //.padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = "• Liên hệ: ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = emailText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline
                        )
                    }

                    Text(
                        text = "• Thông điệp: Ứng dụng được xây dựng xuất phát từ nhu cầu thực tế nhằm giúp người dùng giữ cho khay thông báo điện thoại luôn gọn gàng và sạch sẻ. Rất mong nhận được đóng góp ý kiến của bạn để sản phẩm ngày càng hoàn thiện hơn!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Đóng") }
            }
        )
    }
}

// --- CÁC COMPONENT PHỤ TRỢ ---

@Composable
private fun SettingSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun SettingDrawableCard(
    drawableResId: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = drawableResId),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary, // 🎨 Tương thích Dark/Light Mode
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PermissionDetailRow(
    title: String,
    description: String,
    isGranted: Boolean,
    onGrantClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))

        Box(
            contentAlignment = Alignment.CenterEnd,
            modifier = Modifier.width(105.dp)
        ) {
            if (isGranted) {
                Text(
                    text = "✓ Đã cấp",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF4CAF50),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                FilterChip(
                    selected = true,
                    onClick = onGrantClick,
                    label = {
                        Text(
                            text = "Cấp quyền",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                )
            }
        }
    }
}

@Composable
private fun GuideStepItem(
    stepNumber: String,
    title: String,
    //description: String,
    //imagePlaceholderText: String,
    imageResId: Int = 0,
    imageResId2: Int = 0
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stepNumber,
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
//        Text(
//            //text = description,
//            style = MaterialTheme.typography.bodySmall,
//            color = MaterialTheme.colorScheme.onSurfaceVariant
//        )
        Spacer(modifier = Modifier.height(8.dp))

        if (imageResId != 0 && imageResId2 != 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = imageResId),
                    contentDescription = title,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .weight(1f)
                        .wrapContentHeight()
                        .clip(RoundedCornerShape(8.dp))
                )
                Image(
                    painter = painterResource(id = imageResId2),
                    contentDescription = title,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .weight(1f)
                        .wrapContentHeight()
                        .clip(RoundedCornerShape(8.dp))
                )
            }
        } else if (imageResId != 0) {
            // 🟢 NẾU CHỈ CÓ 1 ẢNH (BƯỚC 2): Phóng to mở rộng tối đa bề ngang Dialog, chiều dài cuộn để xem
            Image(
                painter = painterResource(id = imageResId),
                contentDescription = title,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .clip(RoundedCornerShape(10.dp))
            )
        }
    }
}