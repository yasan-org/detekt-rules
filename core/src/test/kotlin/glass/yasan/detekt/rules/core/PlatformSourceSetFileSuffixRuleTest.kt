package glass.yasan.detekt.rules.core

import dev.detekt.api.Config
import dev.detekt.api.Finding
import dev.detekt.test.TestConfig
import dev.detekt.test.lint
import dev.detekt.test.utils.compileForTest
import dev.detekt.utils.PathFilters
import kotlin.io.path.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The rule reads the path of the file it visits rather than its code, so every case here writes a real
 * file into a real source set layout under a temporary directory and parses it with `compileForTest`.
 * `lint(code)` cannot be used: it names every snippet `Test.kt` and gives it no directory at all.
 */
class PlatformSourceSetFileSuffixRuleTest {
    companion object {
        private const val CODE = "class Sample"
        private const val NO_FINDINGS = 0
        private const val ONE_FINDING = 1

        private val defaultSourceSets = mapOf(
            "androidMain" to "android",
            "appleMain" to "apple",
            "iosMain" to "ios",
            "jsMain" to "js",
            "jvmMain" to "jvm",
            "linuxMain" to "linux",
            "macosMain" to "macos",
            "mingwMain" to "mingw",
            "nativeMain" to "native",
            "nonAndroidMain" to "nonAndroid",
            "nonMobileMain" to "nonMobile",
            "nonWebMain" to "nonWeb",
            "tvosMain" to "tvos",
            "wasmJsMain" to "wasmJs",
            "wasmWasiMain" to "wasmWasi",
            "watchosMain" to "watchos",
            "webMain" to "web",
        )
    }

    @Test
    fun givenSuffixedFileInPlatformSourceSet_whenLinting_thenReportsNoFindings() {
        defaultSourceSets.forEach { (sourceSet, suffix) ->
            // given
            val fileName = "Toaster.$suffix.kt"

            // when
            val findings = lintFile(sourceSet = sourceSet, fileName = fileName)

            // then
            assertEquals(NO_FINDINGS, findings.size, sourceSet)
        }
    }

    @Test
    fun givenUnsuffixedFileInPlatformSourceSet_whenLinting_thenReportsViolation() {
        defaultSourceSets.forEach { (sourceSet, suffix) ->
            // given
            val fileName = "Toaster.kt"

            // when
            val findings = lintFile(sourceSet = sourceSet, fileName = fileName)

            // then
            assertEquals(ONE_FINDING, findings.size, sourceSet)
            assertTrue(findings.single().message.contains("Toaster.$suffix.kt"), findings.single().message)
        }
    }

    @Test
    fun givenLowercasedSuffix_whenLinting_thenReportsTheExpectedCasing() {
        // given
        val fileName = "UrlLauncherImpl.wasmjs.kt"

        // when
        val findings = lintFile(sourceSet = "wasmJsMain", fileName = fileName)

        // then
        assertEquals(ONE_FINDING, findings.size)
        assertTrue(findings.single().message.contains("UrlLauncherImpl.wasmJs.kt"), findings.single().message)
    }

    @Test
    fun givenSuffixOfAnotherPlatform_whenLinting_thenReportsTheSuffixOfThisSourceSet() {
        // given
        val fileName = "Toaster.android.kt"

        // when
        val findings = lintFile(sourceSet = "iosMain", fileName = fileName)

        // then
        assertEquals(ONE_FINDING, findings.size)
        assertTrue(findings.single().message.contains("Toaster.ios.kt"), findings.single().message)
    }

