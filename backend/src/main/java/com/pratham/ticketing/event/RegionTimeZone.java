package com.pratham.ticketing.event;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.ZoneId;

/**
 * An IANA region such as Asia/Kolkata or Europe/London. Fixed offsets ("+05:30", "Etc/GMT-5") and
 * abbreviations ("IST") are refused: they can't follow daylight-saving changes, and abbreviations are ambiguous.
 */
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = RegionTimeZone.Validator.class)
public @interface RegionTimeZone {

    String message() default "must be a region time zone such as Asia/Kolkata";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<RegionTimeZone, String> {

        @Override
        public boolean isValid(String zone, ConstraintValidatorContext context) {
            return isRegion(zone);
        }

        static boolean isRegion(String zone) {
            return zone != null
                    && zone.contains("/")
                    && !zone.startsWith("Etc/")
                    && !zone.startsWith("SystemV/")
                    && ZoneId.getAvailableZoneIds().contains(zone);
        }
    }
}
