package com.chickenhub.shared.exception;

public class DomainRuleViolationException extends BaseException {

    public DomainRuleViolationException(String ruleViolationMessage) {
        super(ErrorCode.DOMAIN_RULE_VIOLATION, ruleViolationMessage);
    }

    public DomainRuleViolationException(ErrorCode specificErrorCode, String ruleViolationMessage) {
        super(specificErrorCode, ruleViolationMessage);
    }
}
