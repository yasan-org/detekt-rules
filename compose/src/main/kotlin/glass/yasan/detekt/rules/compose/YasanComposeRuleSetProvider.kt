package glass.yasan.detekt.rules.compose

import dev.detekt.api.RuleName
import dev.detekt.api.RuleSet
import dev.detekt.api.RuleSetId
import dev.detekt.api.RuleSetProvider

public class YasanComposeRuleSetProvider : RuleSetProvider {

    override val ruleSetId: RuleSetId = RuleSetId(RULE_SET_ID)

    override fun instance(): RuleSet = RuleSet(
        id = ruleSetId,
        rules = mapOf(
            RuleName(ComposeHardcodedDisplayStringRule.RULE_NAME) to ::ComposeHardcodedDisplayStringRule,
            RuleName(ModifierArgumentLastRule.RULE_NAME) to ::ModifierArgumentLastRule,
            RuleName(NoPublicMutableComposeStateRule.RULE_NAME) to ::NoPublicMutableComposeStateRule,
        ),
    )

    public companion object {
        public const val RULE_SET_ID: String = "yasan-compose"
    }
}
