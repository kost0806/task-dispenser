package io.github.kost0806.taskdispenser.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import io.github.kost0806.taskdispenser.app.ui.AppRoot
import io.github.kost0806.taskdispenser.app.ui.AppViewModel
import io.github.kost0806.taskdispenser.app.ui.theme.TdTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TdTheme { AppRoot(vm, this) }
        }
    }
}
