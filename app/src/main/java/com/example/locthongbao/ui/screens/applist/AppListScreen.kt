package com.example.locthongbao.ui.screens.applist

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.locthongbao.ui.components.buttons.EdgeDockedActionButton
import com.example.locthongbao.util.InstalledAppInfo
import com.example.locthongbao.util.getAppIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class AppNotificationConfig(
    val saveNotification: Boolean = true,
    val filterNotification: Boolean = true
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppListScreen(
    modifier: Modifier = Modifier,
    knownPackages: Set<String> = emptySet(),
    notificationCounts: Map<String, Int> = emptyMap(),
    appConfigs: Map<String, AppNotificationConfig> = emptyMap(),
    onToggleSave: (packageName: String, enabled: Boolean) -> Unit = { _, _ -> },
    onToggleFilter: (packageName: String, enabled: Boolean) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }

    var apps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    var isSearchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }




    LaunchedEffect(knownPackages, notificationCounts) {
        isLoading = true
        apps = loadNotificationCapableApps(
            context = context,
            knownPackagesFromDb = knownPackages
        )
        isLoading = false
    }

    // Tự động focus và hiện bàn phím khi mở ô tìm kiếm
    LaunchedEffect(isSearchOpen) {
        if (isSearchOpen) {
            delay(80L)
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        } else {
            keyboardController?.hide()
        }
    }

    // 2. Sắp xếp danh sách app tức thì trong RAM khi số lượng thông báo thay đổi (0ms, không reload)
    val sortedApps = remember(apps, notificationCounts) {
        apps.sortedWith(
            compareByDescending<InstalledAppInfo> { notificationCounts[it.packageName] ?: 0 }
                .thenBy { it.appName.lowercase() }
        )
    }

