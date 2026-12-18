package com.dotfield.dotcal.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Debug-only host used by device tests for full-screen overlay gesture behavior. */
class ModalOverlayGestureTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var backgroundTaps by remember { mutableIntStateOf(0) }
            Box(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = "Background taps $backgroundTaps",
                    modifier = Modifier.fillMaxSize().clickable { backgroundTaps++ },
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .modalOverlayModifier(Color.White),
                ) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items((0 until 30).toList()) { index ->
                            Text(text = "Overlay test item $index", modifier = Modifier.height(72.dp))
                        }
                    }
                    Text(
                        text = "Observed background taps $backgroundTaps",
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }
}
