package space.cosmocats.marketplace.shared.domain;

import java.util.Objects;

/**
 * The input was well-formed, but the domain refused it (zero price, empty order, forbidden status change...).
 * The API answers with 422 and the {@link BusinessRule#code() rule code}.
 */
public class BusinessRuleViolationException extends RuntimeException {

    private final BusinessRule rule;

    public BusinessRuleViolationException(BusinessRule rule, String message) {
        super(message);
        this.rule = Objects.requireNonNull(rule, "rule");
    }

    public BusinessRule rule() {
        return rule;
    }
}
