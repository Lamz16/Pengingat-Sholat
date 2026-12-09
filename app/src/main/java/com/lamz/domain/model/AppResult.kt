package com.lamz.domain.model

sealed interface AppResult<out T, out E : AppError> {
    data class Success<out T>(val data: T) : AppResult<T, Nothing>
    data class Error<out E : AppError>(val error: E) : AppResult<Nothing, E>
}

sealed interface AppError {
    sealed interface Network : AppError {
        data object NoInternet : Network
        data object Timeout : Network
        data object Unauthorized : Network
        data object Forbidden : Network
        data object NotFound : Network
        data object ServerError : Network
        data object Serialization : Network
        data object EmptyResponse : Network
        data class Unknown(val code: Int? = null) : Network
    }

    sealed interface Local : AppError {
        data object DiskFull : Local
        data object NotFound : Local
        data object Corrupted : Local
    }

    sealed interface Validation : AppError {
        data object EmptyProvince : Validation
        data object EmptyLocation : Validation
    }

    data object LocationNotConfigured : AppError
}

inline fun <T, E : AppError, R> AppResult<T, E>.map(
    transform: (T) -> R,
): AppResult<R, E> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Error -> this
}

inline fun <T, E : AppError, R> AppResult<T, E>.fold(
    onSuccess: (T) -> R,
    onFailure: (E) -> R,
): R = when (this) {
    is AppResult.Success -> onSuccess(data)
    is AppResult.Error -> onFailure(error)
}
