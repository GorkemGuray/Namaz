package co.gorkem.namaz.data.local.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface PrayerTimeDao {

    @Query("SELECT * FROM prayer_times WHERE cityName = :cityName AND cacheDistrictId = :districtId AND cacheMonth = :month AND cacheYear = :year AND cacheMethod = :method AND cacheSchool = :school AND cacheDataSource = :dataSource ORDER BY date ASC")
    suspend fun getPrayerTimesForMonth(cityName: String, districtId: String, month: Int, year: Int, method: Int, school: Int, dataSource: Int): List<PrayerTimeEntity>

    @Query("SELECT COUNT(*) FROM prayer_times WHERE cityName = :cityName AND cacheDistrictId = :districtId AND cacheMonth = :month AND cacheYear = :year AND cacheMethod = :method AND cacheSchool = :school AND cacheDataSource = :dataSource")
    suspend fun getMonthRecordCount(cityName: String, districtId: String, month: Int, year: Int, method: Int, school: Int, dataSource: Int): Int


    @Query("SELECT * FROM prayer_times WHERE cityName = :cityName AND date = :date LIMIT 1")
    suspend fun getPrayerTimeForDate(cityName: String, date: String): PrayerTimeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(prayerTimes: List<PrayerTimeEntity>)

    @Query("DELETE FROM prayer_times WHERE cachedAt < :olderThanTimestamp")
    suspend fun deleteOlderThan(olderThanTimestamp: Long)

    @Query("DELETE FROM prayer_times WHERE cityName = :cityName AND cacheDistrictId = :districtId AND cacheMonth = :month AND cacheYear = :year AND cacheMethod = :method AND cacheSchool = :school AND cacheDataSource = :dataSource")
    suspend fun deleteMonthForCity(cityName: String, districtId: String, month: Int, year: Int, method: Int, school: Int, dataSource: Int)
}
