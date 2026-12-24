package com.turkcedinle

import android.content.res.Resources
import com.turkcedinle.phone.Models.Setup

fun Long.megabytes(): Long = this / 1_000_000

/** "%43 · 295 / 682 MB" */
fun Setup.Downloading.text(resources: Resources): String {
    val percent = if (total > 0) done * 100 / total else 0
    val progress = resources.getString(R.string.setup_progress, percent, done.megabytes(), total.megabytes())
    return if (offline) "$progress\n${resources.getString(R.string.setup_offline)}" else progress
}
