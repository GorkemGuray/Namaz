package co.gorkem.namaz.domain.usecase

object QadaDebtCalculator {
    const val MAX_YEARS = 80
    const val DAYS_PER_YEAR = 365
    const val PRAYERS_PER_DAY = 5

    fun perPrayer(years: Int): Int = years.coerceIn(1, MAX_YEARS) * DAYS_PER_YEAR

    fun total(years: Int): Int = perPrayer(years) * PRAYERS_PER_DAY
}
