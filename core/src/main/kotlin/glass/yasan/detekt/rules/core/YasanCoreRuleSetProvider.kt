package glass.yasan.detekt.rules.core

import dev.detekt.api.RuleName
import dev.detekt.api.RuleSet
import dev.detekt.api.RuleSetId
import dev.detekt.api.RuleSetProvider

public class YasanCoreRuleSetProvider : RuleSetProvider {

    override val ruleSetId: RuleSetId = RuleSetId(RULE_SET_ID)

    override fun instance(): RuleSet = RuleSet(
        id = ruleSetId,
        rules = mapOf(
            RuleName(PlatformSourceSetFileSuffixRule.RULE_NAME) to ::PlatformSourceSetFileSuffixRule,
            RuleName(TestFunctionNamingRule.RULE_NAME) to ::TestFunctionNamingRule,
            RuleName(TestGivenWhenThenCommentsRule.RULE_NAME) to ::TestGivenWhenThenCommentsRule,
        ),
    )

    public companion object {
        public const val RULE_SET_ID: String = "yasan"
    }
}
