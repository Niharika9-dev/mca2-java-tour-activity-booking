package com.hcl.j11.service;

import com.hcl.j11.entity.Activity;
import com.hcl.j11.entity.Operator;
import com.hcl.j11.entity.enums.UserRole;
import com.hcl.j11.exception.ForbiddenException;
import com.hcl.j11.repository.OperatorRepository;
import com.hcl.j11.security.AppUserPrincipal;
import com.hcl.j11.security.CurrentUser;
import org.springframework.stereotype.Component;

/** Resolves the operator profile of the caller and answers ownership questions. */
@Component
public class OperatorLookup {

    private final OperatorRepository operatorRepository;

    public OperatorLookup(OperatorRepository operatorRepository) {
        this.operatorRepository = operatorRepository;
    }

    public Operator require(AppUserPrincipal principal) {
        CurrentUser.require(principal);
        if (principal.getRole() != UserRole.OPERATOR) {
            throw new ForbiddenException("Only tour operators can perform this action");
        }
        return operatorRepository.findByUser_UserId(principal.getUserId())
                .orElseThrow(() -> new ForbiddenException("No operator profile is linked to this account"));
    }

    /** True when the caller is the OPERATOR who owns the activity. */
    public boolean owns(Activity activity, AppUserPrincipal principal) {
        return principal != null
                && principal.getRole() == UserRole.OPERATOR
                && activity.getOperator().getUser().getUserId().equals(principal.getUserId());
    }
}
