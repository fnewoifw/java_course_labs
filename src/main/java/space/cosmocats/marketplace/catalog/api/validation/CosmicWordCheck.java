package space.cosmocats.marketplace.catalog.api.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import space.cosmocats.marketplace.catalog.domain.SpaceVocabulary;

/** The text must mention something cosmic: star, galaxy, comet... (see {@link SpaceVocabulary}). */
@Documented
@Constraint(validatedBy = CosmicWordCheck.Validator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface CosmicWordCheck {

    String message() default "must mention something cosmic (star, galaxy, comet...)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /** Blank values pass: {@code @NotBlank} reports them, so the client does not get two errors for one field. */
    class Validator implements ConstraintValidator<CosmicWordCheck, String> {
        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            return value == null || value.isBlank() || SpaceVocabulary.mentionedIn(value);
        }
    }
}
