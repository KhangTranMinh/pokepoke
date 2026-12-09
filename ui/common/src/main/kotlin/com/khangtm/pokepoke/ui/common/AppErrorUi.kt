package com.khangtm.pokepoke.ui.common

import androidx.annotation.StringRes
import com.khangtm.pokepoke.core.common.AppError
import com.khangtm.pokepoke.ui.translation.R

@StringRes
internal fun AppError.titleRes(): Int = when (this) {
    AppError.NoConnection -> R.string.ui_error_no_connection_title
    AppError.NotFound -> R.string.ui_error_not_found_title
    is AppError.Server -> serverStrings(errorCode)?.titleRes ?: R.string.ui_error_server_title
    is AppError.Unknown -> R.string.ui_error_unknown_title
}

@StringRes
internal fun AppError.messageRes(): Int = when (this) {
    AppError.NoConnection -> R.string.ui_error_no_connection_message
    AppError.NotFound -> R.string.ui_error_not_found_message
    is AppError.Server -> serverStrings(errorCode)?.messageRes ?: R.string.ui_error_server_message
    is AppError.Unknown -> R.string.ui_error_unknown_message
}

private class ErrorStrings(@StringRes val titleRes: Int, @StringRes val messageRes: Int)

/** Texts of the backend error codes (backend `docs/api.md` §7); null for a null or unknown code. */
private fun serverStrings(errorCode: String?): ErrorStrings? = when (errorCode) {
    "rate_limited" -> ErrorStrings(R.string.error_rate_limited_title, R.string.error_rate_limited_message)
    "upstream_unavailable" ->
        ErrorStrings(R.string.error_upstream_unavailable_title, R.string.error_upstream_unavailable_message)
    "not_ready" -> ErrorStrings(R.string.error_not_ready_title, R.string.error_not_ready_message)
    "internal_error" -> ErrorStrings(R.string.error_internal_error_title, R.string.error_internal_error_message)
    "unauthorized" -> ErrorStrings(R.string.error_unauthorized_title, R.string.error_unauthorized_message)
    "favourite_limit_reached" ->
        ErrorStrings(R.string.error_favourite_limit_reached_title, R.string.error_favourite_limit_reached_message)
    "invalid_google_token" ->
        ErrorStrings(R.string.error_invalid_google_token_title, R.string.error_invalid_google_token_message)
    "account_conflict" -> ErrorStrings(R.string.error_account_conflict_title, R.string.error_account_conflict_message)
    else -> null
}

/** Format arguments of [messageRes]: `Server` without a known error code passes its HTTP code. */
private fun AppError.messageArgs(): List<Any> = when (this) {
    is AppError.Server -> if (serverStrings(errorCode) != null) emptyList() else listOf(code)
    else -> emptyList()
}

/** Server `errorCode`s are mapped to translated text. */
fun AppError.titleText(): UiText = UiText.Res(titleRes())

/** Server `errorCode`s are mapped to translated text; the server's own `message` is never shown (api.md §8). */
fun AppError.messageText(): UiText = UiText.Res(messageRes(), messageArgs())

fun AppError.toUiMessage(): UiMessage = UiMessage(messageText())
