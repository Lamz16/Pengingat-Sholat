package com.lamz.presentation.common

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource
import com.lamz.R
import com.lamz.domain.model.AppError

@Immutable
sealed interface UiText {
    @Immutable
    data class StringResource(
        @param:StringRes val resId: Int,
        val args: List<Any> = emptyList(),
    ) : UiText

    @Immutable
    data class DynamicString(val value: String) : UiText

    @Composable
    fun asString(): String = when (this) {
        is DynamicString -> value
        is StringResource -> if (args.isEmpty()) {
            stringResource(id = resId)
        } else {
            stringResource(id = resId, *args.toTypedArray())
        }
    }

    fun asString(context: Context): String = when (this) {
        is DynamicString -> value
        is StringResource -> if (args.isEmpty()) {
            context.getString(resId)
        } else {
            context.getString(resId, *args.toTypedArray())
        }
    }
}

fun AppError.toUiText(): UiText = when (this) {
    AppError.Network.NoInternet -> UiText.StringResource(R.string.error_no_internet)
    AppError.Network.Timeout -> UiText.StringResource(R.string.error_timeout)
    AppError.Network.Unauthorized -> UiText.StringResource(R.string.error_unauthorized)
    AppError.Network.Forbidden -> UiText.StringResource(R.string.error_forbidden)
    AppError.Network.NotFound -> UiText.StringResource(R.string.error_not_found)
    AppError.Network.ServerError -> UiText.StringResource(R.string.error_server)
    AppError.Network.Serialization -> UiText.StringResource(R.string.error_serialization)
    AppError.Network.EmptyResponse -> UiText.StringResource(R.string.error_empty_response)
    is AppError.Network.Unknown -> UiText.StringResource(R.string.error_unknown)
    AppError.Local.DiskFull -> UiText.StringResource(R.string.error_local_disk_full)
    AppError.Local.NotFound -> UiText.StringResource(R.string.error_local_not_found)
    AppError.Local.Corrupted -> UiText.StringResource(R.string.error_local_corrupted)
    AppError.Validation.EmptyProvince -> UiText.StringResource(R.string.error_validation_empty_province)
    AppError.Validation.EmptyLocation -> UiText.StringResource(R.string.error_validation_empty_location)
    AppError.LocationNotConfigured -> UiText.StringResource(R.string.error_location_not_configured)
}
