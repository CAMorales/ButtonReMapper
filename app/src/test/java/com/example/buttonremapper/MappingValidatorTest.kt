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
        targetPkg: String = "com.example.media"
    ) = ButtonMapping(
        id = id,
        keyCode = keyCode,
        keyCodeName = KeyCodeCatalog.symbolicName(keyCode),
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
    fun `duplicate keyCode reports conflicting mapping id unless editing same id`() {
        val existing = mapping(id = "existing-1", keyCode = KeyCodeCatalog.KEYCODE_PROG_RED)
        val duplicate = mapping(id = "new-2", keyCode = KeyCodeCatalog.KEYCODE_PROG_RED)
        val editingSame = mapping(id = "existing-1", keyCode = KeyCodeCatalog.KEYCODE_PROG_RED, targetPkg = "com.example.other")

        val conflictResult = MappingValidator.validate(
            candidate = duplicate,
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
