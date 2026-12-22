package com.manifesta.app.ui.learning

import androidx.annotation.ArrayRes
import com.manifesta.app.R

/** Konten bawaan (dua bahasa) ada di arrays.xml. */
object LearningContent {
    @ArrayRes
    val academyBodies: List<Int> = listOf(
        R.array.academy_1_body,
        R.array.academy_2_body,
        R.array.academy_3_body,
        R.array.academy_4_body,
        R.array.academy_5_body,
        R.array.academy_6_body
    )

    @ArrayRes
    val guideBodies: List<Int> = listOf(
        R.array.guide_1_body,
        R.array.guide_2_body,
        R.array.guide_3_body,
        R.array.guide_4_body,
        R.array.guide_5_body,
        R.array.guide_6_body
    )
}
