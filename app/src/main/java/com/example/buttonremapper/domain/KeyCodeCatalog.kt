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

/**
 * Pure-Kotlin catalog of Android remote/TV key codes, reserved navigation keys,
 * and human-readable names so both the Android runtime and JVM unit tests share identical rules.
 */
object KeyCodeCatalog {

    const val KEYCODE_UNKNOWN = 0
    const val KEYCODE_HOME = 3
    const val KEYCODE_BACK = 4
    const val KEYCODE_DPAD_UP = 19
    const val KEYCODE_DPAD_DOWN = 20
    const val KEYCODE_DPAD_LEFT = 21
    const val KEYCODE_DPAD_RIGHT = 22
    const val KEYCODE_DPAD_CENTER = 23
    const val KEYCODE_VOLUME_UP = 24
    const val KEYCODE_VOLUME_DOWN = 25
    const val KEYCODE_POWER = 26
    const val KEYCODE_ENTER = 66
    const val KEYCODE_MENU = 82
    const val KEYCODE_MEDIA_PLAY_PAUSE = 85
    const val KEYCODE_MEDIA_STOP = 86
    const val KEYCODE_MEDIA_NEXT = 87
    const val KEYCODE_MEDIA_PREVIOUS = 88
    const val KEYCODE_MEDIA_REWIND = 89
    const val KEYCODE_MEDIA_FAST_FORWARD = 90
    const val KEYCODE_MUTE = 91
    const val KEYCODE_MEDIA_PLAY = 126
    const val KEYCODE_MEDIA_PAUSE = 127
    const val KEYCODE_F1 = 131
    const val KEYCODE_F2 = 132
    const val KEYCODE_F3 = 133
    const val KEYCODE_F4 = 134
    const val KEYCODE_F5 = 135
    const val KEYCODE_F6 = 136
    const val KEYCODE_F7 = 137
    const val KEYCODE_F8 = 138
    const val KEYCODE_F9 = 139
    const val KEYCODE_F10 = 140
    const val KEYCODE_F11 = 141
    const val KEYCODE_F12 = 142
    const val KEYCODE_VOLUME_MUTE = 164
    const val KEYCODE_INFO = 165
    const val KEYCODE_CHANNEL_UP = 166
    const val KEYCODE_CHANNEL_DOWN = 167
    const val KEYCODE_TV = 170
    const val KEYCODE_GUIDE = 172
    const val KEYCODE_DVR = 173
    const val KEYCODE_BOOKMARK = 174
    const val KEYCODE_CAPTIONS = 175
    const val KEYCODE_SETTINGS = 176
    const val KEYCODE_TV_POWER = 177
    const val KEYCODE_TV_INPUT = 178
    const val KEYCODE_PROG_RED = 183
    const val KEYCODE_PROG_GREEN = 184
    const val KEYCODE_PROG_YELLOW = 185
    const val KEYCODE_PROG_BLUE = 186
    const val KEYCODE_APP_SWITCH = 187
    const val KEYCODE_ASSIST = 219
    const val KEYCODE_VOICE_ASSIST = 231
    const val KEYCODE_ALL_APPS = 284

    /**
     * Essential navigation and system-critical keys that must remain available so the user
     * can always navigate the TV UI, exit screens, or turn the TV on/off safely.
     */
    val reservedKeyCodes: Set<Int> = setOf(
        KEYCODE_UNKNOWN,
        KEYCODE_HOME,
        KEYCODE_BACK,
        KEYCODE_DPAD_UP,
        KEYCODE_DPAD_DOWN,
        KEYCODE_DPAD_LEFT,
        KEYCODE_DPAD_RIGHT,
        KEYCODE_DPAD_CENTER,
        KEYCODE_ENTER,
        KEYCODE_POWER
    )

    val cautionKeyCodes: Set<Int> = setOf(
        KEYCODE_VOLUME_UP,
        KEYCODE_VOLUME_DOWN,
        KEYCODE_VOLUME_MUTE,
        KEYCODE_MUTE,
        KEYCODE_TV_POWER,
        KEYCODE_ASSIST,
        KEYCODE_VOICE_ASSIST
    )

