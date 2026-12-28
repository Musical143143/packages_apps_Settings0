/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.homepage

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.util.Calendar

/** Time-of-day greetings for the customizable homepage header. */
internal object HomepageGreetings {

    private val morning = listOf(
        "Good morning ☀️", "Rise and shine 🌅", "Morning, sunshine 🌞", "Top of the morning 🍵",
        "Hello, early bird 🐦", "Fresh start today 🌱", "Have a bright morning ✨",
        "Good morning, let's go 🚀", "Coffee time, friend ☕", "A new day begins 🌄",
        "Sunny start ahead 🌤️", "Morning vibes only 🌼", "Wakey wakey 🥐",
        "Hope your morning is great 🌷", "Good morning, champ 💪", "Dawn of a good day 🌅",
        "Stretch and smile 🧘", "Morning glow 🌞", "Breakfast is ready 🍳",
        "Start strong today 🏃", "Warm morning wishes 🌻", "Lovely morning 🌸",
        "Good morning, star ⭐", "Shine bright this morning 💫", "Make today count 📅",
    )

    private val afternoon = listOf(
        "Good afternoon ☀️", "Hope your day is going well 🌤️", "Afternoon, superstar 🌟",
        "Lunch break vibes 🥗", "Keep up the great work 💼", "Halfway through the day ⏳",
        "Sunny afternoon 🌞", "Afternoon energy boost ⚡", "Hope lunch was tasty 🍱",
        "Stay hydrated, friend 💧", "Afternoon, go get it 🎯", "Good afternoon, champ 🏆",
        "Smooth afternoon ahead 🌊", "Take a short break 🪴", "You're doing great 👏",
        "Afternoon focus mode 🧠", "Chill afternoon 🍃", "Keep the momentum 🚴",
        "Mid-day magic ✨", "Hope your day is bright 🌈", "Afternoon smiles 😊",
        "Good afternoon, legend 🦸", "Sip some tea 🫖", "Brilliant afternoon 💡",
        "Keep shining 🌻",
    )

    private val evening = listOf(
        "Good evening 🌇", "Evening, friend 🌆", "Hope your day was great 🌙",
        "Golden hour vibes 🌅", "Relax, you earned it 🛋️", "Time to unwind 🧘",
        "Good evening, champ 🏅", "Dinner time 🍝", "Sunset smiles 🌄",
        "Evening calm 🕯️", "Well done today 👏", "Cozy evening ahead 🧣",
        "Enjoy your evening 🎶", "Slow down and breathe 🌿", "Evening, star ⭐",
        "Hope your evening is lovely 💛", "Time to relax 🛀", "Evening peace ☮️",
        "Night is coming 🌃", "Good evening, legend 🦉", "Warm evening wishes 🍂",
        "Sunset glow 🌅", "Put your feet up 🦶", "Great job today 🎉",
        "Evening, sunshine 🌻",
    )

    private val night = listOf(
        "Good night 🌙", "Late night vibes 🌌", "Sweet dreams 💤",
        "Burning the midnight oil 🕯️", "Night owl mode 🦉", "Rest well tonight 🛏️",
        "Stars are out ⭐", "Quiet night ahead 🌠", "Time to slow down 😴",
        "Hope you rest well 🌜", "Night, friend 🌛", "Dream big tonight 💭",
        "Moonlight mode 🌕", "Calm night ahead 🌃", "Almost bedtime 🛌",
        "Night brings peace 🕊️", "Good night, champ 🏆", "Late night focus 💻",
        "Silent night 🤫", "Cozy night in 🍵", "Shh, it's late 🌑",
        "Sleep tight 🧸", "Nighty night 🌟", "Night, legend 🦸",
        "Hope tonight is peaceful 🌙",
    )

    /** Picks a random greeting for the time of day, with its matching emoji. */
    fun pick(hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String {
        val pool = when (hour) {
            in 5..11 -> morning
            in 12..16 -> afternoon
            in 17..20 -> evening
            else -> night
        }
        return pool.random()
    }
}

/** A random time-of-day greeting, chosen once per composition so it does not flicker. */
@Composable
internal fun rememberTimeGreeting(): String = remember { HomepageGreetings.pick() }

/** Where the greeting sits in the header row: left, centre or right. */
enum class GreetingAlignment { START, CENTER, END }

/** One choice in the greeting font list: a font family with a weight and style. */
internal data class GreetingFont(
    val label: String,
    val family: FontFamily,
    val fontWeight: FontWeight,
    val fontStyle: FontStyle,
)

/**
 * The 20 greeting font choices. These use the five built-in families with different weights and
 * styles; more distinct typefaces need font files bundled with Settings.
 */
internal val GreetingFonts: List<GreetingFont> = listOf(
    GreetingFont("Default", FontFamily.Default, FontWeight.Normal, FontStyle.Normal),
    GreetingFont("Default Light", FontFamily.Default, FontWeight.Light, FontStyle.Normal),
    GreetingFont("Default Medium", FontFamily.Default, FontWeight.Medium, FontStyle.Normal),
    GreetingFont("Default Bold", FontFamily.Default, FontWeight.Bold, FontStyle.Normal),
    GreetingFont("Default Black", FontFamily.Default, FontWeight.Black, FontStyle.Normal),
    GreetingFont("Default Italic", FontFamily.Default, FontWeight.Normal, FontStyle.Italic),
    GreetingFont("Default Light Italic", FontFamily.Default, FontWeight.Light, FontStyle.Italic),
    GreetingFont("Sans Serif", FontFamily.SansSerif, FontWeight.Normal, FontStyle.Normal),
    GreetingFont("Sans Serif Bold", FontFamily.SansSerif, FontWeight.Bold, FontStyle.Normal),
    GreetingFont("Sans Serif Italic", FontFamily.SansSerif, FontWeight.Normal, FontStyle.Italic),
    GreetingFont("Serif", FontFamily.Serif, FontWeight.Normal, FontStyle.Normal),
    GreetingFont("Serif Medium", FontFamily.Serif, FontWeight.Medium, FontStyle.Normal),
    GreetingFont("Serif Bold", FontFamily.Serif, FontWeight.Bold, FontStyle.Normal),
    GreetingFont("Serif Italic", FontFamily.Serif, FontWeight.Normal, FontStyle.Italic),
    GreetingFont("Serif Bold Italic", FontFamily.Serif, FontWeight.Bold, FontStyle.Italic),
    GreetingFont("Monospace", FontFamily.Monospace, FontWeight.Normal, FontStyle.Normal),
    GreetingFont("Monospace Bold", FontFamily.Monospace, FontWeight.Bold, FontStyle.Normal),
    GreetingFont("Monospace Italic", FontFamily.Monospace, FontWeight.Normal, FontStyle.Italic),
    GreetingFont("Cursive", FontFamily.Cursive, FontWeight.Normal, FontStyle.Normal),
    GreetingFont("Cursive Bold", FontFamily.Cursive, FontWeight.Bold, FontStyle.Normal),
)
