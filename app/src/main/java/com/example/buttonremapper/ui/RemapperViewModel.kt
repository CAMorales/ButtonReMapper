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


package com.example.buttonremapper.ui

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.buttonremapper.data.CapturedKeyResult
import com.example.buttonremapper.data.MappingRepository
import com.example.buttonremapper.data.RemapperRuntime
import com.example.buttonremapper.domain.MappingValidator
import com.example.buttonremapper.domain.ProcessorMode
import com.example.buttonremapper.launcher.InstalledAppCatalog
import com.example.buttonremapper.model.ButtonMapping
import com.example.buttonremapper.model.DiagnosticKeyEvent
import com.example.buttonremapper.model.InstalledAppInfo
import com.example.buttonremapper.model.LaunchError
import com.example.buttonremapper.model.MappingValidationResult
import com.example.buttonremapper.service.AccessibilitySettingsHelper
import com.example.buttonremapper.service.ServiceStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class RemapperViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = MappingRepository.getInstance(appContext)
    private val appCatalog = InstalledAppCatalog(appContext)
    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

    val mappings: StateFlow<List<ButtonMapping>> = repository.mappings
    val isServiceConnected: StateFlow<Boolean> = RemapperRuntime.isServiceConnected
    val diagnosticEvents: StateFlow<List<DiagnosticKeyEvent>> = RemapperRuntime.diagnosticEvents
    val lastCapturedKey: StateFlow<CapturedKeyResult?> = RemapperRuntime.lastCapturedKey
    val lastCaptureReservedNotice: StateFlow<String?> = RemapperRuntime.lastCaptureReservedNotice
    val lastLaunchError: StateFlow<LaunchError?> = RemapperRuntime.lastLaunchError

    private val _serviceStatus = MutableStateFlow(AccessibilitySettingsHelper.checkServiceStatus(appContext))
    val serviceStatus: StateFlow<ServiceStatus> = _serviceStatus.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _launchablePackages = MutableStateFlow<Set<String>>(emptySet())
    val launchablePackages: StateFlow<Set<String>> = _launchablePackages.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(true)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    init {
        viewModelScope.launch {
            isServiceConnected.collect {
                _serviceStatus.value = AccessibilitySettingsHelper.checkServiceStatus(appContext)
            }
        }
        refreshEnvironment()
    }

    fun refreshEnvironment() {
        _serviceStatus.value = AccessibilitySettingsHelper.checkServiceStatus(appContext)
        viewModelScope.launch {
            _isLoadingApps.value = true
            val apps = withContext(Dispatchers.IO) {
                appCatalog.loadLaunchableApps()
            }
            _installedApps.value = apps
            _launchablePackages.value = apps.mapTo(HashSet()) { it.packageName }
            _isLoadingApps.value = false
        }
    }

    fun openAccessibilitySettings(): Boolean {
        return AccessibilitySettingsHelper.openAccessibilitySettings(appContext)
    }

    fun setProcessorMode(mode: ProcessorMode) {
        RemapperRuntime.setProcessorMode(mode)
    }

    fun beginCaptureSession(): Long {
        return RemapperRuntime.beginCaptureSession()
    }

    fun clearDiagnosticEvents() {
        RemapperRuntime.clearDiagnosticEvents()
    }

    fun clearCapturedKey() {
        RemapperRuntime.clearCapturedKey()
    }

    fun clearLaunchError() {
        RemapperRuntime.clearLaunchError()
    }

    fun validateMapping(candidate: ButtonMapping): MappingValidationResult {
        val isLaunchable = candidate.targetPackageName in _launchablePackages.value ||
            appCatalog.isLaunchable(candidate.targetPackageName)
        return MappingValidator.validate(
            candidate = candidate,
            existingMappings = mappings.value,
            ownPackageName = appContext.packageName,
            isTargetLaunchable = isLaunchable
        )
    }

    fun saveMapping(mapping: ButtonMapping, replaceConflict: Boolean = false) {
        viewModelScope.launch {
            if (replaceConflict) {
                repository.replaceByKeyCode(mapping)
            } else {
                repository.upsertMapping(mapping)
            }
        }
    }

    fun setMappingEnabled(mappingId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.setEnabled(mappingId, enabled)
        }
    }

    fun deleteMapping(mappingId: String) {
        viewModelScope.launch {
            repository.deleteMapping(mappingId)
        }
    }

    suspend fun loadAppIcon(packageName: String): ImageBitmap? {
        iconCache[packageName]?.let { return it }
        return withContext(Dispatchers.IO) {
            val drawable = appCatalog.loadAppIcon(packageName) ?: return@withContext null
            val bitmap = try {
                drawable.toBitmap(width = 72, height = 72).asImageBitmap()
            } catch (_: Exception) {
                null
            }
            if (bitmap != null) {
                iconCache[packageName] = bitmap
            }
            bitmap
        }
    }
}
