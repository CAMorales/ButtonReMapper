package com.example.buttonremapper.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.buttonremapper.model.ButtonMapping
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.concurrent.atomic.AtomicReference

private val Context.remapperDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "button_remapper_prefs"
)

class MappingRepository private constructor(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _mappings = MutableStateFlow<List<ButtonMapping>>(emptyList())
    val mappings: StateFlow<List<ButtonMapping>> = _mappings.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    /**
     * Lock-free in-memory lookup table indexed by keyCode for O(1) non-blocking access
     * inside AccessibilityService.onKeyEvent.
     */
    private val enabledByKeyCode = AtomicReference<Map<Int, ButtonMapping>>(emptyMap())

    init {
        scope.launch {
            context.remapperDataStore.data
                .catch { ex ->
                    if (ex is IOException) emit(emptyPreferences()) else throw ex
                }
                .map { prefs ->
                    MappingSerializer.decode(prefs[KEY_MAPPINGS_JSON])
                }
                .collect { loaded ->
                    updateInMemoryState(loaded)
                    _isLoaded.value = true
                }
        }
    }

    fun getEnabledMapping(keyCode: Int): ButtonMapping? = enabledByKeyCode.get()[keyCode]

    fun getMappingForKey(keyCode: Int): ButtonMapping? =
        _mappings.value.firstOrNull { it.keyCode == keyCode }

    suspend fun upsertMapping(mapping: ButtonMapping) {
        persistTransform { current ->
            val index = current.indexOfFirst { it.id == mapping.id }
            if (index >= 0) {
                current.toMutableList().apply { this[index] = mapping }
            } else {
                current + mapping
            }
        }
    }

    suspend fun replaceByKeyCode(mapping: ButtonMapping) {
        persistTransform { current ->
            val filtered = current.filterNot {
                it.id == mapping.id ||
                    (it.keyCode == mapping.keyCode && it.pressType == mapping.pressType)
            }
            filtered + mapping
        }
    }

    suspend fun setEnabled(mappingId: String, enabled: Boolean) {
        persistTransform { current ->
            current.map { item ->
                if (item.id == mappingId) item.copy(enabled = enabled) else item
            }
        }
    }

    suspend fun deleteMapping(mappingId: String) {
        persistTransform { current ->
            current.filterNot { it.id == mappingId }
        }
    }

    private suspend fun persistTransform(transform: (List<ButtonMapping>) -> List<ButtonMapping>) {
        context.remapperDataStore.edit { prefs ->
            val current = MappingSerializer.decode(prefs[KEY_MAPPINGS_JSON])
            val updated = transform(current)
            prefs[KEY_MAPPINGS_JSON] = MappingSerializer.encode(updated)
            updateInMemoryState(updated)
        }
    }

    private fun updateInMemoryState(list: List<ButtonMapping>) {
        _mappings.value = list
        enabledByKeyCode.set(
            list.filter { it.enabled }.associateBy { it.keyCode }
        )
    }

    companion object {
        private val KEY_MAPPINGS_JSON = stringPreferencesKey("mappings_json")

        @Volatile
        private var instance: MappingRepository? = null

        fun getInstance(context: Context): MappingRepository {
            return instance ?: synchronized(this) {
                instance ?: MappingRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
