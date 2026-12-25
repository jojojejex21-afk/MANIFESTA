package com.manifesta.app.ui.theme

import androidx.compose.ui.graphics.Color

// Palet alam: hutan, sage, pasir, dan kabut. Lavender tetap sebagai aksen "manifestasi".
val Sand = Color(0xFFF7F3EA)        // latar utama, seperti kertas
val SandDeep = Color(0xFFEAE2D2)    // permukaan sekunder
val Sage = Color(0xFFA9C1AA)        // aksen lembut, outline
val SageMid = Color(0xFF8FAA92)     // gradasi tengah
val Forest = Color(0xFF5B7D66)      // warna primer (kontras 7:1 di atas putih)
val Mist = Color(0xFFE4ECE3)        // container lembut
// Tanah liat: aksen hangat untuk ikon kecil dan penanda, dipakai hemat.
val Clay = Color(0xFFC7876A)
val Dusk = Color(0xFF6B5B95)        // aksen lavender untuk momen refleksi
val DuskSoft = Color(0xFFE6E0F8)
val White = Color(0xFFFFFFFF)
val Ink = Color(0xFF33372F)         // teks utama, kontras tinggi
val InkSoft = Color(0xFF5F6457)     // teks sekunder (kontras 5.9:1 di atas putih)

// Alias agar referensi lama di kode tetap kompatibel.
val Beige = Sand
val BeigeDark = SandDeep
val Lavender = Sage
val LavenderMid = SageMid
val LavenderDeep = Forest
val LavenderSoft = Mist
