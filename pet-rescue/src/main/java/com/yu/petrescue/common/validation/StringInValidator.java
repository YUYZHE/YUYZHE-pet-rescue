package com.yu.petrescue.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.util.StringUtils;

public class StringInValidator implements ConstraintValidator<StringIn, String> {

    private Set<String> values;

    private boolean ignoreCase;

    @Override
    public void initialize(StringIn annotation) {
        this.ignoreCase = annotation.ignoreCase();
        this.values = Arrays.stream(annotation.values())
                .map(value -> ignoreCase ? value.toLowerCase() : value)
                .collect(Collectors.toSet());
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (!StringUtils.hasText(value)) {
            return true;
        }
        String checkedValue = ignoreCase ? value.toLowerCase() : value;
        return values.contains(checkedValue);
    }
}
