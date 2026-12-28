package com.abusaeed.rytmo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Shown once: what to look at first. */
@Composable
fun IntroScreen(onToggleLanguage: () -> Unit, onDone: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(tr("Welcome to Abeat", "Abeat-এ স্বাগতম"), fontFamily = HeadingFont, fontWeight = FontWeight.Bold, fontSize = 28.sp)
        Text(tr("Look at these three first.", "প্রথমে এই তিনটা দেখুন।"), color = Palette.Muted, fontSize = 16.sp)
        Point(
            "1", tr("How you are today", "আজ কেমন আছেন"),
            tr("The ring shows a number up to 100. Beside it is what would help today.", "গোল রিংয়ে ১০০-র মধ্যে একটা সংখ্যা। পাশে লেখা থাকে আজ কী করলে ভালো।"),
        )
        Point(
            "2", tr("Today’s numbers", "আজকের সংখ্যা"),
            tr("Sleep, load, steps, heart rate and oxygen.", "ঘুম, লোড, পদক্ষেপ, হার্ট রেট আর অক্সিজেন।"),
        )
        Point(
            "3", tr("More detail", "বিস্তারিত"),
            tr("Tap any card, or use the buttons at the bottom.", "যেকোনো কার্ডে চাপ দিন, বা নিচের বোতামগুলো ব্যবহার করুন।"),
        )
        Text(
            tr(
                "Wear the band when you sleep. The number appears after the app has had some nights to learn what is usual for you.",
                "রাতে ব্যান্ড পরে ঘুমান। কয়েক রাত দেখে অ্যাপ আপনার স্বাভাবিকটা চিনবে, তারপর সংখ্যাটা আসবে।",
            ),
            fontSize = 15.sp, lineHeight = 22.sp,
        )
        Button(onClick = onDone, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(tr("Start", "শুরু করি"), fontSize = 17.sp) }
        TextButton(onClick = onToggleLanguage, Modifier.align(Alignment.CenterHorizontally)) {
            Text(tr("বাংলায় দেখুন", "Read in English"))
        }
    }
}

@Composable
private fun Point(number: String, title: String, text: String) {
    Row(Modifier.fillMaxWidth().card().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(Palette.Brand.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
            Text(number, color = Palette.Brand, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Muted(text)
        }
    }
}
