package glass.yasan.detekt.rules.core

import dev.detekt.api.Config
import dev.detekt.test.TestConfig
import dev.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class TestGivenWhenThenCommentsRuleTest {
    companion object {
        private const val NO_FINDINGS = 0
        private const val ONE_FINDING = 1
    }

    @Test
    fun givenTestWithAllSectionComments_whenLinting_thenReportsNoFindings() {
        // given
        val subject = TestGivenWhenThenCommentsRule(config = Config.empty)
        val code = """
            class SampleTest {
                @Test
                fun givenA_whenB_thenC() {
                    // given
                    val subject = 1

                    // when
                    val result = subject + 1

                    // then
                    assertEquals(2, result)
                }
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenTestMissingWhenComment_whenLinting_thenReportsViolation() {
        // given
        val subject = TestGivenWhenThenCommentsRule(config = Config.empty)
        val code = """
            class SampleTest {
                @Test
                fun givenA_whenB_thenC() {
                    // given
                    val subject = 1

                    // then
                    assertEquals(1, subject)
                }
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(ONE_FINDING, findings.size)
    }

    @Test
    fun givenNonTestFunctionWithoutComments_whenLinting_thenReportsNoFindings() {
        // given
        val subject = TestGivenWhenThenCommentsRule(config = Config.empty)
        val code = """
            class SampleTest {
                private fun helper() {
                    build()
                }
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenSharedWhenThenComment_whenLinting_thenReportsNoFindings() {
        // given
        val subject = TestGivenWhenThenCommentsRule(config = Config.empty)
        val code = """
            class SampleTest {
                @Test
                fun givenA_whenB_thenC() {
                    // given
                    val subject = 1

                    // when / then
                    assertEquals(2, subject + 1)
                }
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenOneCommentForAllSections_whenLinting_thenReportsNoFindings() {
        // given
        val subject = TestGivenWhenThenCommentsRule(config = Config.empty)
        val code = """
            class SampleTest {
                @Test
                fun givenA_whenB_thenC() {
                    // given, when, then
                    assertEquals(2, 1 + 1)
                }
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenDescribedSectionComments_whenLinting_thenReportsNoFindings() {
        // given
        val subject = TestGivenWhenThenCommentsRule(config = Config.empty)
        val code = """
            class SampleTest {
                @Test
                fun givenA_whenB_thenC() {
                    // given a stale cache
                    val subject = 1

                    // when: the cache is read
                    val result = subject + 1

                    // then - the stale value is served
                    assertEquals(2, result)
                }
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenWordStartingWithSectionName_whenLinting_thenReportsViolation() {
        // given
        val subject = TestGivenWhenThenCommentsRule(config = Config.empty)
        val code = """
            class SampleTest {
                @Test
                fun givenA_whenB_thenC() {
                    // given
                    val subject = 1

                    // whenever the value is read
                    val result = subject + 1

                    // then
                    assertEquals(2, result)
                }
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(ONE_FINDING, findings.size)
    }

    @Test
    fun givenOnlyGivenCommentRequired_whenLinting_thenReportsNoFindings() {
        // given
        val subject = TestGivenWhenThenCommentsRule(
            config = TestConfig("requiredComments" to listOf("given")),
        )
        val code = """
            class SampleTest {
                @Test
                fun givenA_whenB_thenC() {
                    // given
                    assertEquals(1, 1)
                }
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenCapitalisedRequiredComments_whenLinting_thenMatchesIgnoringCase() {
        // given
        val subject = TestGivenWhenThenCommentsRule(
            config = TestConfig("requiredComments" to listOf("Arrange", "Assert")),
        )
        val code = """
            class SampleTest {
                @Test
                fun adds() {
                    // Arrange
                    val subject = 1

                    // assert
                    assertEquals(1, subject)
                }
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }
}
