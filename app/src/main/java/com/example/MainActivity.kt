package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.theme.SullamTheme
import com.example.core.designsystem.theme.ThemePalettes
import com.example.feature.main.MainViewModel
import com.example.feature.quran.QuranViewModel
import com.example.ui.SullamApp

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory((application as SullamApplication).container)
    }

    private val quranViewModel: QuranViewModel by viewModels {
        QuranViewModel.Factory((application as SullamApplication).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            val palette = ThemePalettes.byId(preferences.themeId)

            SullamTheme(
                palette = palette,
                quranFontScale = preferences.quranFontScale,
            ) {
                SullamApp(
                    viewModel = viewModel,
                    quranViewModel = quranViewModel,
                )
            }
        }
    }
}
