package com.abusaeed.rytmo.domain

/**
 * The Heart Rate Measurement value of the Bluetooth SIG's standard Heart Rate Service, which chest
 * straps and many bands send. Nothing here is particular to one maker.
 */
object HeartRateProfile {
    /** [contact] is null where the sensor does not say whether it touches the skin. */
    data class Reading(val bpm: Int, val contact: Boolean?)

    fun parse(value: ByteArray): Reading? {
        if (value.size < 2) return null
        val flags = value[0].toInt()
        val wide = flags and 0x01 != 0
        if (wide && value.size < 3) return null
        val bpm = (value[1].toInt() and 0xFF) + if (wide) (value[2].toInt() and 0xFF) shl 8 else 0
        if (bpm == 0) return null
        val contact = if (flags and 0x04 != 0) flags and 0x02 != 0 else null
        return Reading(bpm, contact)
    }
}
