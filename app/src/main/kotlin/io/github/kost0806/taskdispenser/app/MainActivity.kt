package io.github.kost0806.taskdispenser.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import io.github.kost0806.taskdispenser.app.ui.AppRoot
import io.github.kost0806.taskdispenser.app.ui.AppViewModel
import io.github.kost0806.taskdispenser.app.ui.theme.TdTheme
import io.github.kost0806.taskdispenser.app.widget.TdWidget
import io.github.kost0806.taskdispenser.app.widget.WidgetLink

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // 홈 화면 위젯에서 열었으면 그곳으로(뽑기 탭 / 미루기 메뉴 / 넣기 화면). 화면을 돌려 다시 만들 때는 이미 받았다.
        if (savedInstanceState == null) vm.openFromWidget(WidgetLink.from(intent))
        setContent {
            TdTheme { AppRoot(vm, this) }
        }
    }

    /** 앱을 떠날 때 홈 화면 위젯을 맞춘다(앱이 떠 있는 동안 피클 등이 바꾼 것까지). */
    override fun onStop() {
        super.onStop()
        TdWidget.refreshLater(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        vm.openFromWidget(WidgetLink.from(intent))
    }
}
