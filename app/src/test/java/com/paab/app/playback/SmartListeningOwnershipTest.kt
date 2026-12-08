package com.paab.app.playback

import com.paab.app.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Field

class SmartListeningOwnershipTest {

    @Test
    fun `MainActivity must not declare SmartListeningManager dependency`() {
        // Проверяем, что MainActivity не инжектит и не хранит SmartListeningManager,
        // чтобы единственным владельцем оставался PaabApplication.
        val fields: Array<Field> = MainActivity::class.java.declaredFields
        val hasSmartListeningManager = fields.any { it.type == SmartListeningManager::class.java }

        assertTrue(
            "MainActivity не должен содержать зависимость SmartListeningManager для избежания двойного запуска.",
            !hasSmartListeningManager
        )
    }
}
