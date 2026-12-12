package glass.yasan.detekt.rules.compose

import dev.detekt.api.Config
import dev.detekt.api.Finding
import dev.detekt.test.TestConfig
import dev.detekt.test.lint
import dev.detekt.test.utils.compileForTest
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

class ComposeHardcodedDisplayStringRuleTest {
    companion object {
        private const val NO_FINDINGS = 0
        private const val ONE_FINDING = 1
        private const val TEXT_CALL = """
            @Composable
            fun Title() {
                Text("Hello")
            }
        """
    }

    @Test
    fun givenTextComposableHardcodedString_whenLinting_thenReportsViolation() {
        // given
        val subject = ComposeHardcodedDisplayStringRule(config = Config.empty)
        val code = """
            @Composable
            fun Title() {
                Text("Hello")
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(ONE_FINDING, findings.size)
    }

    @Test
    fun givenNonUiCallsInsideComposable_whenLinting_thenIgnoresNamedStrings() {
        // given
        val subject = ComposeHardcodedDisplayStringRule(config = Config.empty)
        val code = """
            @Composable
            fun Screen() {
                logger.info(message = "Rendered screen")
                analytics.track(title = "screen_open")
                Header(title = "Unconfigured component")
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenConfiguredDisplayArguments_whenLinting_thenReportsNamedAndPositionalText() {
        // given
        val config = TestConfig("additionalDisplayArguments" to listOf("Header:title", "Header:0"))
        val subject = ComposeHardcodedDisplayStringRule(config)
        val code = """
            @Composable
            fun Screen() {
                Header(key = "debug", title = "Named")
                Header("Positional")
                Text("Built in")
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        val actualStrings = findings.map { finding -> finding.entity.ktElement.text.trim('"') }
        assertEquals(listOf("Named", "Positional", "Built in"), actualStrings)
    }

    @Test
    fun givenLiteralTextInInterpolation_whenLinting_thenReportsOnlyHardcodedPortion() {
        // given
        val subject = ComposeHardcodedDisplayStringRule(config = Config.empty)
        val code = """
            @Composable
            fun Screen(name: String) {
                Text(text = ("Hello, ${'$'}name"))
                Text("${'$'}name")
                Text(" ${'$'}name ")
                Text(stringResource("resource_key"))
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(listOf("Hello, ${'$'}name"), findings.map { finding -> finding.entity.ktElement.text.trim('"') })
    }

    @Test
    fun givenTextCallOutsideComposable_whenLinting_thenReportsViolation() {
        // given
        val subject = ComposeHardcodedDisplayStringRule(config = Config.empty)
        val code = """
            fun LazyListScope.header() {
                item { Text("Hello") }
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(ONE_FINDING, findings.size)
    }

    @Test
    fun givenAnimationDebugLabelHardcodedString_whenLinting_thenReportsNoFinding() {
        // given
        val subject = ComposeHardcodedDisplayStringRule(config = Config.empty)
        val code = """
            @Composable
            fun Screen(state: String) {
                val transition = updateTransition(targetState = state, label = "answer")
                AnimatedContent(targetState = state, label = "answerCount") { }
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenPreviewHardcodedString_whenLinting_thenReportsNoFinding() {
        // given
        val subject = ComposeHardcodedDisplayStringRule(config = Config.empty)
        val code = """
            @Preview
            @Composable
            fun PreviewScreen() {
                Text("Sample")
            }
        """.trimIndent()

        // when
        val findings = subject.lint(code)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenMultiplatformTestSourceSet_whenLinting_thenReportsNoFinding() {
        // given
        val sourceSets = listOf("androidHostTest", "jvmTest", "commonTest", "test", "androidTestDebug")

        // when
        val findings = sourceSets.associateWith { sourceSet -> lintFile(sourceSet) }

        // then
        findings.forEach { (sourceSet, result) -> assertEquals(NO_FINDINGS, result.size, sourceSet) }
    }

    @Test
    fun givenMainSourceSetFile_whenLinting_thenReportsViolation() {
        // given
        val sourceSet = "commonMain"

        // when
        val findings = lintFile(sourceSet)

        // then
        assertEquals(ONE_FINDING, findings.size)
    }

    @Test
    fun givenPackageNamedLikeTestSourceSet_whenLinting_thenReportsViolation() {
        // given
        val packagePath = "glass/yasan/jvmTest"

        // when
        val findings = lintFile(sourceSet = "commonMain", packagePath = packagePath)

        // then
        assertEquals(ONE_FINDING, findings.size)
    }

    @Test
    fun givenCheckoutUnderTestNamedDirectory_whenLinting_thenReportsViolation() {
        // given
        val checkoutPath = "src/test-project/mono"

        // when
        val findings = lintFile(sourceSet = "commonMain", checkoutPath = checkoutPath)

        // then
        assertEquals(ONE_FINDING, findings.size)
    }

    @Test
    fun givenTestFileInPackageNamedSrc_whenLinting_thenReportsNoFinding() {
        // given
        val packagePath = "example/src"

        // when
        val findings = lintFile(sourceSet = "commonTest", packagePath = packagePath)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenTextAndAccessibilityArguments_whenLinting_thenReportsOnlyDisplayArguments() {
        // given
        val subject = ComposeHardcodedDisplayStringRule(config = Config.empty)
        val code = """
            @Composable
            fun Screen() {
                Icon(imageVector = icon, contentDescription = "Icon description")
                Image(painter, "Image description")
                Text("Text", label = "debug")
                TextField(value = "Value", label = { Text("Label") })
            }
        """.trimIndent()
        val expectedStrings = listOf("Icon description", "Image description", "Text", "Value", "Label")

        // when
        val findings = subject.lint(code)

        // then
        val actualStrings = findings.map { finding -> finding.entity.ktElement.text.trim('"') }
        assertEquals(expectedStrings, actualStrings)
    }

    /**
     * `lint(code)` gives a snippet no directory, so the source set cases write a real file into a real
     * source set layout and parse it with `compileForTest`.
     */
    private fun lintFile(
        sourceSet: String,
        packagePath: String = "glass/yasan/sample",
        checkoutPath: String = "mono",
    ): List<Finding> {
        val directory = createTempDirectory("compose-hardcoded-display-string")
            .resolve("$checkoutPath/shared/src/$sourceSet/kotlin/$packagePath")
        directory.createDirectories()
        val file = directory.resolve("Title.kt")
        file.writeText(TEXT_CALL.trimIndent())

        return ComposeHardcodedDisplayStringRule(config = Config.empty).lint(compileForTest(file))
    }
}
