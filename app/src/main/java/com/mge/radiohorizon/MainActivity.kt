package com.mge.radiohorizon

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.rememberNavController
import com.mge.radiohorizon.data.local.SettingsManager
import com.mge.radiohorizon.ui.navigation.RadioHorizonNavGraph
import com.mge.radiohorizon.ui.theme.RadioHorizonTheme
import com.mge.radiohorizon.ui.viewmodel.RadioViewModel

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Request notification permission for Android 13+
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val permission = android.Manifest.permission.POST_NOTIFICATIONS
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, permission) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this, arrayOf(permission), 1)
            }
        }

        // Manual DI
        val settingsManager = SettingsManager(this)
        val database = com.mge.radiohorizon.data.local.AppDatabase.getDatabase(this)
        val stationDao = database.stationDao()
        val historyDao = database.historyDao()
        val factory = com.mge.radiohorizon.ui.viewmodel.RadioViewModel.Factory(this.applicationContext, settingsManager, stationDao, historyDao)
        val viewModel = ViewModelProvider(this, factory)[com.mge.radiohorizon.ui.viewmodel.RadioViewModel::class.java]

        setContent {
            RadioHorizonTheme {
                val navController = rememberNavController()

                Box(modifier = Modifier.fillMaxSize()) {
                    RadioHorizonNavGraph(
                        navController = navController,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}