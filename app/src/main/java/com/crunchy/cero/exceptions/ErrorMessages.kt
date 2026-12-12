package com.crunchy.cero.exceptions

import androidx.annotation.StringRes
import com.crunchy.cero.R
import io.github.jan.supabase.exceptions.HttpRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import java.io.IOException

@StringRes
fun Throwable.toMessageRes(): Int = when (this) {
    is EmailAlreadyInUseException -> R.string.error_email_in_use
    is InvalidCredentialsException -> R.string.error_invalid_credentials
    is UserNotFoundException -> R.string.error_user_not_found
    is UserNameTakenException -> R.string.error_username_taken
    is NotSignedInException -> R.string.error_not_signed_in
    is CannotAddSelfException -> R.string.error_cannot_add_self
    is GroupNameBlankException -> R.string.error_group_name_blank
    is InvalidEmailException -> when (reason) {
        InvalidEmailException.Reason.BLANK -> R.string.error_email_blank
        InvalidEmailException.Reason.INVALID_FORMAT -> R.string.error_email_invalid
    }
    is InvalidUserNameException -> when (reason) {
        InvalidUserNameException.Reason.BLANK -> R.string.error_username_blank
        InvalidUserNameException.Reason.TOO_SHORT -> R.string.error_username_too_short
        InvalidUserNameException.Reason.TOO_LONG -> R.string.error_username_too_long
        InvalidUserNameException.Reason.INVALID_CHARACTERS -> R.string.error_username_invalid_characters
    }
    is InvalidPasswordException -> when (reason) {
        InvalidPasswordException.Reason.TOO_SHORT -> R.string.error_password_too_short
        InvalidPasswordException.Reason.NO_LETTER -> R.string.error_password_no_letter
        InvalidPasswordException.Reason.NO_DIGIT -> R.string.error_password_no_digit
        InvalidPasswordException.Reason.TOO_WEAK -> R.string.error_password_too_weak
    }
    is InvalidExpenseException -> when (reason) {
        InvalidExpenseException.Reason.DESCRIPTION_BLANK -> R.string.error_expense_description_blank
        InvalidExpenseException.Reason.AMOUNT_NOT_POSITIVE -> R.string.error_expense_amount
        InvalidExpenseException.Reason.NO_ONE_IN_SPLIT -> R.string.error_expense_no_one
        InvalidExpenseException.Reason.SHARES_DONT_ADD_UP -> R.string.error_expense_shares_mismatch
        InvalidExpenseException.Reason.NOT_A_MEMBER -> R.string.error_expense_not_member
        InvalidExpenseException.Reason.RATE_INVALID -> R.string.error_expense_rate
    }
    is RatesUnavailableException -> R.string.error_rates_unavailable
    is UnsettledBalancesException -> R.string.error_unsettled_balances
    is ReceiptUnreadableException -> R.string.feedback_receipt_failed
    is IOException -> R.string.error_no_internet
    is HttpRequestException -> R.string.error_no_internet
    is HttpRequestTimeoutException -> R.string.error_timeout
    else -> R.string.error_unknown
}
