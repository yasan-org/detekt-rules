package glass.yasan.detekt.rules.core

import dev.detekt.api.Config
import dev.detekt.api.Configuration
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import dev.detekt.api.RuleName
import dev.detekt.api.config
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtFile

/**
 * Enforces the platform file-name suffix on every file inside a platform-specific source set.
 *
 * A file under `src/androidMain` is named `Toaster.android.kt`, one under `src/nonWebMain` is named
 * `DatabaseDriverFactory.nonWeb.kt`, and so on. The suffix is what makes a platform file readable at a
 * glance: four `main.kt` files or three `MainViewController.kt` files are indistinguishable in an IDE
 * file switcher, a stack trace or a review diff, and only the name says which target you are looking at.
 *
 * Detekt's own `MatchingDeclarationName` and ktlint's `Filename` are one directional. They fire when a
 * file name and its single top-level declaration disagree, so `Toaster.android.kt` is tolerated but
 * `Toaster.kt` in `androidMain` is equally tolerated, and their configuration can only widen what is
 * excused. This rule closes the other direction: it requires the suffix rather than merely permitting it,
 * which also stops the suffix being "fixed" away when some other rule complains about the file name.
 *
 * Only source sets listed in `sourceSetSuffixes` are checked, so `commonMain`, a plain Android module's
 * `src/main` and every test source set are out of scope by construction.
 */
public class PlatformSourceSetFileSuffixRule(
    config: Config,
) : Rule(
    config,
    "Enforces the platform file name suffix on files in platform-specific source sets.",
) {
    public companion object {
        public const val RULE_NAME: String = "PlatformSourceSetFileSuffix"

        private const val KOTLIN_FILE_EXTENSION = ".kt"
        private const val PAIR_SEPARATOR = ':'
        private const val PATH_SEPARATOR = '/'
        private const val SOURCE_DIRECTORY = "src"
        private const val SUFFIX_SEPARATOR = '.'

        /**
         * The platform source sets checked by default, mapped to the suffix their files carry: the common
         * ones from Kotlin's default hierarchy and a few usual custom ones. Test source sets are
         * deliberately absent, see the `sourceSetSuffixes` description.
         */
        private val defaultSourceSetSuffixes = listOf(
            "androidMain:android",
            "appleMain:apple",
            "iosMain:ios",
            "jsMain:js",
            "jvmMain:jvm",
            "linuxMain:linux",
            "macosMain:macos",
            "mingwMain:mingw",
            "nativeMain:native",
            "nonAndroidMain:nonAndroid",
            "nonMobileMain:nonMobile",
            "nonWebMain:nonWeb",
            "tvosMain:tvos",
            "wasmJsMain:wasmJs",
            "wasmWasiMain:wasmWasi",
            "watchosMain:watchos",
            "webMain:web",
        )
    }

    @Configuration(
        "platform source set directory names mapped to the file name suffix their files carry, each " +
            "written as `sourceSet:suffix`; a source set that is absent from this list is never reported, " +
            "which is how `commonMain`, `src/main` and the test source sets stay exempt",
    )
    private val sourceSetSuffixes: Map<String, String> by config(defaultSourceSetSuffixes) { pairs ->
        pairs.associate(::toSourceSetSuffixPair)
    }

    @Configuration(
        "report only files that declare an `actual`, instead of every file in the source set",
    )
    private val onlyActualDeclarations: Boolean by config(false)

    override val ruleName: RuleName = RuleName(RULE_NAME)

    override fun visitKtFile(file: KtFile) {
        super.visitKtFile(file)

        val fileName = file.name
        val suffix = requiredSuffix(file.virtualFilePath)
        if (suffix == null || !fileName.endsWith(KOTLIN_FILE_EXTENSION)) return
        if (onlyActualDeclarations && !file.hasActualDeclaration()) return

        val expectedFileName = expectedFileName(fileName, suffix)
        if (fileName != expectedFileName) {
            report(
                Finding(
                    entity = Entity.atPackageOrFirstDecl(file),
                    message = "Rename `$fileName` to `$expectedFileName`, so the file name names its platform.",
                ),
            )
        }
    }

    /**
     * The suffix demanded by the source set this file lives in, or null when it lives in none.
     *
     * The source set is the path segment directly below a `src` segment, which is the default
     * layout of Kotlin Multiplatform and Android modules. Matching on that pair rather
     * than on the segment alone keeps a package or directory that merely shares a name out of scope.
     */
    private fun requiredSuffix(path: String): String? {
        val segments = path.split(PATH_SEPARATOR)
        return (1 until segments.size)
            .filter { index -> segments[index - 1] == SOURCE_DIRECTORY }
            .firstNotNullOfOrNull { index -> sourceSetSuffixes[segments[index]] }
    }

    /**
     * The name [fileName] must have to satisfy [suffix].
     *
     * A suffix that is already there but belongs to another platform, or that is spelled with the wrong
     * casing such as `.wasmjs` for `wasmJs`, is replaced rather than appended, so the message never asks
     * for a doubly suffixed name.
     */
    private fun expectedFileName(
        fileName: String,
        suffix: String,
    ): String {
        val stem = fileName.removeSuffix(KOTLIN_FILE_EXTENSION)
        val presentSuffix = stem.substringAfterLast(SUFFIX_SEPARATOR, missingDelimiterValue = "")
        val baseName = if (isKnownSuffix(presentSuffix)) stem.substringBeforeLast(SUFFIX_SEPARATOR) else stem

        return "$baseName$SUFFIX_SEPARATOR$suffix$KOTLIN_FILE_EXTENSION"
    }

    private fun isKnownSuffix(candidate: String): Boolean =
        candidate.isNotEmpty() && sourceSetSuffixes.values.any { it.equals(candidate, ignoreCase = true) }

    private fun KtFile.hasActualDeclaration(): Boolean =
        declarations.any { declaration -> declaration.hasModifier(KtTokens.ACTUAL_KEYWORD) }

    private fun toSourceSetSuffixPair(entry: String): Pair<String, String> {
        val separator = entry.indexOf(PAIR_SEPARATOR)
        require(separator > 0 && separator < entry.lastIndex) {
            "sourceSetSuffixes entries are written as `sourceSet:suffix`, but `$entry` is not."
        }

        return entry.substring(0, separator) to entry.substring(separator + 1)
    }
}
