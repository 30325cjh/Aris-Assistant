package com.arisassistant.character

import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CharacterRendererAccessibilityTest {
    @Test
    fun placeholderExposesAReachableSemanticControl() {
        val renderer = PlaceholderCharacterRenderer(RuntimeEnvironment.getApplication())
        renderer.render(characterPresentationFor(expanded = false, expressionLabel = "기본표정"))
        val view = renderer.view

        assertTrue(view.isClickable)
        assertTrue(view.isFocusable)
        assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_YES, view.importantForAccessibility)
        assertEquals(
            "Aris AI 실행 아이콘. 한 번 터치하면 캐릭터 표시",
            view.contentDescription
        )
        renderer.dispose()
    }

    @Test
    fun expandedPlaceholderExplainsItsAccessibleAction() {
        val renderer = PlaceholderCharacterRenderer(RuntimeEnvironment.getApplication())
        renderer.render(characterPresentationFor(expanded = true, expressionLabel = "기본표정"))

        assertEquals(
            "Aris AI 캐릭터 렌더러 자리표시자. 두 번 터치하면 채팅",
            renderer.view.contentDescription
        )
        renderer.dispose()
    }
}
