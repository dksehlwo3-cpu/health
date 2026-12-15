package com.sanggi.shealth

import android.Manifest
import android.content.Intent
import android.view.WindowManager
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.mutableStateOf
import com.sanggi.shealth.service.WorkoutService
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalDining
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sanggi.shealth.ui.screens.BodyAndSettingsScreen
import com.sanggi.shealth.ui.screens.HomeScreen
import com.sanggi.shealth.ui.screens.ProteinScreen
import com.sanggi.shealth.ui.screens.WorkoutScreen
import com.sanggi.shealth.ui.theme.AccentCyan
import com.sanggi.shealth.ui.theme.BgDeep
import com.sanggi.shealth.ui.theme.CardDark
import com.sanggi.shealth.ui.theme.SanggiHealthTheme
import com.sanggi.shealth.ui.theme.TextMuted
import com.sanggi.shealth.ui.theme.TextPrimary

class MainActivity : ComponentActivity() {

    private val openWorkoutRequest = mutableStateOf(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_WORKOUT, false)) openWorkoutRequest.value = true
    }

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WorkoutService.ensureChannels(this)
        if (intent?.getBooleanExtra(EXTRA_OPEN_WORKOUT, false) == true) openWorkoutRequest.value = true

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            SanggiHealthTheme {
                val vm: MainViewModel = viewModel()
                val snackbarHostState = remember { SnackbarHostState() }

                val keepOn = vm.currentPlan != null && vm.appData.profile.keepScreenOn
                LaunchedEffect(keepOn) {
                    if (keepOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }

                val openReq = openWorkoutRequest.value
                LaunchedEffect(openReq) {
                    if (openReq) {
                        if (vm.currentPlan != null) vm.selectedTab = 1
                        openWorkoutRequest.value = false
                    }
                }

                val msg = vm.statusMessage
                LaunchedEffect(msg) {
                    if (msg != null) {
                        snackbarHostState.showSnackbar(
                            message = msg,
                            withDismissAction = true,
                            duration = if (msg.contains("\n")) SnackbarDuration.Long else SnackbarDuration.Short
                        )
                        vm.statusMessage = null
                    }
                }

                val tabs = listOf(
                    "홈" to Icons.Rounded.Home,
                    (if (vm.currentPlan != null) "운동 중" else "운동") to Icons.Rounded.FitnessCenter,
                    "단백질" to Icons.Rounded.LocalDining,
                    "설정·측정" to Icons.Rounded.Tune
                )

                Scaffold(
                    containerColor = BgDeep,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar(containerColor = CardDark) {
                            tabs.forEachIndexed { idx, (title, icon) ->
                                NavigationBarItem(
                                    selected = vm.selectedTab == idx,
                                    onClick = { vm.selectedTab = idx },
                                    icon = { Icon(icon, contentDescription = title) },
                                    label = { Text(title, fontSize = 11.sp) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AccentCyan,
                                        selectedTextColor = AccentCyan,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted,
                                        indicatorColor = AccentCyan.copy(alpha = 0.14f)
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (vm.selectedTab) {
                            0 -> HomeScreen(vm)
                            1 -> WorkoutScreen(vm)
                            2 -> ProteinScreen(vm)
                            else -> BodyAndSettingsScreen(vm)
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_WORKOUT = "open_workout"
    }
}
