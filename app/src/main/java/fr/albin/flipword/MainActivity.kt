package fr.albin.flipword

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import fr.albin.flipword.ui.AppViewModel
import fr.albin.flipword.ui.FlipwordRoot

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { FlipwordRoot(vm) }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshDay()
    }
}
