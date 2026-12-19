package com.example.androidsubbotin2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import com.example.androidsubbotin2.ui.theme.AndroidSubbotin2Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val todos = ViewModelProvider(this, (application as App).graph.todosFactory)[TodosStore::class.java]
        setContent {
            AndroidSubbotin2Theme { TodoNavigation(todos) }
        }
    }
}
