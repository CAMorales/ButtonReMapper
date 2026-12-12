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


package com.example.buttonremapper.domain

import com.example.buttonremapper.model.ButtonMapping
import com.example.buttonremapper.model.MappingValidationResult

object MappingValidator {

    fun validate(
        candidate: ButtonMapping,
        existingMappings: List<ButtonMapping>,
        ownPackageName: String,
        isTargetLaunchable: Boolean
    ): MappingValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        var conflictingId: String? = null

        if (candidate.keyCode <= KeyCodeCatalog.KEYCODE_UNKNOWN) {
            errors.add("A valid remote key must be captured before saving.")
        } else if (KeyCodeCatalog.isReserved(candidate.keyCode)) {
            errors.add(
                "${KeyCodeCatalog.friendlyName(candidate.keyCode)} (${candidate.keyCodeName}) is reserved for essential TV navigation or power and cannot be remapped."
            )
        } else {
            KeyCodeCatalog.cautionMessage(candidate.keyCode)?.let { warnings.add(it) }
        }

        val targetPkg = candidate.targetPackageName.trim()
        if (targetPkg.isEmpty()) {
            errors.add("Please select a target app to launch.")
        } else if (targetPkg == ownPackageName) {
            errors.add("ButtonReMapper cannot be mapped to launch itself.")
        } else if (!isTargetLaunchable) {
            errors.add("Selected app ($targetPkg) is not installed or has no launchable activity.")
        }

        val duplicate = existingMappings.firstOrNull { existing ->
            existing.id != candidate.id &&
                existing.keyCode == candidate.keyCode &&
                existing.pressType == candidate.pressType &&
                (
                    existing.scanCode == candidate.scanCode ||
                        existing.scanCode == 0 ||
                        candidate.scanCode == 0
                    )
        }
        if (duplicate != null) {
            conflictingId = duplicate.id
            val scanSuffix = if (candidate.scanCode > 0) " (scanCode ${candidate.scanCode})" else ""
            errors.add(
                "Key ${KeyCodeCatalog.friendlyName(candidate.keyCode)}$scanSuffix is already mapped to ${duplicate.cachedAppLabel}."
            )
        }

        return if (errors.isEmpty()) {
            MappingValidationResult.Valid(warnings = warnings)
        } else {
            MappingValidationResult.Invalid(
                errors = errors,
                conflictingMappingId = conflictingId
            )
        }
    }
}
