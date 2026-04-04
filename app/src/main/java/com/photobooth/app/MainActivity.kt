package com.photobooth.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.photobooth.app.ui.navigation.PhotoboothNavGraph
import com.photobooth.app.ui.theme.PhotoboothTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PhotoboothTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PhotoboothNavGraph()
                }
            }
        }
    }
}
