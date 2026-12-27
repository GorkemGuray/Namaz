package co.gorkem.namaz.domain.model

data class QadaHistoryEntry(
    val id: Long = 0,
    val prayerName: String,
    val delta: Int,
    val timestampMillis: Long = System.currentTimeMillis(),
    val source: String = "phone"
)