    private val friendlyNames: Map<Int, String> = mapOf(
        KEYCODE_UNKNOWN to "Unknown",
        KEYCODE_HOME to "Home",
        KEYCODE_BACK to "Back",
        KEYCODE_DPAD_UP to "D-Pad Up",
        KEYCODE_DPAD_DOWN to "D-Pad Down",
        KEYCODE_DPAD_LEFT to "D-Pad Left",
        KEYCODE_DPAD_RIGHT to "D-Pad Right",
        KEYCODE_DPAD_CENTER to "D-Pad Select",
        KEYCODE_VOLUME_UP to "Volume Up",
        KEYCODE_VOLUME_DOWN to "Volume Down",
        KEYCODE_POWER to "Power",
        KEYCODE_ENTER to "Enter / Select",
        KEYCODE_MENU to "Menu",
        KEYCODE_MEDIA_PLAY_PAUSE to "Play / Pause",
        KEYCODE_MEDIA_STOP to "Stop",
        KEYCODE_MEDIA_NEXT to "Next Track",
        KEYCODE_MEDIA_PREVIOUS to "Previous Track",
        KEYCODE_MEDIA_REWIND to "Rewind",
        KEYCODE_MEDIA_FAST_FORWARD to "Fast Forward",
        KEYCODE_MUTE to "Mic / Audio Mute",
        KEYCODE_MEDIA_PLAY to "Play",
        KEYCODE_MEDIA_PAUSE to "Pause",
        KEYCODE_F1 to "F1",
        KEYCODE_F2 to "F2",
        KEYCODE_F3 to "F3",
        KEYCODE_F4 to "F4",
        KEYCODE_F5 to "F5",
        KEYCODE_F6 to "F6",
        KEYCODE_F7 to "F7",
        KEYCODE_F8 to "F8",
        KEYCODE_F9 to "F9",
        KEYCODE_F10 to "F10",
        KEYCODE_F11 to "F11",
        KEYCODE_F12 to "F12",
        KEYCODE_VOLUME_MUTE to "Volume Mute",
        KEYCODE_INFO to "Info",
        KEYCODE_CHANNEL_UP to "Channel Up",
        KEYCODE_CHANNEL_DOWN to "Channel Down",
        KEYCODE_TV to "Live TV",
        KEYCODE_GUIDE to "TV Guide",
        KEYCODE_DVR to "DVR",
        KEYCODE_BOOKMARK to "Bookmark / Star",
        KEYCODE_CAPTIONS to "Captions / Subtitles",
        KEYCODE_SETTINGS to "Settings",
        KEYCODE_TV_POWER to "TV Power",
        KEYCODE_TV_INPUT to "TV Input",
        KEYCODE_PROG_RED to "Red Button",
        KEYCODE_PROG_GREEN to "Green Button",
        KEYCODE_PROG_YELLOW to "Yellow Button",
        KEYCODE_PROG_BLUE to "Blue Button",
        KEYCODE_APP_SWITCH to "Recent Apps",
        KEYCODE_ASSIST to "Assistant",
        KEYCODE_VOICE_ASSIST to "Voice Assistant",
        KEYCODE_ALL_APPS to "All Apps"
    )

