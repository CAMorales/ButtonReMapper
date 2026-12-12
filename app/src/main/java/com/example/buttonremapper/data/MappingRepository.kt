/*
 * MIT License
 *
 * Copyright (c) 2026 ButtonReMapper Contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */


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
     * Lock-free in-memory lookup tables for O(1) non-blocking access inside
     * AccessibilityService.onKeyEvent.
     * Supports distinguishing physical buttons that share a keyCode via scanCode, while
     * falling back to wildcard (scanCode == 0) mappings when applicable.
     */
    private val enabledByExactKey = AtomicReference<Map<Pair<Int, Int>, ButtonMapping>>(emptyMap())
    private val enabledFallbackByKeyCode = AtomicReference<Map<Int, ButtonMapping>>(emptyMap())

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

    fun getEnabledMapping(keyCode: Int, scanCode: Int = 0): ButtonMapping? {
        return enabledByExactKey.get()[keyCode to scanCode]
            ?: enabledFallbackByKeyCode.get()[keyCode]
    }

    fun getMappingForKey(keyCode: Int, scanCode: Int = 0): ButtonMapping? {
        val current = _mappings.value
        return current.firstOrNull { it.keyCode == keyCode && it.scanCode == scanCode }
            ?: current.firstOrNull { it.keyCode == keyCode && it.scanCode == 0 }
    }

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
            val filtered = current.filterNot { existing ->
                existing.id == mapping.id ||
                    (
                        existing.keyCode == mapping.keyCode &&
                            existing.pressType == mapping.pressType &&
                            (existing.scanCode == mapping.scanCode || existing.scanCode == 0 || mapping.scanCode == 0)
                        )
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
        val enabled = list.filter { it.enabled }
        enabledByExactKey.set(
            enabled.associateBy { it.keyCode to it.scanCode }
        )
        enabledFallbackByKeyCode.set(
            enabled.filter { it.scanCode == 0 }.associateBy { it.keyCode }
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
