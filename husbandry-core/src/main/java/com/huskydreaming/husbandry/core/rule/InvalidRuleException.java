package com.huskydreaming.husbandry.core.rule;

import lombok.Getter;

/**
 * A rule whose value can't work, such as a chance above 1. Its message is the rule's name followed by the problem, and
 * the problem alone lets a settings file name the setting the value came from instead.
 */
@Getter
public final class InvalidRuleException extends IllegalArgumentException {

    /** The rule's name, as the rules call it. */
    private final String rule;
    /** What is wrong with its value, such as "must be from 0 to 1, but was 1.5". */
    private final String problem;

    public InvalidRuleException(String rule, String problem) {
        super(rule + " " + problem);
        this.rule = rule;
        this.problem = problem;
    }
}
