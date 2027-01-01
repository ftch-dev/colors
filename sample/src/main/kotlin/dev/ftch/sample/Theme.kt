package dev.ftch.sample

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Theme {
    val Background = Color.Black
    val Text = Color(0xFFEDEDED)

    val Number = TextStyle(Text, fontSize = 64.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
    val Label = TextStyle(Color(0xFFA1A1A1), fontSize = 15.sp)
}
