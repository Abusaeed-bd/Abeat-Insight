package com.abusaeed.rytmo.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.abusaeed.rytmo.data.NewVersion
import kotlin.math.roundToInt

/** One line under Update in the Settings list. */
@Composable
fun updateSummary(state: UpdateState): String {
    val found = state.found
    return if (found != null) tr("New version ${found.name} is here", "নতুন সংস্করণ ${found.name} এসেছে")
    else tr("Version ${state.version}", "সংস্করণ ${state.version}")
}

/** On Today, and only while there is a new version. */
@Composable
fun UpdateLine(controller: UpdateController, open: () -> Unit) {
    val state by controller.state.collectAsStateWithLifecycle()
    val found = state.found ?: return
    TintCard(Palette.Brand, Modifier.clip(CardShape).clickable(role = Role.Button, onClick = open)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconChip(Glyph.SAVE, Palette.Brand)
            Text(tr("New version ${found.name}", "নতুন সংস্করণ ${found.name}"), Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(tr("Update ›", "আপডেট ›"), color = Palette.Brand, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun UpdateSection(controller: UpdateController) {
    val state by controller.state.collectAsStateWithLifecycle()
    val found = state.found
    val percent = state.percent
    TintCard(Palette.Brand) {
        Text(
            when {
                found != null -> tr("Version ${found.name} is ready", "সংস্করণ ${found.name} তৈরি")
                state.checked -> tr("You have the latest version", "আপনারটাই সর্বশেষ সংস্করণ")
                else -> tr("Version ${state.version}", "সংস্করণ ${state.version}")
            },
            fontFamily = HeadingFont, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
        )
        if (found != null || state.checked) Muted(tr("On this phone: ${state.version}", "এই ফোনে আছে: ${state.version}"))
        if (found != null) WhatIsNew(found)
        if (percent != null) {
            Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GrowBar(percent / 100f, Palette.Brand)
                Muted(tr("Downloading, $percent%", "নামছে, $percent%"))
            }
        }
        state.problem?.let {
            Text(
                when (it) {
                    UpdateProblem.NO_CONNECTION -> tr("Could not reach GitHub. Check the internet and try again.", "GitHub-এ পৌঁছানো যায়নি। ইন্টারনেট দেখে আবার চেষ্টা করুন।")
                    UpdateProblem.REFUSED -> tr(
                        "GitHub is not answering this connection now (${state.code}). Try again later, or without a VPN if one is on.",
                        "GitHub এই সংযোগে এখন উত্তর দিচ্ছে না (${state.code})। পরে চেষ্টা করুন, VPN চালু থাকলে বন্ধ করে দেখুন।",
                    )
                    UpdateProblem.UNREADABLE -> tr("GitHub’s answer could not be read. Try again later.", "GitHub-এর উত্তর পড়া যায়নি। পরে চেষ্টা করুন।")
                    UpdateProblem.WRONG_FILE -> tr("The file was not right, so it was thrown away. Nothing was changed.", "ফাইলটা ঠিক ছিল না, তাই ফেলে দেওয়া হয়েছে। কিছু বদলায়নি।")
                    UpdateProblem.NO_INSTALLER -> tr("Android’s installer did not open. Try again.", "Android-এর ইনস্টলার খোলেনি। আবার চেষ্টা করুন।")
                },
                Modifier.padding(top = 10.dp), color = Palette.Warn, fontSize = 14.sp,
            )
        }
        if (percent == null) {
            Button(
                onClick = { if (found != null) controller.update() else controller.look() },
                enabled = !state.checking,
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp).heightIn(min = 48.dp),
            ) {
                Text(
                    when {
                        state.checking -> tr("Looking…", "দেখছি…")
                        state.ready -> tr("Install", "ইনস্টল করুন")
                        found != null -> tr("Update", "আপডেট করুন") + if (found.size > 0) " · ${(found.size / 1_000_000.0).roundToInt()} MB" else ""
                        else -> tr("Check for update", "আপডেট আছে কি না দেখুন")
                    },
                )
            }
        }
    }
    Column(Modifier.fillMaxWidth().card()) {
        SwitchRow(
            tr("Check once a day", "দিনে একবার নিজে দেখবে"), state.automatic, controller::automatic,
            sub = tr("Only tells you. It never installs by itself.", "শুধু জানাবে। নিজে থেকে ইনস্টল করবে না।"),
        )
    }
    Muted(
        tr(
            "New versions come from the app’s GitHub page. None of your data is sent. The first time, Android asks you to allow installs from Abeat. Your saved data stays.",
            "নতুন সংস্করণ আসে অ্যাপের GitHub পাতা থেকে। আপনার কোনো ডেটা পাঠানো হয় না। প্রথমবার Android জিজ্ঞেস করবে Abeat থেকে ইনস্টল করতে দেবেন কি না। জমা ডেটা থেকে যাবে।",
        ),
    )
}

@Composable
private fun WhatIsNew(version: NewVersion) {
    val lines = tr(version.english, version.bangla).lines().map { it.trim().removePrefix("- ") }.filter { it.isNotEmpty() }
    if (lines.isEmpty()) return
    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        lines.take(8).forEach { Text("• $it", fontSize = 14.sp, lineHeight = 21.sp) }
    }
}
