package space.cosmocats.marketplace.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import space.cosmocats.marketplace.shared.domain.BusinessRule;
import space.cosmocats.marketplace.shared.domain.BusinessRuleViolationException;

public final class RuleAssertions {

    private RuleAssertions() {
    }

    public static void assertViolates(BusinessRule rule, ThrowingCallable call) {
        assertThatThrownBy(call)
                .isInstanceOfSatisfying(BusinessRuleViolationException.class,
                        e -> assertThat(e.rule()).isEqualTo(rule));
    }
}
