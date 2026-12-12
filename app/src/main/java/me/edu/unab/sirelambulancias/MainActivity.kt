package me.edu.unab.sirelambulancias

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import me.edu.unab.sirelambulancias.ui.navigation.CrueNavHost
import me.edu.unab.sirelambulancias.ui.theme.SirelAmbulanciasTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SirelAmbulanciasTheme {
                CrueNavHost()
            }
        }
    }
}
