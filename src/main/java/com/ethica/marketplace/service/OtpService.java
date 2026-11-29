package com.ethica.marketplace.service;

import com.ethica.marketplace.entity.OtpVerification;
import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.entity.enums.OtpPurpose;

public interface OtpService {

    // generates a code, stores its hash, emails it to the user
    void issueOtp(User user, OtpPurpose purpose);

    // generates a code, stores its hash, emails it to an explicit address (e.g. pending new email)
    void issueOtpToEmail(User user, String targetEmail, OtpPurpose purpose);

    // validates the latest unused OTP for (user, purpose), marks it used, returns it.
    // Throws InvalidOtpException on wrong/expired/exhausted code.
    OtpVerification validateAndConsume(User user, String rawCode, OtpPurpose purpose);

    // Validates a code without an email identifier, for password reset forms
    // where possession of the emailed code identifies the account.
    OtpVerification validateAndConsume(String rawCode, OtpPurpose purpose);
}
