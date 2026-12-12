package glass.yasan.detekt.rules.compose

import dev.detekt.api.Config
import dev.detekt.test.lint
import kotlin.test.Test
import kotlin.test.assertEquals

class NoPublicMutableComposeStateRuleTest {
    companion object {
        private const val FOUR_FINDINGS = 4
        private const val NO_FINDINGS = 0
        private const val ONE_FINDING = 1
    }

    @Test
    fun givenPublicMutableStateVar_whenLinting_thenReportsViolation() {
        // given
        val subject = NoPublicMutableComposeStateRule(config = Config.empty)
        val code = """
            class SampleState {
                var expanded by mutableStateOf(false)
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(ONE_FINDING, findings.size)
    }

    @Test
    fun givenPrivateSetterOnMutableStateVar_whenLinting_thenReportsNoFindings() {
        // given
        val subject = NoPublicMutableComposeStateRule(config = Config.empty)
        val code = """
            class SampleState {
                var expanded by mutableStateOf(false)
                    private set
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenPrivateMutableStateVar_whenLinting_thenReportsNoFindings() {
        // given
        val subject = NoPublicMutableComposeStateRule(config = Config.empty)
        val code = """
            class SampleState {
                private var expanded by mutableIntStateOf(0)
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenOverridingMutableStateVar_whenLinting_thenReportsNoFindings() {
        // given
        val subject = NoPublicMutableComposeStateRule(config = Config.empty)
        val code = """
            class FakeSettings : Settings {
                override var expanded by mutableStateOf(false)
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenLocalMutableStateVar_whenLinting_thenReportsNoFindings() {
        // given
        val subject = NoPublicMutableComposeStateRule(config = Config.empty)
        val code = """
            @Composable
            fun Screen() {
                var expanded by remember { mutableStateOf(false) }
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenExposedStateObjects_whenLinting_thenReportsEach() {
        // given
        val subject = NoPublicMutableComposeStateRule(config = Config.empty)
        val code = """
            class SampleState {
                val expanded = mutableStateOf(false)
                internal val items = mutableStateListOf<String>()
                val selected: MutableState<Int> = mutableStateOf(0)
                var count = mutableIntStateOf(0)
                    private set
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(FOUR_FINDINGS, findings.size)
    }

    @Test
    fun givenStateObjectsBehindReadOnlyTypes_whenLinting_thenReportsNoFindings() {
        // given
        val subject = NoPublicMutableComposeStateRule(config = Config.empty)
        val code = """
            class SampleState {
                val expanded: State<Boolean> = mutableStateOf(false)
                val items: List<String> = mutableStateListOf()
                val count by mutableIntStateOf(0)
                private val selected = mutableStateOf(0)
                override val name = mutableStateOf("")
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }
}
