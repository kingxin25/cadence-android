package com.cadence.subreminder

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.subreminder.ui.AppTab
import com.cadence.subreminder.ui.CadenceViewModel
import com.cadence.subreminder.ui.CalendarScreen
import com.cadence.subreminder.ui.InsightsScreen
import com.cadence.subreminder.ui.SubscriptionDetailSheet
import com.cadence.subreminder.ui.SubscriptionEditorSheet
import com.cadence.subreminder.ui.SubscriptionListScreen
import com.cadence.subreminder.ui.theme.CadenceTheme
import com.cadence.subreminder.ui.theme.LocalCadencePalette

class MainActivity : ComponentActivity() {

    private val viewModel: CadenceViewModel by viewModels()

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* User decision respected silently */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()

        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

            CadenceTheme(themeMode = themeMode) {
                val palette = LocalCadencePalette.current
                LaunchedEffect(palette.isDark) {
                    enableEdgeToEdge(
                        statusBarStyle = if (palette.isDark) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT
                            )
                        },
                        navigationBarStyle = if (palette.isDark) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT
                            )
                        }
                    )
                }

                CadenceRootScreen(
                    viewModel = viewModel,
                    onRequestBatteryUnrestricted = { requestIgnoreBatteryOptimizations() },
                    onOpenAppSettings = { openAppBatterySettings() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }

    @SuppressLint("BatteryLife")
    private fun requestIgnoreBatteryOptimizations() {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:$packageName")
        }
        runCatching { startActivity(intent) }
            .onFailure { openAppBatterySettings() }
    }

    private fun openAppBatterySettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
        }
        runCatching { startActivity(intent) }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun CadenceRootScreen(
    viewModel: CadenceViewModel,
    onRequestBatteryUnrestricted: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    val palette = LocalCadencePalette.current
    val subs by viewModel.subscriptions.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val sortMode by viewModel.sortMode.collectAsStateWithLifecycle()
    val isBatteryUnrestricted by viewModel.isBatteryUnrestricted.collectAsStateWithLifecycle()
    val selectedCalDate by viewModel.selectedCalDate.collectAsStateWithLifecycle()
    val detailSubId by viewModel.detailSubId.collectAsStateWithLifecycle()
    val editorVisible by viewModel.editorVisible.collectAsStateWithLifecycle()
    val editingEntity by viewModel.editingEntity.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        Scaffold(
            containerColor = palette.canvas,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 78.dp)
                )
            }
        ) { innerPadding ->
            when (selectedTab) {
                AppTab.LIST -> SubscriptionListScreen(
                    subs = subs,
                    sortMode = sortMode,
                    isBatteryUnrestricted = isBatteryUnrestricted,
                    onSelectSort = viewModel::selectSort,
                    onRequestBatteryUnrestricted = onRequestBatteryUnrestricted,
                    onOpenAppSettings = onOpenAppSettings,
                    onRefreshWidgets = viewModel::forceRefreshWidgets,
                    onToggleTheme = { viewModel.cycleThemeMode(palette.isDark) },
                    onAddClick = viewModel::openAddEditor,
                    onCardClick = { viewModel.openDetail(it.entity.id) },
                    onToggleManualRenew = viewModel::toggleManualRenew,
                    contentPadding = innerPadding
                )

                AppTab.CALENDAR -> CalendarScreen(
                    subs = subs,
                    selectedDate = selectedCalDate,
                    onSelectDate = viewModel::selectCalDate,
                    onCardClick = { viewModel.openDetail(it.entity.id) },
                    onToggleManualRenew = viewModel::toggleManualRenew,
                    contentPadding = innerPadding
                )

                AppTab.INSIGHTS -> InsightsScreen(
                    subs = subs,
                    onCardClick = { viewModel.openDetail(it.entity.id) },
                    contentPadding = innerPadding
                )
            }
        }

        // Floating Apple-Style Warm Paper Navigation Pill
        FloatingBottomNavBar(
            selectedTab = selectedTab,
            onSelectTab = viewModel::selectTab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        )

        // Subscription Detail Bottom Sheet
        val detailSub = detailSubId?.let { id -> subs.firstOrNull { it.entity.id == id } }
        if (detailSub != null) {
            SubscriptionDetailSheet(
                sub = detailSub,
                onDismiss = viewModel::closeDetail,
                onToggleManualRenew = { viewModel.toggleManualRenew(detailSub.entity.id) },
                onAdvanceCycle = { viewModel.advanceOneCycle(detailSub.entity.id) },
                onEdit = { viewModel.openEditEditor(detailSub.entity) },
                onDelete = { viewModel.deleteSubscription(detailSub.entity) }
            )
        }

        // Add / Edit Subscription Bottom Sheet
        if (editorVisible) {
            SubscriptionEditorSheet(
                editing = editingEntity,
                onDismiss = viewModel::closeEditor,
                onSave = viewModel::saveSubscription
            )
        }
    }
}

@Composable
private fun FloatingBottomNavBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadencePalette.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = palette.navSurface,
        border = BorderStroke(1.dp, palette.hairlineStrong),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NavTabItem(
                tab = AppTab.LIST,
                icon = Icons.Rounded.ViewAgenda,
                selected = selectedTab == AppTab.LIST,
                onClick = { onSelectTab(AppTab.LIST) },
                modifier = Modifier.weight(1f)
            )
            NavTabItem(
                tab = AppTab.CALENDAR,
                icon = Icons.Rounded.CalendarMonth,
                selected = selectedTab == AppTab.CALENDAR,
                onClick = { onSelectTab(AppTab.CALENDAR) },
                modifier = Modifier.weight(1f)
            )
            NavTabItem(
                tab = AppTab.INSIGHTS,
                icon = Icons.Rounded.DonutLarge,
                selected = selectedTab == AppTab.INSIGHTS,
                onClick = { onSelectTab(AppTab.INSIGHTS) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun NavTabItem(
    tab: AppTab,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCadencePalette.current
    val fg = if (selected) palette.accent else palette.inkTertiary
    val bg = if (selected) palette.accentSoft else Color.Transparent

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = tab.label,
            tint = fg,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = tab.label,
            color = fg,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
