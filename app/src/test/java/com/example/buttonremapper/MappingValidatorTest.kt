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


package com.example.buttonremapper

import com.example.buttonremapper.domain.KeyCodeCatalog
import com.example.buttonremapper.domain.MappingValidator
import com.example.buttonremapper.model.ButtonMapping
import com.example.buttonremapper.model.MappingValidationResult
import com.example.buttonremapper.model.PressType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MappingValidatorTest {

    private val ownPkg = "com.example.buttonremapper"

    private fun mapping(
        id: String = "id-1",
        keyCode: Int = KeyCodeCatalog.KEYCODE_BOOKMARK,
        scanCode: Int = 156,
        targetPkg: String = "com.example.media"
    ) = ButtonMapping(
        id = id,
        keyCode = keyCode,
        keyCodeName = KeyCodeCatalog.symbolicName(keyCode),
        scanCode = scanCode,
        pressType = PressType.SINGLE_PRESS,
        targetPackageName = targetPkg,
        cachedAppLabel = "Media App",
        enabled = true
    )

    @Test
    fun `valid mapping passes validation`() {
        val result = MappingValidator.validate(
            candidate = mapping(),
            existingMappings = emptyList(),
            ownPackageName = ownPkg,
            isTargetLaunchable = true
        )
        assertTrue(result is MappingValidationResult.Valid)
        assertTrue((result as MappingValidationResult.Valid).warnings.isEmpty())
    }

    @Test
    fun `reserved navigation and power keys are rejected`() {
        val reserved = listOf(
            KeyCodeCatalog.KEYCODE_BACK,
            KeyCodeCatalog.KEYCODE_HOME,
            KeyCodeCatalog.KEYCODE_POWER,
            KeyCodeCatalog.KEYCODE_DPAD_CENTER,
            KeyCodeCatalog.KEYCODE_DPAD_UP
        )
        reserved.forEach { code ->
            val result = MappingValidator.validate(
                candidate = mapping(keyCode = code),
                existingMappings = emptyList(),
                ownPackageName = ownPkg,
                isTargetLaunchable = true
            )
            assertTrue("Expected $code to be invalid", result is MappingValidationResult.Invalid)
        }
    }

    @Test
    fun `volume keys are allowed with caution warning`() {
        val result = MappingValidator.validate(
            candidate = mapping(keyCode = KeyCodeCatalog.KEYCODE_VOLUME_UP),
            existingMappings = emptyList(),
            ownPackageName = ownPkg,
            isTargetLaunchable = true
        )
        assertTrue(result is MappingValidationResult.Valid)
        assertTrue((result as MappingValidationResult.Valid).warnings.isNotEmpty())
    }

    @Test
    fun `mapping to own package is rejected`() {
        val result = MappingValidator.validate(
            candidate = mapping(targetPkg = ownPkg),
            existingMappings = emptyList(),
            ownPackageName = ownPkg,
            isTargetLaunchable = true
        )
        assertTrue(result is MappingValidationResult.Invalid)
    }

    @Test
    fun `unlaunchable package is rejected`() {
        val result = MappingValidator.validate(
            candidate = mapping(),
            existingMappings = emptyList(),
            ownPackageName = ownPkg,
            isTargetLaunchable = false
        )
        assertTrue(result is MappingValidationResult.Invalid)
    }

    @Test
    fun `same keyCode with different scanCodes is allowed while identical scanCode conflicts`() {
        val existing = mapping(id = "existing-1", keyCode = 196, scanCode = 701)
        val differentScan = mapping(id = "new-2", keyCode = 196, scanCode = 702, targetPkg = "com.example.other")
        val sameScan = mapping(id = "new-3", keyCode = 196, scanCode = 701, targetPkg = "com.example.other")
        val editingSame = mapping(id = "existing-1", keyCode = 196, scanCode = 701, targetPkg = "com.example.other")

        val differentScanResult = MappingValidator.validate(
            candidate = differentScan,
            existingMappings = listOf(existing),
            ownPackageName = ownPkg,
            isTargetLaunchable = true
        )
        assertTrue(differentScanResult is MappingValidationResult.Valid)

        val conflictResult = MappingValidator.validate(
            candidate = sameScan,
            existingMappings = listOf(existing),
            ownPackageName = ownPkg,
            isTargetLaunchable = true
        )
        assertTrue(conflictResult is MappingValidationResult.Invalid)
        assertEquals("existing-1", (conflictResult as MappingValidationResult.Invalid).conflictingMappingId)

        val editResult = MappingValidator.validate(
            candidate = editingSame,
            existingMappings = listOf(existing),
            ownPackageName = ownPkg,
            isTargetLaunchable = true
        )
        assertTrue(editResult is MappingValidationResult.Valid)
    }
}
