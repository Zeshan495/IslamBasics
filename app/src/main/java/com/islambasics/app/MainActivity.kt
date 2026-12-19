package com.islambasics.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.islambasics.app.core.AppFonts
import com.islambasics.app.core.ContentRepository
import com.islambasics.app.core.LocalReciter
import com.islambasics.app.core.Reciter
import com.islambasics.app.ui.IslamBasicsApp

class MainActivity : ComponentActivity() {

    private lateinit var reciter: Reciter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AppFonts.load(this)
        ContentRepository.load(this)
        reciter = Reciter(this)
        setContent {
            CompositionLocalProvider(LocalReciter provides reciter) {
                IslamBasicsApp()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (::reciter.isInitialized) reciter.stop()
    }

    override fun onDestroy() {
        if (::reciter.isInitialized) reciter.shutdown()
        super.onDestroy()
    }
}
