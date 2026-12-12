package glass.yasan.detekt.rules.core

import dev.detekt.api.Config
import dev.detekt.test.TestConfig
import dev.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class TestFunctionNamingRuleTest {
    companion object {
        private const val NO_FINDINGS = 0
        private const val ONE_FINDING = 1
    }

    @Test
    fun givenConventionalTestName_whenLinting_thenReportsNoFindings() {
        // given
        val subject = TestFunctionNamingRule(config = Config.empty)
        val code = """
            class SampleTest {
                @Test
                fun givenState_whenLoading_thenEmitsValue() = Unit
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenCamelCaseTestName_whenLinting_thenReportsViolation() {
        // given
        val subject = TestFunctionNamingRule(config = Config.empty)
        val code = """
            class SampleTest {
                @Test
                fun loadsValue() = Unit
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(ONE_FINDING, findings.size)
    }

    @Test
    fun givenBacktickedTestName_whenLinting_thenReportsViolation() {
        // given
        val subject = TestFunctionNamingRule(config = Config.empty)
        val code = """
            class SampleTest {
                @Test
                fun `loads a value`() = Unit
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(ONE_FINDING, findings.size)
    }

    @Test
    fun givenUnannotatedFunction_whenLinting_thenReportsNoFindings() {
        // given
        val subject = TestFunctionNamingRule(config = Config.empty)
        val code = """
            class SampleTest {
                private fun buildSubject() = Unit
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenConfiguredPattern_whenLinting_thenReportsThatPattern() {
        // given
        val subject = TestFunctionNamingRule(config = TestConfig("functionPattern" to "should[A-Z].*"))
        val code = """
            class SampleTest {
                @Test
                fun shouldLoad() = Unit

                @Test
                fun loads() = Unit
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(ONE_FINDING, findings.size)
        assertEquals(
            "Rename this test: `loads` does not match `should[A-Z].*`.",
            findings.single().message,
        )
    }
}
