package com.cadence.subreminder.ui

import android.app.Application
import android.content.Context
import android.os.PowerManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.subreminder.data.CadenceFormat
import com.cadence.subreminder.data.EnrichedSubscription
import com.cadence.subreminder.data.SubscriptionEntity
import com.cadence.subreminder.data.SubscriptionRepository
import com.cadence.subreminder.ui.theme.ThemeMode
import com.cadence.subreminder.widget.WidgetRefreshHelper
import com.cadence.subreminder.widget.WidgetSelfHealReceiver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class AppTab(val label: String) {
    LIST("订阅"),
    CALENDAR("日历"),
    INSIGHTS("洞察")
}

enum class SortMode(val label: String) {
    SOON("即将到期"),
    PRICE("金额优先"),
    CATEGORY("分类")
}

class CadenceViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SubscriptionRepository(application)

    val subscriptions: StateFlow<List<EnrichedSubscription>> = repository.observeEnriched()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedTab = MutableStateFlow(AppTab.LIST)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _sortMode = MutableStateFlow(SortMode.SOON)
    val sortMode: StateFlow<SortMode> = _sortMode.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _selectedCalDate = MutableStateFlow(LocalDate.now())
    val selectedCalDate: StateFlow<LocalDate> = _selectedCalDate.asStateFlow()

    private val _detailSubId = MutableStateFlow<Long?>(null)
    val detailSubId: StateFlow<Long?> = _detailSubId.asStateFlow()

    private val _editorVisible = MutableStateFlow(false)
    val editorVisible: StateFlow<Boolean> = _editorVisible.asStateFlow()

    private val _editingEntity = MutableStateFlow<SubscriptionEntity?>(null)
    val editingEntity: StateFlow<SubscriptionEntity?> = _editingEntity.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isBatteryUnrestricted = MutableStateFlow(checkBatteryUnrestricted(application))
    val isBatteryUnrestricted: StateFlow<Boolean> = _isBatteryUnrestricted.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    private fun checkBatteryUnrestricted(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun onAppResumed() {
        val app = getApplication<Application>()
        val prev = _isBatteryUnrestricted.value
        val now = checkBatteryUnrestricted(app)
        _isBatteryUnrestricted.value = now
        WidgetSelfHealReceiver.scheduleNextSync(app)
        viewModelScope.launch {
            runCatching { WidgetRefreshHelper.updateAll(app) }
            if (!prev && now) {
                _toastMessage.value = "✓ 已开启「电池不受限制」，小组件已同步刷新"
            }
        }
    }

    fun forceRefreshWidgets() {
        val app = getApplication<Application>()
        WidgetSelfHealReceiver.scheduleNextSync(app)
        viewModelScope.launch {
            runCatching { WidgetRefreshHelper.updateAll(app) }
            _toastMessage.value = "已同步刷新全部桌面小组件"
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun selectSort(mode: SortMode) {
        _sortMode.value = mode
    }

    fun cycleThemeMode(currentlyDark: Boolean) {
        _themeMode.value = if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
    }

    fun selectCalDate(date: LocalDate) {
        _selectedCalDate.value = date
    }

    fun openDetail(subId: Long) {
        _detailSubId.value = subId
    }

    fun closeDetail() {
        _detailSubId.value = null
    }

    fun openAddEditor() {
        _detailSubId.value = null
        _editingEntity.value = null
        _editorVisible.value = true
    }

    fun openEditEditor(entity: SubscriptionEntity) {
        _detailSubId.value = null
        _editingEntity.value = entity
        _editorVisible.value = true
    }

    fun closeEditor() {
        _editorVisible.value = false
        _editingEntity.value = null
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun saveSubscription(entity: SubscriptionEntity) {
        viewModelScope.launch {
            val isNew = entity.id == 0L
            repository.upsert(entity)
            closeEditor()
            _toastMessage.value = if (isNew) {
                "已添加「${entity.name}」，桌面小组件已同步"
            } else {
                "已更新「${entity.name}」，桌面小组件已同步"
            }
        }
    }

    fun deleteSubscription(entity: SubscriptionEntity) {
        viewModelScope.launch {
            repository.delete(entity)
            closeDetail()
            _toastMessage.value = "已移除「${entity.name}」"
        }
    }

    fun toggleManualRenew(subId: Long) {
        viewModelScope.launch {
            val updated = repository.toggleManualRenew(subId) ?: return@launch
            _toastMessage.value = if (updated.manualRenewed) {
                "「${updated.name}」已标记为已续费，小组件已同步"
            } else {
                "已恢复「${updated.name}」为待续费状态"
            }
        }
    }

    fun advanceOneCycle(subId: Long) {
        viewModelScope.launch {
            val updated = repository.advanceOneCycle(subId) ?: return@launch
            closeDetail()
            val date = runCatching { LocalDate.parse(updated.dueDateIso) }.getOrNull()
            val dateText = date?.let { CadenceFormat.formatMonthDay(it) } ?: updated.dueDateIso
            _toastMessage.value = "「${updated.name}」已顺延至 $dateText"
        }
    }
}
