package com.lumivo.themes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.lumivo.themes.ui.store.StoreApp
import com.lumivo.themes.ui.store.StoreTheme
import kotlinx.coroutines.flow.MutableStateFlow

/** The theme store: browse, customize, download and apply themes. */
class MainActivity : ComponentActivity() {

    private val resumeTick = MutableStateFlow(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StoreTheme {
                StoreApp(resumeTick)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick.value = resumeTick.value + 1
    }
}