// 3. Kết hợp với ô tìm kiếm
    val trimmedQuery = searchQuery.trim()
    val filteredApps = remember(sortedApps, trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            sortedApps
        } else {
            val q = trimmedQuery.lowercase()
            sortedApps.filter { it.appName.lowercase().contains(q) }
        }
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        CenterAlignedTopAppBar(
            title = {
                Text(
                    text = "Ứng dụng",
                    fontWeight = FontWeight.SemiBold
                )
            }
        )

        // Ô tìm kiếm gọn kiểu basic, xuất hiện ngay trên đầu danh sách khi bấm nút Tìm kiếm
        AnimatedVisibility(visible = isSearchOpen) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Nhập tên ứng dụng...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            searchQuery = ""
                            isSearchOpen = false
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Đóng tìm kiếm",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                textStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .focusRequester(searchFocusRequester)
            )
        }

        // Tiêu đề 2 cột có khoảng cách thoáng hơn
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Ứng dụng",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Lưu thông báo",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = Modifier.width(84.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Lọc thông báo",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = Modifier.width(84.dp)
            )
        }

        HorizontalDivider(
            thickness = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                filteredApps.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (trimmedQuery.isNotEmpty()) {
                            Text(
                                text = "Tìm : $trimmedQuery",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                        Text(
                            text = if (trimmedQuery.isEmpty()) {
                                "Không có ứng dụng nào phù hợp"
                            } else {
                                "Không tìm thấy ứng dụng nào"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = 4.dp,
                            bottom = 96.dp
                        )
                    ) {
                        if (trimmedQuery.isNotEmpty()) {
                            item(key = "search_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Tìm kiếm : $trimmedQuery",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${filteredApps.size} kết quả",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                HorizontalDivider(
                                    thickness = 0.6.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                            }
                        }

                        itemsIndexed(
                            items = filteredApps,
                            key = { _, item -> item.packageName }
                        ) { index, app ->
                            val config = appConfigs[app.packageName] ?: AppNotificationConfig()
                            val count = notificationCounts[app.packageName] ?: 0

                            AndroidStyleAppRow(
                                app = app,
                                notiCount = count,
                                saveEnabled = config.saveNotification,
                                filterEnabled = config.filterNotification,
                                onSaveChange = { enabled ->
                                    onToggleSave(app.packageName, enabled)
                                },
                                onFilterChange = { enabled ->
                                    onToggleFilter(app.packageName, enabled)
                                }
                            )

                            if (index < filteredApps.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.6.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.padding(start = 56.dp, end = 16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Nút Tìm kiếm đồng bộ góc dưới bên phải
            EdgeDockedActionButton(
                textColor = Color.Black,
                onClick = {
                    if (isSearchOpen && searchQuery.isNotEmpty()) {
                        searchQuery = ""
                    }
                    isSearchOpen = !isSearchOpen
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
//                    Icon(
//                        imageVector = Icons.Rounded.Search,
//                        contentDescription = "Tìm kiếm",
//                        tint = Color.Black,
//                        modifier = Modifier.size(18.dp)
//                    )
                    Text(
                        text = "Tìm kiếm",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun AndroidStyleAppRow(
    app: InstalledAppInfo,
    notiCount: Int,
    saveEnabled: Boolean,
    filterEnabled: Boolean,
    onSaveChange: (Boolean) -> Unit,
    onFilterChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val iconBitmap = remember(app.packageName) {
        getAppIcon(app.packageName, context.packageManager)
    }


    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 12.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = app.appName,
                modifier = Modifier.size(28.dp)
            )
        } else {
            Surface(
                modifier = Modifier.size(28.dp),
                shape = RoundedCornerShape(7.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = app.appName.take(1).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Text(
                text = app.appName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (notiCount > 0) {
                Text(
                    text = "$notiCount thông báo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Cột Lưu thông báo
        Box(
            modifier = Modifier.width(84.dp),
            contentAlignment = Alignment.Center
        ) {
            SystemLikeSwitch(
                checked = saveEnabled,
                onCheckedChange = onSaveChange
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Cột Lọc thông báo
        Box(
            modifier = Modifier.width(84.dp),
            contentAlignment = Alignment.Center
        ) {
            SystemLikeSwitch(
                checked = filterEnabled,
                onCheckedChange = onFilterChange
            )
        }
    }
}

@Composable
private fun SystemLikeSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        thumbContent = {
            Icon(
                imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize)
            )
        },
        modifier = Modifier.scale(0.65f)
    )
}

private suspend fun loadNotificationCapableApps(
    context: Context,
    knownPackagesFromDb: Set<String>
): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val myPackage = context.packageName

    // 1. Truy vấn quyền của TẤT CẢ package trong 1 nốt nhạc (1 cuộc gọi duy nhất thay vì lặp qua 150+ app)
    val allPackages = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        }
    }.getOrDefault(emptyList())

    val pkgPermMap = allPackages.associate { pkgInfo ->
        val perms = pkgInfo.requestedPermissions.orEmpty()
        val hasPost = perms.contains(Manifest.permission.POST_NOTIFICATIONS)
        val granted = if (!hasPost) true else {
            pm.checkPermission(Manifest.permission.POST_NOTIFICATIONS, pkgInfo.packageName) == PackageManager.PERMISSION_GRANTED
        }
        pkgInfo.packageName to granted
    }

    // 2. Lấy danh sách các app có biểu tượng Launcher
    val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }

    val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(mainIntent, 0)
    }

    val candidates = linkedMapOf<String, InstalledAppInfo>()

    for (info in resolveInfos) {
        val pkg = info.activityInfo?.packageName ?: continue
        if (pkg == myPackage || candidates.containsKey(pkg)) continue
        if (pkgPermMap[pkg] != false) {
            val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
            candidates[pkg] = InstalledAppInfo(packageName = pkg, appName = label)
        }
    }

    // 3. Thêm các app đã từng gửi thông báo có trong DB
    for (pkg in knownPackagesFromDb) {
        if (pkg == myPackage || candidates.containsKey(pkg)) continue
        runCatching {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(pkg, 0)
            }
            val label = pm.getApplicationLabel(appInfo).toString().trim().ifEmpty { pkg }
            candidates[pkg] = InstalledAppInfo(packageName = pkg, appName = label)
        }
    }

    candidates.values.toList()
}
private fun hasNotificationCapability(pm: PackageManager, packageName: String): Boolean {
    return runCatching {
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(
                packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
        }
        val requestedPerms = pkgInfo.requestedPermissions.orEmpty()
        val declaresPostNotif = requestedPerms.contains(Manifest.permission.POST_NOTIFICATIONS)
        if (!declaresPostNotif) {
            true
        } else {
            pm.checkPermission(Manifest.permission.POST_NOTIFICATIONS, packageName) ==
                    PackageManager.PERMISSION_GRANTED
        }
    }.getOrDefault(true)
}