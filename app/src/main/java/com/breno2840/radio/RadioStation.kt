package com.breno2840.radio

import androidx.compose.ui.graphics.Color

data class RadioStation(
    val id: String,
    val name: String,
    val genre: String,
    val coverTop: Color,
    val coverBottom: Color,
)

object RadioCatalog {
    val stations = listOf(
        RadioStation("sol", "Sol FM", "Pop", Color(0xFFFFB300), Color(0xFFF4511E)),
        RadioStation("rock", "Rock Nacional", "Rock", Color(0xFFC62828), Color(0xFF4A148C)),
        RadioStation("jazz", "Jazz Noturno", "Jazz", Color(0xFF283593), Color(0xFF121212)),
        RadioStation("sertanejo", "Sertanejo Play", "Sertanejo", Color(0xFFF9A825), Color(0xFFE65100)),
        RadioStation("eletronica", "Eletrônica 24h", "Eletrônica", Color(0xFF00BFA5), Color(0xFF00695C)),
        RadioStation("samba", "Samba & Pagode", "Samba", Color(0xFF2E7D32), Color(0xFFF9A825)),
        RadioStation("classica", "Clássica Suave", "Clássica", Color(0xFF5E35B1), Color(0xFFEF9A9A)),
        RadioStation("hiphop", "Hip Hop BR", "Hip Hop", Color(0xFF37474F), Color(0xFFFF6F00)),
        RadioStation("lofi", "Lo-Fi Café", "Lo-Fi", Color(0xFF8D6E63), Color(0xFF4E342E)),
        RadioStation("noticias", "Notícias Ao Vivo", "Notícias", Color(0xFF1565C0), Color(0xFF00ACC1)),
    )
}
