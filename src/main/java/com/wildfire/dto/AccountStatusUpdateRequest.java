package com.wildfire.dto;

import com.wildfire.model.AccountStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for changing a user's account status.
 */
public class AccountStatusUpdateRequest {

    @NotNull(message = "Account status is required")
    private AccountStatus accountStatus;

    public AccountStatusUpdateRequest() {
    }

    public AccountStatusUpdateRequest(AccountStatus accountStatus) {
        this.accountStatus = accountStatus;
    }

    public AccountStatus getAccountStatus() {
        return accountStatus;
    }

    public void setAccountStatus(AccountStatus accountStatus) {
        this.accountStatus = accountStatus;
    }
}
