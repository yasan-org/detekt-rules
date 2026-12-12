package glass.yasan.detekt.rules.compose

import dev.detekt.api.Config
import dev.detekt.test.TestConfig
import dev.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class ModifierArgumentLastRuleTest {
    companion object {
        private const val NO_FINDINGS = 0
        private const val ONE_FINDING = 1
    }

    @Test
    fun givenModifierFollowedByAnotherArgument_whenLinting_thenReportsViolation() {
        // given
        val subject = ModifierArgumentLastRule(config = Config.empty)
        val code = """
            @Composable
            fun Screen() {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top)
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(ONE_FINDING, findings.size)
    }

    @Test
    fun givenModifierAsLastArgument_whenLinting_thenReportsNoFindings() {
        // given
        val subject = ModifierArgumentLastRule(config = Config.empty)
        val code = """
            @Composable
            fun Screen() {
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth())
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenModifierBeforeTrailingLambda_whenLinting_thenReportsNoFindings() {
        // given
        val subject = ModifierArgumentLastRule(config = Config.empty)
        val code = """
            @Composable
            fun Screen() {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("hi")
                }
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenPositionalModifierArgument_whenLinting_thenReportsNoFindings() {
        // given
        val subject = ModifierArgumentLastRule(config = Config.empty)
        val code = """
            fun apply(modifier: Modifier) {
                consume(modifier, other = 1)
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenConfiguredArgumentName_whenLinting_thenChecksThatArgument() {
        // given
        val subject = ModifierArgumentLastRule(config = TestConfig("argumentName" to "style"))
        val code = """
            fun screen() {
                Row(style = style, spacing = 1)
                Row(modifier = modifier, spacing = 1)
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(ONE_FINDING, findings.size)
    }
}
