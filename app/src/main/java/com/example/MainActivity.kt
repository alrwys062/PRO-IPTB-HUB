package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.model.ToolId
import com.example.ui.ProIptvViewModel
import com.example.ui.ToastEvent
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ToolWorkspaceScreen
import com.example.ui.theme.GlassCardElevated
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ProIptvHubTheme
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay

const val ROUTE_HOME = "home"
const val ROUTE_HISTORY = "history"
const val ROUTE_TOOL = "tool/{toolKey}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            ProIptvHubTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ProIptvHubApp()
                }
            }
        }
    }
}

@Composable
fun ProIptvHubApp(viewModel: ProIptvViewModel = viewModel()) {
    val navController = rememberNavController()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val simulationMode by viewModel.simulationMode.collectAsStateWithLifecycle()
    val allHistory by viewModel.allHistory.collectAsStateWithLifecycle()

    var activeToast by remember { mutableStateOf<ToastEvent?>(null) }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { event ->
            activeToast = event
        }
    }

    LaunchedEffect(activeToast) {
        if (activeToast != null) {
            delay(2600)
            activeToast = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = ROUTE_HOME
        ) {
            composable(ROUTE_HOME) {
                HomeScreen(
                    searchQuery = searchQuery,
                    simulationMode = simulationMode,
                    historyCount = allHistory.size,
                    onSearchChange = viewModel::setSearchQuery,
                    onToggleSimulation = viewModel::setSimulationMode,
                    onOpenTool = { toolId ->
                        navController.navigate("tool/${toolId.routeKey}")
                    },
                    onOpenHistory = {
                        navController.navigate(ROUTE_HISTORY)
                    },
                    onShowMessage = { msg -> viewModel.emitToast(msg, isError = true) }
                )
            }

            composable(
                route = ROUTE_TOOL,
                arguments = listOf(navArgument("toolKey") { type = NavType.StringType })
            ) { backStackEntry ->
                val toolId = ToolId.fromKey(backStackEntry.arguments?.getString("toolKey"))
                if (toolId != null) {
                    ToolWorkspaceScreen(
                        toolId = toolId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable(ROUTE_HISTORY) {
                HistoryScreen(
                    history = allHistory,
                    onBack = { navController.popBackStack() },
                    onClearAll = viewModel::clearAllHistory
                )
            }
        }

        // Floating Neon Toast Banner
        AnimatedVisibility(
            visible = activeToast != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            activeToast?.let { toast ->
                val borderColor = if (toast.isError) NeonCrimson else NeonEmerald
                Surface(
                    color = GlassCardElevated,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, borderColor),
                    shadowElevation = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (toast.isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = borderColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = toast.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}
