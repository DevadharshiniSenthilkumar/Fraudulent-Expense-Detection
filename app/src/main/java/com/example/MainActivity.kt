package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.AuditViewModel
import com.example.ui.screens.BlueprintScreen
import com.example.ui.screens.ClaimDetailScreen
import com.example.ui.screens.MonitorScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.ScorerScreen
import com.example.ui.theme.AuditGuardTheme

const val ROUTE_QUEUE = "queue"
const val ROUTE_SCORER = "scorer"
const val ROUTE_MONITOR = "monitor"
const val ROUTE_BLUEPRINT = "blueprint"
const val ROUTE_CLAIM_DETAIL = "claim_detail/{claimId}"

data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AuditGuardTheme {
                AuditGuardApp()
            }
        }
    }
}

@Composable
fun AuditGuardApp(viewModel: AuditViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filteredClaims by viewModel.filteredClaims.collectAsStateWithLifecycle()
    val allClaims by viewModel.allClaims.collectAsStateWithLifecycle()
    val metrics by viewModel.queueMetrics.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val deliverables by viewModel.deliverables.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(uiState.bannerMessage) {
        val msg = uiState.bannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val destinations = remember {
        listOf(
            TopLevelDestination(
                route = ROUTE_QUEUE,
                labelRes = R.string.nav_queue,
                selectedIcon = Icons.AutoMirrored.Filled.FactCheck,
                unselectedIcon = Icons.AutoMirrored.Outlined.FactCheck,
                testTag = "nav_queue"
            ),
            TopLevelDestination(
                route = ROUTE_SCORER,
                labelRes = R.string.nav_scorer,
                selectedIcon = Icons.Filled.Bolt,
                unselectedIcon = Icons.Outlined.Bolt,
                testTag = "nav_scorer"
            ),
            TopLevelDestination(
                route = ROUTE_MONITOR,
                labelRes = R.string.nav_monitor,
                selectedIcon = Icons.Filled.Analytics,
                unselectedIcon = Icons.Outlined.Analytics,
                testTag = "nav_monitor"
            ),
            TopLevelDestination(
                route = ROUTE_BLUEPRINT,
                labelRes = R.string.nav_blueprint,
                selectedIcon = Icons.Filled.Architecture,
                unselectedIcon = Icons.Outlined.Architecture,
                testTag = "nav_blueprint"
            )
        )
    }

    val showTopLevelChrome = currentRoute in destinations.map { it.route }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showTopLevelChrome && !useNavigationRail) {
                    NavigationBar {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelChrome && useNavigationRail) {
                    NavigationRail {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_QUEUE
                    ) {
                        composable(ROUTE_QUEUE) {
                            QueueScreen(
                                uiState = uiState,
                                claims = filteredClaims,
                                metrics = metrics,
                                onRoleSelected = viewModel::setRole,
                                onFilterSelected = viewModel::setQueueFilter,
                                onSearchChanged = viewModel::setSearchQuery,
                                onGenerateBatch = viewModel::generateSyntheticBatch,
                                onClaimClick = { claimId ->
                                    navController.navigate("claim_detail/$claimId")
                                }
                            )
                        }

                        composable(ROUTE_SCORER) {
                            ScorerScreen(
                                uiState = uiState,
                                onUpdateDraft = viewModel::updateLiveDraft,
                                onLoadPreset = viewModel::loadPresetScenario,
                                onScoreAndIngest = viewModel::scoreAndIngestLiveClaim,
                                onApplyWeights = viewModel::updateFusionWeights
                            )
                        }

                        composable(ROUTE_MONITOR) {
                            MonitorScreen(
                                uiState = uiState,
                                claims = allClaims,
                                metrics = metrics,
                                auditLogs = auditLogs,
                                onSimulateDrift = viewModel::simulateDriftSpike,
                                onTriggerRetrain = viewModel::triggerContinuousRetrain
                            )
                        }

                        composable(ROUTE_BLUEPRINT) {
                            BlueprintScreen(
                                uiState = uiState,
                                deliverables = deliverables,
                                onPhaseSelected = viewModel::setBlueprintPhase,
                                onQueryChanged = viewModel::setBlueprintQuery,
                                onToggleDeliverable = viewModel::toggleDeliverable,
                                onCopiedArtifact = { title ->
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Copied $title to clipboard")
                                    }
                                }
                            )
                        }

                        composable(
                            route = ROUTE_CLAIM_DETAIL,
                            arguments = listOf(navArgument("claimId") { type = NavType.StringType })
                        ) { entry ->
                            val claimId = entry.arguments?.getString("claimId").orEmpty()
                            val claim by viewModel.observeClaim(claimId)
                                .collectAsStateWithLifecycle(initialValue = null)
                            ClaimDetailScreen(
                                claim = claim,
                                weights = uiState.weights,
                                onBack = { navController.popBackStack() },
                                onSubmitVerdict = viewModel::submitVerdict
                            )
                        }
                    }
                }
            }
        }
    }
}
