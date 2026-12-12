package glass.yasan.detekt.rules.compose

import dev.detekt.api.RuleName
import dev.detekt.api.RuleSetProvider
import java.util.ServiceLoader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class YasanComposeRuleSetProviderTest {

    @Test
    fun givenTheServiceFile_whenLoadingProviders_thenFindsTheRuleSet() {
        // when
        val providers = ServiceLoader.load(RuleSetProvider::class.java).toList()

        // then
        assertTrue(providers.any { provider -> provider is YasanComposeRuleSetProvider })
    }

    @Test
    fun givenTheProvider_whenCreatingTheRuleSet_thenItHoldsItsRules() {
        // when
        val ruleSet = YasanComposeRuleSetProvider().instance()

        // then
        assertEquals(YasanComposeRuleSetProvider.RULE_SET_ID, ruleSet.id.value)
        assertEquals(
            setOf(
                RuleName(ComposeHardcodedDisplayStringRule.RULE_NAME),
                RuleName(ModifierArgumentLastRule.RULE_NAME),
                RuleName(NoPublicMutableComposeStateRule.RULE_NAME),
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
            ${YasanComposeRuleSetProvider.RULE_SET_ID}:
              ${ComposeHardcodedDisplayStringRule.RULE_NAME}:
                active: true
              ${ModifierArgumentLastRule.RULE_NAME}:
                active: true
              ${NoPublicMutableComposeStateRule.RULE_NAME}:
                active: true
            """.trimIndent(),
            config.trim(),
        )
    }
}
