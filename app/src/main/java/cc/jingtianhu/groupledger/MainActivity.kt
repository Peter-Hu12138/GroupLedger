package cc.jingtianhu.groupledger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import cc.jingtianhu.groupledger.navigation.MainScreen
import cc.jingtianhu.groupledger.ui.theme.GroupLedgerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GroupLedgerTheme {
                MainScreen()
            }
        }
    }
}
