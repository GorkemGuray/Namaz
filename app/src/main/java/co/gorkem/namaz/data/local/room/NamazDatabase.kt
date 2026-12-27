package co.gorkem.namaz.data.local.room

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection

@Database(
    entities = [PrayerTimeEntity::class, ZikirEntity::class, QadaPrayerEntity::class, QadaHistoryEntity::class],
    version = NamazDatabase.VERSION,
    exportSchema = true
)
abstract class NamazDatabase : RoomDatabase() {
    abstract fun prayerTimeDao(): PrayerTimeDao
    abstract fun zikirDao(): ZikirDao
    abstract fun qadaPrayerDao(): QadaPrayerDao
    abstract fun qadaHistoryDao(): QadaHistoryDao

    companion object {
        const val VERSION = 8
        const val LOCAL_CALCULATION_DATA_SOURCE = 2
    }
}

data class MigrationSpec(
    val from: Int,
    val to: Int,
    val statements: List<String> = emptyList()
) {
    fun toMigration(): Migration = object : Migration(from, to) {
        override fun migrate(connection: SQLiteConnection) {
            statements.forEach { statement ->
                connection.prepare(statement).use { it.step() }
            }
        }
    }
}

object NamazDatabaseMigrations {
    const val currentVersion = NamazDatabase.VERSION

    val registry: List<MigrationSpec> = listOf(
        MigrationSpec(
            from = 5,
            to = 6,
            statements = listOf(
                "CREATE TABLE IF NOT EXISTS `qada_prayers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `prayerName` TEXT NOT NULL, `dateMillis` INTEGER NOT NULL, `isDone` INTEGER NOT NULL)"
            )
        ),
        MigrationSpec(
            from = 7,
            to = 8,
            statements = listOf(
                "CREATE TABLE IF NOT EXISTS `qada_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `prayerName` TEXT NOT NULL, `delta` INTEGER NOT NULL, `timestampMillis` INTEGER NOT NULL, `source` TEXT NOT NULL)"
            )
        ),
        MigrationSpec(
            from = 6,
            to = 7,
            statements = listOf(
                "CREATE TABLE IF NOT EXISTS `prayer_times_new` (`date` TEXT NOT NULL, `cityName` TEXT NOT NULL, `gregorianDate` TEXT NOT NULL, `hijriDay` TEXT NOT NULL, `hijriMonthNumber` INTEGER NOT NULL, `hijriYear` TEXT NOT NULL, `imsak` TEXT NOT NULL, `gunes` TEXT NOT NULL, `ogle` TEXT NOT NULL, `ikindi` TEXT NOT NULL, `aksam` TEXT NOT NULL, `yatsi` TEXT NOT NULL, `timezone` TEXT NOT NULL, `cacheMonth` INTEGER NOT NULL, `cacheYear` INTEGER NOT NULL, `cacheMethod` INTEGER NOT NULL, `cacheSchool` INTEGER NOT NULL, `cacheDataSource` INTEGER NOT NULL, `cachedAt` INTEGER NOT NULL, `cacheDistrictId` TEXT NOT NULL, PRIMARY KEY(`date`, `cityName`, `cacheMethod`, `cacheSchool`, `cacheDataSource`, `cacheDistrictId`))",
                "INSERT OR REPLACE INTO `prayer_times_new` (`date`, `cityName`, `gregorianDate`, `hijriDay`, `hijriMonthNumber`, `hijriYear`, `imsak`, `gunes`, `ogle`, `ikindi`, `aksam`, `yatsi`, `timezone`, `cacheMonth`, `cacheYear`, `cacheMethod`, `cacheSchool`, `cacheDataSource`, `cachedAt`, `cacheDistrictId`) SELECT `date`, `cityName`, `gregorianDate`, `hijriDay`, `hijriMonthNumber`, `hijriYear`, `imsak`, `gunes`, `ogle`, `ikindi`, `aksam`, `yatsi`, `timezone`, `cacheMonth`, `cacheYear`, `cacheMethod`, `cacheSchool`, `cacheDataSource`, `cachedAt`, '' FROM `prayer_times`",
                "DROP TABLE `prayer_times`",
                "ALTER TABLE `prayer_times_new` RENAME TO `prayer_times`"
            )
        )
    )

    val migrations: Array<Migration>
        get() = registry.map { it.toMigration() }.toTypedArray()
}

fun resolveMigrationPath(
    fromVersion: Int,
    toVersion: Int,
    registry: List<MigrationSpec>
): List<MigrationSpec> {
    if (fromVersion == toVersion) return emptyList()
    if (toVersion < fromVersion) return emptyList()

    val path = mutableListOf<MigrationSpec>()
    var current = fromVersion
    while (current < toVersion) {
        val step = registry.firstOrNull { it.from == current && it.to == current + 1 } ?: return emptyList()
        path.add(step)
        current = step.to
    }
    return path
}

fun canMigrate(
    fromVersion: Int,
    toVersion: Int,
    registry: List<MigrationSpec>
): Boolean {
    if (fromVersion == toVersion) return true
    return resolveMigrationPath(fromVersion, toVersion, registry).isNotEmpty()
}
