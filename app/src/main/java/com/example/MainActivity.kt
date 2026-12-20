package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppDatabase
import com.example.data.HabitEntity
import com.example.data.HabitRepository
import com.example.data.WaterPreferences
import com.example.notifications.WaterNotificationHelper
import com.example.ui.CadenceViewModel
import com.example.ui.components.HabitEditorSheet
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.WaterScreen
import com.example.ui.theme.CadenceTheme

enum class CadenceTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    TODAY(R.string.nav_today, Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle, "nav_today"),
    WATER(R.string.nav_water, Icons.Rounded.WaterDrop, Icons.Outlined.WaterDrop, "nav_water"),
    INSIGHTS(R.string.nav_insights, Icons.Rounded.Insights, Icons.Outlined.Insights, "nav_insights")
}

class MainActivity : ComponentActivity() {
    private var requestedTab by mutableStateOf<CadenceTab?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WaterNotificationHelper.ensureChannel(applicationContext)
        val initialTab = if (intent?.getStringExtra("open_tab") == "water") {
            CadenceTab.WATER
        } else {
            CadenceTab.TODAY
        }
        setContent {
            CadenceTheme {
                CadenceApp(
                    initialTab = initialTab,
                    requestedTab = requestedTab,
                    onConsumeRequestedTab = { requestedTab = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getStringExtra("open_tab") == "water") {
            requestedTab = CadenceTab.WATER
        }
    }
}

@Composable
fun CadenceApp(
    initialTab: CadenceTab = CadenceTab.TODAY,
    requestedTab: CadenceTab? = null,
    onConsumeRequestedTab: () -> Unit = {}
) {
    val context = LocalContext.current
    val viewModel: CadenceViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = AppDatabase.getInstance(app)
                val repo = HabitRepository(db.habitDao(), db.waterDao())
                val prefs = WaterPreferences(app)
                CadenceViewModel(repo, prefs)
            }
        }
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableStateOf(initialTab) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }

    androidx.compose.runtime.LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            activeTab = requestedTab
            onConsumeRequestedTab()
        }
    }

    BackHandler(enabled = activeTab != CadenceTab.TODAY) {
        activeTab = CadenceTab.TODAY
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        CadenceTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (activeTab == CadenceTab.TODAY || activeTab == CadenceTab.INSIGHTS) {
                    FloatingActionButton(
                        onClick = {
                            editingHabit = null
                            showEditorSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("add_habit_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.content_desc_add_habit)
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        CadenceTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier.widthIn(max = 680.dp)
                    when (activeTab) {
                        CadenceTab.TODAY -> TodayScreen(
                            state = state,
                            onSelectDay = viewModel::selectDay,
                            onToggleHabit = viewModel::toggleHabit,
                            onAdjustHabitCount = viewModel::adjustHabitCount,
                            onEditHabit = { habit ->
                                editingHabit = habit
                                showEditorSheet = true
                            },
                            onAddHabit = {
                                editingHabit = null
                                showEditorSheet = true
                            },
                            onAddStarterHabits = viewModel::addStarterHabits,
                            onQuickLogWater = viewModel::logWater,
                            onOpenWaterTab = { activeTab = CadenceTab.WATER },
                            modifier = contentModifier
                        )

                        CadenceTab.WATER -> WaterScreen(
                            state = state,
                            onLogWater = viewModel::logWater,
                            onUndoLast = viewModel::undoLastWater,
                            onDeleteLog = viewModel::deleteWaterLog,
                            onUpdateGoal = viewModel::updateWaterGoal,
                            onUpdateIncludeInHeatmap = viewModel::updateIncludeWaterInHeatmap,
                            onUpdateReminders = { enabled, interval, startH, endH ->
                                viewModel.updateReminders(context, enabled, interval, startH, endH)
                            },
                            onSendTestNotification = {
                                viewModel.sendTestWaterNotification(context)
                            },
                            modifier = contentModifier
                        )

                        CadenceTab.INSIGHTS -> InsightsScreen(
                            state = state,
                            onJumpToDay = { day ->
                                viewModel.selectDay(day)
                                activeTab = CadenceTab.TODAY
                            },
                            onEditHabit = { habit ->
                                editingHabit = habit
                                showEditorSheet = true
                            },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        HabitEditorSheet(
            editingHabit = editingHabit,
            onDismiss = { showEditorSheet = false },
            onSave = viewModel::saveHabit,
            onDelete = viewModel::deleteHabit
        )
    }
}