    private val symbolicNames: Map<Int, String> = mapOf(
        KEYCODE_UNKNOWN to "KEYCODE_UNKNOWN",
        KEYCODE_HOME to "KEYCODE_HOME",
        KEYCODE_BACK to "KEYCODE_BACK",
        KEYCODE_DPAD_UP to "KEYCODE_DPAD_UP",
        KEYCODE_DPAD_DOWN to "KEYCODE_DPAD_DOWN",
        KEYCODE_DPAD_LEFT to "KEYCODE_DPAD_LEFT",
        KEYCODE_DPAD_RIGHT to "KEYCODE_DPAD_RIGHT",
        KEYCODE_DPAD_CENTER to "KEYCODE_DPAD_CENTER",
        KEYCODE_VOLUME_UP to "KEYCODE_VOLUME_UP",
        KEYCODE_VOLUME_DOWN to "KEYCODE_VOLUME_DOWN",
        KEYCODE_POWER to "KEYCODE_POWER",
        KEYCODE_ENTER to "KEYCODE_ENTER",
        KEYCODE_MENU to "KEYCODE_MENU",
        KEYCODE_MEDIA_PLAY_PAUSE to "KEYCODE_MEDIA_PLAY_PAUSE",
        KEYCODE_MEDIA_STOP to "KEYCODE_MEDIA_STOP",
        KEYCODE_MEDIA_NEXT to "KEYCODE_MEDIA_NEXT",
        KEYCODE_MEDIA_PREVIOUS to "KEYCODE_MEDIA_PREVIOUS",
        KEYCODE_MEDIA_REWIND to "KEYCODE_MEDIA_REWIND",
        KEYCODE_MEDIA_FAST_FORWARD to "KEYCODE_MEDIA_FAST_FORWARD",
        KEYCODE_MUTE to "KEYCODE_MUTE",
        KEYCODE_MEDIA_PLAY to "KEYCODE_MEDIA_PLAY",
        KEYCODE_MEDIA_PAUSE to "KEYCODE_MEDIA_PAUSE",
        KEYCODE_F1 to "KEYCODE_F1",
        KEYCODE_F2 to "KEYCODE_F2",
        KEYCODE_F3 to "KEYCODE_F3",
        KEYCODE_F4 to "KEYCODE_F4",
        KEYCODE_F5 to "KEYCODE_F5",
        KEYCODE_F6 to "KEYCODE_F6",
        KEYCODE_F7 to "KEYCODE_F7",
        KEYCODE_F8 to "KEYCODE_F8",
        KEYCODE_F9 to "KEYCODE_F9",
        KEYCODE_F10 to "KEYCODE_F10",
        KEYCODE_F11 to "KEYCODE_F11",
        KEYCODE_F12 to "KEYCODE_F12",
        KEYCODE_VOLUME_MUTE to "KEYCODE_VOLUME_MUTE",
        KEYCODE_INFO to "KEYCODE_INFO",
        KEYCODE_CHANNEL_UP to "KEYCODE_CHANNEL_UP",
        KEYCODE_CHANNEL_DOWN to "KEYCODE_CHANNEL_DOWN",
        KEYCODE_TV to "KEYCODE_TV",
        KEYCODE_GUIDE to "KEYCODE_GUIDE",
        KEYCODE_DVR to "KEYCODE_DVR",
        KEYCODE_BOOKMARK to "KEYCODE_BOOKMARK",
        KEYCODE_CAPTIONS to "KEYCODE_CAPTIONS",
        KEYCODE_SETTINGS to "KEYCODE_SETTINGS",
        KEYCODE_TV_POWER to "KEYCODE_TV_POWER",
        KEYCODE_TV_INPUT to "KEYCODE_TV_INPUT",
        KEYCODE_PROG_RED to "KEYCODE_PROG_RED",
        KEYCODE_PROG_GREEN to "KEYCODE_PROG_GREEN",
        KEYCODE_PROG_YELLOW to "KEYCODE_PROG_YELLOW",
        KEYCODE_PROG_BLUE to "KEYCODE_PROG_BLUE",
        KEYCODE_APP_SWITCH to "KEYCODE_APP_SWITCH",
        KEYCODE_ASSIST to "KEYCODE_ASSIST",
        KEYCODE_VOICE_ASSIST to "KEYCODE_VOICE_ASSIST",
        KEYCODE_ALL_APPS to "KEYCODE_ALL_APPS"
    )

    fun isReserved(keyCode: Int): Boolean = keyCode in reservedKeyCodes || keyCode <= 0

    fun isCautionKey(keyCode: Int): Boolean = keyCode in cautionKeyCodes

    fun symbolicName(keyCode: Int, platformFallback: ((Int) -> String)? = null): String {
        return symbolicNames[keyCode]
            ?: platformFallback?.invoke(keyCode)
            ?: "KEYCODE_$keyCode"
    }

    fun friendlyName(keyCode: Int, symbolicFallback: String? = null): String {
        return friendlyNames[keyCode]
            ?: (symbolicFallback ?: symbolicName(keyCode))
                .removePrefix("KEYCODE_")
                .replace('_', ' ')
                .lowercase()
                .split(' ')
                .filter { it.isNotBlank() }
                .joinToString(" ") { word ->
                    word.replaceFirstChar { it.uppercase() }
                }
                .ifBlank { "Key $keyCode" }
    }

    fun cautionMessage(keyCode: Int): String? = when (keyCode) {
        KEYCODE_VOLUME_UP, KEYCODE_VOLUME_DOWN, KEYCODE_VOLUME_MUTE, KEYCODE_MUTE ->
            "Caution: Remapping volume or mute buttons may override normal audio controls."
        KEYCODE_TV_POWER, KEYCODE_ASSIST, KEYCODE_VOICE_ASSIST ->
            "Caution: Many TVs intercept Power or Assistant keys at the firmware level; behavior may be overridden by the system."
        else -> null
    }
}
