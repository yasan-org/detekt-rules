package glass.yasan.detekt.rules.core

import dev.detekt.api.RuleName
import dev.detekt.api.RuleSetProvider
import java.util.ServiceLoader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class YasanCoreRuleSetProviderTest {

    @Test
    fun givenTheServiceFile_whenLoadingProviders_thenFindsTheRuleSet() {
        // when
        val providers = ServiceLoader.load(RuleSetProvider::class.java).toList()

        // then
        assertTrue(providers.any { provider -> provider is YasanCoreRuleSetProvider })
    }

    @Test
    fun givenTheProvider_whenCreatingTheRuleSet_thenItHoldsItsRules() {
        // when
        val ruleSet = YasanCoreRuleSetProvider().instance()

        // then
        assertEquals(YasanCoreRuleSetProvider.RULE_SET_ID, ruleSet.id.value)
        assertEquals(
            setOf(
                RuleName(PlatformSourceSetFileSuffixRule.RULE_NAME),
                RuleName(TestFunctionNamingRule.RULE_NAME),
                RuleName(TestGivenWhenThenCommentsRule.RULE_NAME),
            ),
            ruleSet.rules.keys,
        )
    }

    @Test
    fun givenTheBundledConfig_whenReadingIt_thenItSwitchesOnTheRulesByTheirIds() {
        // when
        val config = assertNotNull(javaClass.getResource("/config/config.yml")).readText()

        // then
        assertEquals(
            """
            ${YasanCoreRuleSetProvider.RULE_SET_ID}:
              ${PlatformSourceSetFileSuffixRule.RULE_NAME}:
                active: true
              ${TestFunctionNamingRule.RULE_NAME}:
                active: true
              ${TestGivenWhenThenCommentsRule.RULE_NAME}:
                active: true
            """.trimIndent(),
            config.trim(),
        )
    }
}
