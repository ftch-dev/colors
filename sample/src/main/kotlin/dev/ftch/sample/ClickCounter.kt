package dev.ftch.sample

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment

@Composable
fun ClickCounter(clicks: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        BasicText("$clicks", style = Theme.Number)
        BasicText(if (clicks == 1) "click" else "clicks", style = Theme.Label)
    }
}
