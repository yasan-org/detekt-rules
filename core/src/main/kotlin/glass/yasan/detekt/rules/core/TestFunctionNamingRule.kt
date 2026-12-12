package glass.yasan.detekt.rules.core

import dev.detekt.api.Config
import dev.detekt.api.Configuration
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import dev.detekt.api.RuleName
import dev.detekt.api.config
import org.jetbrains.kotlin.psi.KtNamedFunction

/**
 * Requires test function names to match a pattern, `givenX_whenY_thenZ` by default.
 *
 * Only functions carrying one of `testAnnotationNames` are checked, in any source set, so helpers in a
 * test class keep their own names. Use detekt's `includes` and `excludes` to limit the rule to some paths.
 */
public class TestFunctionNamingRule(
    config: Config,
) : Rule(
    config,
    "Requires test function names to match the configured pattern, givenX_whenY_thenZ by default.",
) {
    @Configuration("Regular expression the whole name of a test function must match.")
    private val functionPattern: Regex by config(
        "^given[A-Za-z0-9]+_when[A-Za-z0-9]+_then[A-Za-z0-9]+$",
    ) { pattern -> pattern.toRegex() }

    @Configuration("Simple names of the annotations that mark a test function.")
    private val testAnnotationNames: List<String> by config(listOf("Test", "ParameterizedTest"))

    override val ruleName: RuleName = RuleName(RULE_NAME)

    override fun visitNamedFunction(function: KtNamedFunction) {
        super.visitNamedFunction(function)

        if (!function.isTestFunction()) return
        val name = function.name ?: return

        if (!name.matches(functionPattern)) {
            report(
                Finding(
                    entity = Entity.from(function),
                    message = "Rename this test: `$name` does not match `${functionPattern.pattern}`.",
                ),
            )
        }
    }

    private fun KtNamedFunction.isTestFunction(): Boolean = annotationEntries.any { annotation ->
        annotation.shortName?.asString() in testAnnotationNames
    }

    public companion object {
        public const val RULE_NAME: String = "TestFunctionNaming"
    }
}
