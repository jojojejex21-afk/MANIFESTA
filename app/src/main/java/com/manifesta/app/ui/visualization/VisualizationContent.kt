package com.manifesta.app.ui.visualization

import androidx.annotation.ArrayRes
import com.manifesta.app.R

/** Tiga visualisasi bawaan; judul, deskripsi, dan langkah ada di arrays.xml (dua bahasa). */
object VisualizationContent {
    val count: Int get() = stepArrays.size

    @ArrayRes
    val stepArrays: List<Int> = listOf(
        R.array.viz_1_steps,
        R.array.viz_2_steps,
        R.array.viz_3_steps
    )
}
