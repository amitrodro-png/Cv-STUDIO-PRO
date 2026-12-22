package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.studio.CvStudioScreen
import com.example.ui.studio.CvStudioViewModel
import com.example.ui.theme.CvStudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: CvStudioViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            CvStudioTheme(uiThemeMode = state.uiThemeMode) {
                CvStudioScreen(vm = vm)
            }
        }
    }
}
