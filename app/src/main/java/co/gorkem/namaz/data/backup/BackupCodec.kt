package co.gorkem.namaz.data.backup

import co.gorkem.namaz.domain.model.AppBackup
import com.google.gson.GsonBuilder
import com.google.gson.JsonParser

object BackupCodec {
    const val CURRENT_SCHEMA_VERSION = 1

    private val gson = GsonBuilder().setPrettyPrinting().create()

    fun encode(backup: AppBackup): String = gson.toJson(backup)

    fun decode(json: String): Result<AppBackup> {
        return runCatching {
            val root = JsonParser.parseString(json)
            require(root.isJsonObject && root.asJsonObject.has("schemaVersion")) { "Missing schemaVersion" }
            val backup = gson.fromJson(json, AppBackup::class.java)
                ?: error("Empty backup")
            require(backup.schemaVersion in 1..CURRENT_SCHEMA_VERSION) {
                "Unsupported backup schema: ${backup.schemaVersion}"
            }
            backup.copy(
                qadaCounts = backup.qadaCounts.filterValues { it >= 0 },
                zikirs = backup.zikirs.filter { it.title.isNotBlank() }
            )
        }
    }
}
