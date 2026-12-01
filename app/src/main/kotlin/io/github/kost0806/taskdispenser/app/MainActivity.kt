package io.github.kost0806.taskdispenser.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.kost0806.taskdispenser.app.ui.AppRoot
import io.github.kost0806.taskdispenser.app.ui.theme.TaskDispenserTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TaskDispenserTheme {
                AppRoot()
            }
        }
    }
}
