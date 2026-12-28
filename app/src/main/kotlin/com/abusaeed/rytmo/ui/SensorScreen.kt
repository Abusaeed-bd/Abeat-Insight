package com.abusaeed.rytmo.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.abusaeed.rytmo.data.HeartSensor

/** Live heart rate from a chest strap or a band of another maker. */
@Composable
fun SensorScreen() {
    if (Build.VERSION.SDK_INT < 31) {
        Muted(tr("This needs Android 12 or newer.", "এর জন্য Android 12 বা নতুন লাগবে।"))
        return
    }
    val context = LocalContext.current
    val sensor = remember { HeartSensor(context.applicationContext) }
    val state by sensor.state.collectAsStateWithLifecycle()
    DisposableEffect(sensor) { onDispose { sensor.close() } }

    val view = LocalView.current
    val listening = state.connected != null
    DisposableEffect(listening) {
        view.keepScreenOn = listening
        onDispose { view.keepScreenOn = false }
    }

    val needed = arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    var refused by remember { mutableStateOf(false) }
    var off by remember { mutableStateOf(false) }
    fun search() {
        off = !sensor.bluetoothOn()
        if (!off) sensor.search()
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { said ->
        refused = !said.values.all { it }
        if (!refused) search()
    }

    Muted(
        tr(
            "For chest straps and bands that offer the standard Bluetooth heart rate service. Readings are shown, not saved. A band that already sends its data to Health Connect needs nothing here.",
            "যেসব চেস্ট স্ট্র্যাপ বা ব্যান্ডে standard Bluetooth হার্ট রেট সার্ভিস আছে তাদের জন্য। রিডিং শুধু দেখায়, জমা রাখে না। যে ব্যান্ড Health Connect-এ ডেটা পাঠায় তার জন্য এখানে কিছু করতে হয় না।",
        ),
    )

    val connected = state.connected
    if (connected != null) {
        TintCard(Palette.Heart) {
            CardHead(connected.name, Glyph.HEART, Palette.Heart)
            BigValue(state.bpm?.toString() ?: "—", "bpm", Palette.Heart, 56)
            if (state.contact == false) Muted(tr("The sensor is not touching the skin.", "সেন্সর ত্বকে লেগে নেই।"))
            state.average?.let {
                Line(tr("Average", "গড়"), "$it bpm")
                Line(tr("Lowest and highest", "সবচেয়ে কম ও বেশি"), "${state.lowest} – ${state.highest}")
            }
            OutlinedButton(onClick = { sensor.disconnect() }, modifier = Modifier.padding(top = 10.dp)) {
                Text(tr("Disconnect", "বিচ্ছিন্ন করুন"))
            }
        }
        return
    }

    Button(
        enabled = !state.scanning && state.connecting == null,
        onClick = {
            val granted = needed.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
            if (granted) search() else ask.launch(needed)
        },
    ) {
        Text(
            when {
                state.connecting != null -> tr("Connecting…", "সংযোগ হচ্ছে…")
                state.scanning -> tr("Looking…", "খোঁজা হচ্ছে…")
                else -> tr("Find sensors", "সেন্সর খুঁজুন")
            },
        )
    }
    if (refused) Muted(tr("Without the Bluetooth permission nothing can be found.", "Bluetooth অনুমতি ছাড়া খোঁজা যায় না।"))
    if (off) Muted(tr("Turn Bluetooth on first.", "আগে Bluetooth চালু করুন।"))
    if (state.failed) Muted(tr("That did not work. Try again close to the sensor.", "হলো না। সেন্সরের কাছে থেকে আবার চেষ্টা করুন।"))
    state.found.forEach { found ->
        TintCard {
            Line(found.name, tr("Connect", "যুক্ত করুন"), color = Palette.Brand, onClick = { sensor.connect(found) })
        }
    }
    if (state.scanning && state.found.isEmpty()) {
        Text(tr("Wear the sensor so that it wakes up.", "সেন্সরটা পরে থাকুন, তাহলে চালু হবে।"), fontSize = 14.sp)
    }
}
