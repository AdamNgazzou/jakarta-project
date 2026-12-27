package com.course.library.service;

import com.course.library.dto.LoanPolicyDTO;
import com.course.library.dto.LoanPolicyForm;
import com.course.library.dto.SessionUser;
import com.course.library.model.LoanPolicy;
import com.course.library.repository.LoanPolicyRepository;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Validator;

/** Loan period and loan limit. New loans use the policy in force when they are created. */
@Stateless
public class PolicyService {

    @Inject
    private LoanPolicyRepository policyRepository;

    @Inject
    private Validator validator;

    public PolicyService() {
    }

    public PolicyService(LoanPolicyRepository policyRepository, Validator validator) {
        this.policyRepository = policyRepository;
        this.validator = validator;
    }

    public LoanPolicyDTO current() {
        LoanPolicy policy = policyRepository.findCurrent();
        if (policy == null) {
            policy = new LoanPolicy();
        }
        return new LoanPolicyDTO(policy.getLoanDays(), policy.getMaxActiveLoans());
    }

    @Transactional
    public LoanPolicyDTO update(SessionUser actor, LoanPolicyForm form) {
        Authz.requireAdmin(actor);
        Validations.check(validator, form);
        LoanPolicy policy = policyRepository.findCurrent();
        if (policy == null) {
            policy = new LoanPolicy(form.loanDays(), form.maxActiveLoans());
            policyRepository.save(policy);
        } else {
            policy.setLoanDays(form.loanDays());
            policy.setMaxActiveLoans(form.maxActiveLoans());
        }
        return new LoanPolicyDTO(policy.getLoanDays(), policy.getMaxActiveLoans());
    }
}
