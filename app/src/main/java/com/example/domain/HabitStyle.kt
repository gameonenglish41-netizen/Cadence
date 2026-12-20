package com.example.domain

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCerulean
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentIndigo
import com.example.ui.theme.AccentPlum
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentTeal

data class HabitIconOption(val key: String, val label: String, val icon: ImageVector)
data class HabitColorOption(val key: String, val label: String, val color: Color)

object HabitStyleRegistry {
    val icons: List<HabitIconOption> = listOf(
        HabitIconOption("leaf", "Mindful", Icons.Rounded.LocalFlorist),
        HabitIconOption("sun", "Morning", Icons.Rounded.WbSunny),
        HabitIconOption("book", "Read", Icons.Rounded.Book),
        HabitIconOption("fitness", "Workout", Icons.Rounded.FitnessCenter),
        HabitIconOption("run", "Run", Icons.Rounded.DirectionsRun),
        HabitIconOption("meditate", "Meditate", Icons.Rounded.SelfImprovement),
        HabitIconOption("water", "Hydrate", Icons.Rounded.WaterDrop),
        HabitIconOption("journal", "Journal", Icons.Rounded.EditNote),
        HabitIconOption("code", "Focus", Icons.Rounded.Code),
        HabitIconOption("sleep", "Sleep", Icons.Rounded.NightsStay),
        HabitIconOption("music", "Music", Icons.Rounded.MusicNote),
        HabitIconOption("heart", "Health", Icons.Rounded.Favorite),
        HabitIconOption("spark", "Create", Icons.Rounded.AutoAwesome)
    )

    val colors: List<HabitColorOption> = listOf(
        HabitColorOption("emerald", "Emerald", AccentEmerald),
        HabitColorOption("cerulean", "Cerulean", AccentCerulean),
        HabitColorOption("amber", "Amber", AccentAmber),
        HabitColorOption("coral", "Coral", AccentCoral),
        HabitColorOption("indigo", "Indigo", AccentIndigo),
        HabitColorOption("plum", "Plum", AccentPlum),
        HabitColorOption("teal", "Teal", AccentTeal),
        HabitColorOption("rose", "Rose", AccentRose)
    )

    fun iconFor(key: String): ImageVector =
        icons.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.LocalFlorist

    fun colorFor(key: String): Color =
        colors.firstOrNull { it.key == key }?.color ?: AccentEmerald
}
