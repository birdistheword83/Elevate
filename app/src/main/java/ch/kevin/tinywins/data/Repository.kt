package ch.kevin.tinywins.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Einzige Datenquelle der App (auch für Benachrichtigungen).
 * Daten liegen als JSON im App-Speicher und bleiben bei Updates erhalten.
 */
class Repository private constructor(context: Context) {
    private val file = File(context.filesDir, "tinywins.json")
    private val backup = File(context.filesDir, "tinywins.bak.json")
    private val _data = MutableStateFlow(load())
    val data: StateFlow<AppData> = _data.asStateFlow()

    private fun load(): AppData {
        for (f in listOf(file, backup)) {
            if (f.exists()) runCatching { return JsonCodec.decode(f.readText()) }
        }
        return AppData()
    }

    @Synchronized
    fun update(transform: (AppData) -> AppData) {
        val new = transform(_data.value)
        if (new == _data.value) return
        _data.value = new
        save(new)
    }

    @Synchronized
    fun replaceAll(new: AppData) {
        _data.value = new
        save(new)
    }

    private fun save(d: AppData) {
        val tmp = File(file.parentFile, "tinywins.tmp")
        tmp.writeText(JsonCodec.encode(d))
        if (file.exists()) file.copyTo(backup, overwrite = true)
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText()); tmp.delete()
        }
    }

    companion object {
        @Volatile private var instance: Repository? = null
        fun get(context: Context): Repository =
            instance ?: synchronized(this) {
                instance ?: Repository(context.applicationContext).also { instance = it }
            }
    }
}
