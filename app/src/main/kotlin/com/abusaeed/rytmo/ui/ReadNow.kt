package com.abusaeed.rytmo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Shown where readings are missing: reads Health Connect and, if it is set up, the band. */
@Composable
fun ReadNowCard(viewModel: HomeViewModel, state: HomeState, openBand: () -> Unit) {
    val band by viewModel.band.state.collectAsStateWithLifecycle()
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.band.look() }
    val busy = band.reading || state.syncing
    val ready = band.address.isNotEmpty() && band.allowed && band.bluetoothOn
    TintCard(Palette.Brand) {
        CardHead(tr("Some readings are missing", "কিছু ডেটা আসেনি"), Glyph.BAND, Palette.Brand)
        Muted(
            when {
                busy -> tr("Reading…", "পড়ছে…")
                band.address.isEmpty() -> tr("Only Health Connect can be read. Set up the band to read it directly too.", "এখন শুধু Health Connect পড়া যাবে। ব্যান্ড থেকে সরাসরি পড়তে ব্যান্ড বাছাই করুন।")
                !band.allowed -> tr("Allow nearby devices to read the band directly.", "ব্যান্ড থেকে সরাসরি পড়তে Nearby devices অনুমতি দিন।")
                !band.bluetoothOn -> tr("Bluetooth is off, so only Health Connect can be read.", "Bluetooth বন্ধ, তাই শুধু Health Connect পড়া যাবে।")
                asked -> tr("Read. What is still missing was not recorded, or Kstyle has not sent it yet.", "পড়া হয়েছে। যা এখনো নেই, তা রেকর্ড হয়নি অথবা Kstyle পাঠায়নি।")
                else -> tr("Read the band and Health Connect again.", "ব্যান্ড আর Health Connect আবার পড়ুন।")
            },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                enabled = !busy,
                onClick = {
                    asked = true
                    viewModel.readNow()
                },
            ) { Text(tr("Read now", "এখন পড়ুন")) }
            if (!ready) TextButton(onClick = openBand) { Text(tr("Band page", "ব্যান্ডের পাতা")) }
        }
    }
}