    @Test
    fun givenCommonMainFile_whenLinting_thenReportsNoFindings() {
        // given
        val fileName = "Toaster.kt"

        // when
        val findings = lintFile(sourceSet = "commonMain", fileName = fileName)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenNonMultiplatformMainSourceSet_whenLinting_thenReportsNoFindings() {
        // given
        val fileName = "Toaster.kt"

        // when
        val findings = lintFile(sourceSet = "main", fileName = fileName)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenTestSourceSet_whenLinting_thenReportsNoFindings() {
        listOf("androidHostTest", "androidUnitTest", "commonTest", "iosTest", "jvmTest").forEach { sourceSet ->
            // given
            val fileName = "ToasterTest.kt"

            // when
            val findings = lintFile(sourceSet = sourceSet, fileName = fileName)

            // then
            assertEquals(NO_FINDINGS, findings.size, sourceSet)
        }
    }

    @Test
    fun givenSourceSetNameUsedAsAPackageDirectory_whenLinting_thenReportsNoFindings() {
        // given
        val fileName = "Toaster.kt"

        // when
        val findings = lintFile(sourceSet = "commonMain", fileName = fileName, packagePath = "glass/yasan/androidMain")

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenConfiguredSourceSetSuffixes_whenLinting_thenHonoursTheConfiguredSuffix() {
        // given
        val config = TestConfig("sourceSetSuffixes" to listOf("desktopMain:desktop"))

        // when
        val findings = lintFile(sourceSet = "desktopMain", fileName = "Toaster.kt", config = config)

        // then
        assertEquals(ONE_FINDING, findings.size)
        assertTrue(findings.single().message.contains("Toaster.desktop.kt"), findings.single().message)
    }

    @Test
    fun givenSourceSetMissingFromConfiguredSuffixes_whenLinting_thenReportsNoFindings() {
        // given
        val config = TestConfig("sourceSetSuffixes" to listOf("desktopMain:desktop"))

        // when
        val findings = lintFile(sourceSet = "androidMain", fileName = "Toaster.kt", config = config)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenOnlyActualDeclarations_whenLintingFileWithoutActual_thenReportsNoFindings() {
        // given
        val config = TestConfig("onlyActualDeclarations" to true)

        // when
        val findings = lintFile(sourceSet = "androidMain", fileName = "Toaster.kt", config = config)

        // then
        assertEquals(NO_FINDINGS, findings.size)
    }

    @Test
    fun givenOnlyActualDeclarations_whenLintingFileWithActual_thenReportsViolation() {
        // given
        val config = TestConfig("onlyActualDeclarations" to true)

        // when
        val findings = lintFile(
            sourceSet = "androidMain",
            fileName = "Toaster.kt",
            config = config,
            code = "actual class Toaster",
        )

        // then
        assertEquals(ONE_FINDING, findings.size)
        assertTrue(findings.single().message.contains("Toaster.android.kt"), findings.single().message)
    }

    /**
     * The migration exclusion is detekt's own per-rule `excludes`, applied by detekt before the rule ever
     * runs, so the rule itself carries no second mechanism. This pins the glob shape
     * such an exclude takes against the relative paths detekt matches it on.
     */
    @Test
    fun givenExcludedPath_whenFilteringWithDetektPathFilters_thenOnlyThatFileIsIgnored() {
        // given
        val filters = checkNotNull(
            PathFilters.of(emptyList(), listOf("**/src/androidMain/**/MainActivity.kt")),
        )
        val excluded = Path("shared/src/androidMain/kotlin/com/example/activity/MainActivity.kt")
        val analysed = Path("shared/src/androidMain/kotlin/com/example/helper/ErrorHelper.kt")

        // when
        val isExcludedIgnored = filters.isIgnored(excluded)
        val isAnalysedIgnored = filters.isIgnored(analysed)

        // then
        assertTrue(isExcludedIgnored)
        assertFalse(isAnalysedIgnored)
    }

    private fun lintFile(
        sourceSet: String,
        fileName: String,
        code: String = CODE,
        config: Config = Config.empty,
        packagePath: String = "glass/yasan/sample",
    ): List<Finding> {
        val directory = createTempDirectory("platform-source-set-file-suffix")
            .resolve("shared/src/$sourceSet/kotlin/$packagePath")
        directory.createDirectories()
        val file = directory.resolve(fileName)
        file.writeText(code)

        return PlatformSourceSetFileSuffixRule(config).lint(compileForTest(file))
    }
}
