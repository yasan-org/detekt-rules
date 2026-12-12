package glass.yasan.detekt.rules.core

import com.intellij.psi.PsiComment
import dev.detekt.api.Config
import dev.detekt.api.Configuration
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import dev.detekt.api.RuleName
import dev.detekt.api.config
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType

/**
 * Requires every test function to be split by `// given`, `// when` and `// then` comments.
 *
 * Each label has to appear somewhere in the test, in upper or lower case; their order is not checked. A
 * section may carry a description (`// given a stale cache`), and phases that coincide in one statement may
 * share a comment, split by `/` or `, ` (`// when / then`). A word that merely starts with a section name
 * (`// whenever`) labels nothing. Use detekt's `excludes` for tests without these phases, such as screenshot
 * tests.
 */
public class TestGivenWhenThenCommentsRule(
    config: Config,
) : Rule(
    config,
    "Requires test functions to be sectioned with given/when/then comments.",
) {
    public companion object {
        public const val RULE_NAME: String = "TestGivenWhenThenComments"

        private const val LINE_COMMENT_PREFIX = "//"
        private val sectionSeparators = charArrayOf('/', ',')
    }

    @Configuration("Section labels every test must carry, matched ignoring case.")
    private val requiredComments: List<String> by config(listOf("given", "when", "then"))

    @Configuration("Simple names of the annotations that mark a test function.")
    private val testAnnotationNames: List<String> by config(listOf("Test", "ParameterizedTest"))

    override val ruleName: RuleName = RuleName(RULE_NAME)

    override fun visitNamedFunction(function: KtNamedFunction) {
        super.visitNamedFunction(function)

        if (!function.isTestFunction()) return
        val body = function.bodyExpression ?: return

        val sections = body.collectDescendantsOfType<PsiComment>()
            .flatMap { comment -> comment.sections() }
        val missing = requiredComments.filter { required ->
            sections.none { section -> section.labels(required.lowercase()) }
        }

        if (missing.isNotEmpty()) {
            report(
                Finding(
                    entity = Entity.from(function),
                    message = "Test is missing the ${missing.joinToString { "// $it" }} comment(s).",
                ),
            )
        }
    }

    private fun KtNamedFunction.isTestFunction(): Boolean = annotationEntries.any { annotation ->
        annotation.shortName?.asString() in testAnnotationNames
    }

    /**
     * The section labels a comment carries: `// when / then` marks two phases that share a statement.
     */
    private fun PsiComment.sections(): List<String> = text
        .removePrefix(LINE_COMMENT_PREFIX)
        .lowercase()
        .split(*sectionSeparators)
        .map(String::trim)

    /**
     * Whether this section starts with [name] as a whole word, so `given a stale cache` labels `given`
     * while `whenever` labels nothing.
     */
    private fun String.labels(name: String): Boolean =
        startsWith(name) && (length == name.length || !this[name.length].isLetterOrDigit())
}
