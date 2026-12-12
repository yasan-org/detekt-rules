package glass.yasan.detekt.rules.compose

import dev.detekt.api.Config
import dev.detekt.api.Configuration
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import dev.detekt.api.RuleName
import dev.detekt.api.config
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtEscapeStringTemplateEntry
import org.jetbrains.kotlin.psi.KtLiteralStringTemplateEntry
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtPsiUtil
import org.jetbrains.kotlin.psi.KtStringTemplateExpression
import org.jetbrains.kotlin.psi.KtValueArgument
import org.jetbrains.kotlin.psi.psiUtil.getParentOfType
import org.jetbrains.kotlin.psi.psiUtil.parents

/**
 * Checks string literals and templates passed directly to known Compose display arguments.
 *
 * Matching uses the call's simple name and argument name or index, so the rule also works without
 * type resolution. Use `additionalDisplayArguments` to cover a project's own components.
 */
public class ComposeHardcodedDisplayStringRule(
    config: Config,
) : Rule(
    config,
    "Prevents hardcoded display strings in production Compose code.",
) {
    public companion object {
        public const val RULE_NAME: String = "ComposeHardcodedDisplayString"

        private const val PATH_SEPARATOR = '/'
        private const val SOURCE_DIRECTORY = "src"
        private val sourceRoots = setOf("kotlin", "java")
        private const val ANDROID_TEST_SOURCE_SET_PREFIX = "androidTest"
        private const val TEST_SOURCE_SET_PREFIX = "test"
        private const val TEST_SOURCE_SET_SUFFIX = "Test"
    }

    override val ruleName: RuleName = RuleName(RULE_NAME)

    private val composeDisplayArguments = mapOf(
        "BasicText" to setOf("text", "0"),
        "Icon" to setOf("contentDescription", "1"),
        "Image" to setOf("contentDescription", "1"),
        "OutlinedTextField" to setOf("value", "0"),
        "Text" to setOf("text", "0"),
        "TextField" to setOf("value", "0"),
    )

    @Configuration("Additional display arguments written as `Call:parameter` or `Call:zeroBasedIndex`.")
    private val additionalDisplayArguments: Map<String, Set<String>> by config(emptyList<String>()) { entries ->
        entries.map { entry ->
            val parts = entry.split(':')
            require(parts.size == 2 && parts.all(String::isNotBlank)) {
                "Write each display argument as `Call:parameter` or `Call:zeroBasedIndex`, got `$entry`."
            }
            parts[0] to parts[1]
        }.groupBy({ it.first }, { it.second }).mapValues { (_, arguments) -> arguments.toSet() }
    }

    override fun visitStringTemplateExpression(expression: KtStringTemplateExpression) {
        super.visitStringTemplateExpression(expression)

        if (expression.shouldReportHardcodedDisplayString()) {
            report(
                Finding(
                    entity = Entity.from(expression),
                    message = "Use string resources instead of hardcoded Compose display strings.",
                ),
            )
        }
    }

    private fun KtStringTemplateExpression.containsLiteralText(): Boolean = entries.any { entry ->
        when (entry) {
            is KtLiteralStringTemplateEntry -> entry.text.isNotBlank()
            is KtEscapeStringTemplateEntry -> entry.unescapedValue.isNotBlank()
            else -> false
        }
    }

    private fun KtCallExpression.isDisplayTextCall(argument: KtValueArgument): Boolean {
        val callee = (calleeExpression as? KtNameReferenceExpression)?.getReferencedName() ?: return false
        val argumentKey = argument.getArgumentName()?.asName?.identifier
            ?: valueArguments.indexOf(argument).toString()

        return argumentKey in composeDisplayArguments[callee].orEmpty() ||
            argumentKey in additionalDisplayArguments[callee].orEmpty()
    }

    private fun KtStringTemplateExpression.shouldReportHardcodedDisplayString(): Boolean {
        if (!containsLiteralText()) return false
        val argument = getParentOfType<KtValueArgument>(strict = true) ?: return false
        val call = argument.parent?.parent as? KtCallExpression ?: return false

        return KtPsiUtil.deparenthesize(argument.getArgumentExpression()) === this &&
            call.isDisplayTextCall(argument) &&
            !isInTestPath(this) &&
            !isInPreviewFunction(this)
    }

    private fun isInPreviewFunction(expression: KtStringTemplateExpression): Boolean =
        expression.parents.filterIsInstance<KtNamedFunction>().any { function ->
            function.annotationEntries.any { annotation -> annotation.shortName?.asString() == "Preview" }
        }

    /**
     * Whether the file sits in a test source set: the directory between `src` and `kotlin` or `java`
     * is `test`, `androidTest` or a per-variant form of either, or ends in `Test` as every Kotlin
     * Multiplatform test source set does (`commonTest`, `jvmTest`, `androidHostTest`). Anchoring on
     * the `kotlin` or `java` root keeps a checkout under `src/test-project` or a package named `src` from being read
     * as the source set.
     */
    private fun isInTestPath(expression: KtStringTemplateExpression): Boolean {
        val segments = expression.containingKtFile.virtualFilePath.split(PATH_SEPARATOR)
        val sourceIndex = (0 until segments.size - 2).lastOrNull { index ->
            segments[index] == SOURCE_DIRECTORY && segments[index + 2] in sourceRoots
        } ?: return false
        return isTestSourceSet(segments[sourceIndex + 1])
    }

    private fun isTestSourceSet(name: String): Boolean = name.startsWith(TEST_SOURCE_SET_PREFIX) ||
        name.startsWith(ANDROID_TEST_SOURCE_SET_PREFIX) ||
        name.endsWith(TEST_SOURCE_SET_SUFFIX)
}
