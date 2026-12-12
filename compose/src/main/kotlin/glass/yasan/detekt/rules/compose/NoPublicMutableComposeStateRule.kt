package glass.yasan.detekt.rules.compose

import dev.detekt.api.Config
import dev.detekt.api.Configuration
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import dev.detekt.api.RuleName
import dev.detekt.api.config
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtClassBody
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtUserType
import org.jetbrains.kotlin.psi.psiUtil.visibilityModifierType
import org.jetbrains.kotlin.psi.psiUtil.visibilityModifierTypeOrDefault

/**
 * Requires Compose state held in a class to be writable only from inside that class.
 *
 * Two shapes let a caller write the state from outside: a `var` delegated to `mutableStateOf(...)` that is
 * neither `private` nor has a `private set`, and a property that holds the state object itself, such as
 * `val items = mutableStateListOf<Item>()`. The second is accepted when it declares a read-only type, as in
 * `val items: List<Item> = mutableStateListOf()`. An `override` is skipped, since the supertype decides what
 * it exposes.
 */
public class NoPublicMutableComposeStateRule(
    config: Config,
) : Rule(
    config,
    "Requires class level Compose state to be private or to have a private setter.",
) {
    @Configuration("Names of the functions that create writable Compose state.")
    private val stateFactoryNames: List<String> by config(
        listOf(
            "mutableDoubleStateOf",
            "mutableFloatStateOf",
            "mutableIntStateOf",
            "mutableLongStateOf",
            "mutableStateListOf",
            "mutableStateMapOf",
            "mutableStateOf",
            "mutableStateSetOf",
        ),
    )

    @Configuration("Simple names of the declared types through which a caller can write the state.")
    private val writableTypeNames: List<String> by config(
        listOf(
            "MutableDoubleState",
            "MutableFloatState",
            "MutableIntState",
            "MutableList",
            "MutableLongState",
            "MutableMap",
            "MutableSet",
            "MutableState",
            "SnapshotStateList",
            "SnapshotStateMap",
            "SnapshotStateSet",
        ),
    )

    override val ruleName: RuleName = RuleName(RULE_NAME)

    override fun visitProperty(property: KtProperty) {
        super.visitProperty(property)

        if (!property.isVisibleClassProperty()) return
        val message = when {
            property.delegatesToWritableState() ->
                "Make `${property.name}` private or add `private set`; Compose state must not be writable from outside."

            property.exposesStateObject() ->
                "Make `${property.name}` private or declare a read-only type for it; " +
                    "Compose state must not be writable from outside."

            else -> return
        }
        report(Finding(entity = Entity.from(property), message = message))
    }

    private fun KtProperty.isVisibleClassProperty(): Boolean = parent is KtClassBody &&
        !hasModifier(KtTokens.OVERRIDE_KEYWORD) &&
        visibilityModifierTypeOrDefault() != KtTokens.PRIVATE_KEYWORD

    private fun KtProperty.delegatesToWritableState(): Boolean = isVar &&
        setter?.visibilityModifierType() != KtTokens.PRIVATE_KEYWORD &&
        delegateExpression.createsState()

    private fun KtProperty.exposesStateObject(): Boolean {
        val declaredType = typeReference?.typeElement
        val isWritableType = declaredType == null ||
            (declaredType as? KtUserType)?.referencedName in writableTypeNames
        return isWritableType && initializer.createsState()
    }

    private fun KtExpression?.createsState(): Boolean =
        (this as? KtCallExpression)?.calleeExpression?.text in stateFactoryNames

    public companion object {
        public const val RULE_NAME: String = "NoPublicMutableComposeState"
    }
}
