package glass.yasan.detekt.rules.compose

import dev.detekt.api.Config
import dev.detekt.api.Configuration
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import dev.detekt.api.RuleName
import dev.detekt.api.config
import org.jetbrains.kotlin.psi.KtCallExpression

/**
 * Requires a named `modifier` argument to be the last value argument of a call.
 *
 * This is a style choice for call sites; it says nothing about where a composable declares the parameter.
 * Calls are matched by argument name alone, so the rule works without type resolution and also covers calls
 * that are not composable. A positional modifier is never reported, and a trailing lambda is not part of the
 * value argument list, so `Foo(modifier = m) { }` is fine.
 */
public class ModifierArgumentLastRule(
    config: Config,
) : Rule(
    config,
    "Requires the named modifier argument to be the last argument of a call.",
) {
    @Configuration("Name of the argument that must come last.")
    private val argumentName: String by config("modifier")

    override val ruleName: RuleName = RuleName(RULE_NAME)

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)

        val arguments = expression.valueArgumentList?.arguments ?: return
        val modifierIndex = arguments.indexOfFirst { argument ->
            argument.getArgumentName()?.asName?.identifier == argumentName
        }

        if (modifierIndex >= 0 && modifierIndex != arguments.lastIndex) {
            report(
                Finding(
                    entity = Entity.from(arguments[modifierIndex]),
                    message = "Pass `$argumentName` as the last argument of this call.",
                ),
            )
        }
    }

    public companion object {
        public const val RULE_NAME: String = "ModifierArgumentLast"
    }
}
