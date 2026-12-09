package com.lamz.data.remote

import com.lamz.domain.model.AppError
import com.lamz.domain.model.AppResult
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

suspend inline fun <T> safeApiCall(
    crossinline block: suspend () -> T,
): AppResult<T, AppError.Network> = try {
    AppResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (_: SocketTimeoutException) {
    AppResult.Error(AppError.Network.Timeout)
} catch (_: IOException) {
    AppResult.Error(AppError.Network.NoInternet)
} catch (_: SerializationException) {
    AppResult.Error(AppError.Network.Serialization)
} catch (e: HttpException) {
    AppResult.Error(e.code().toNetworkError())
} catch (_: Exception) {
    AppResult.Error(AppError.Network.Unknown())
}

fun Int.toNetworkError(): AppError.Network = when (this) {
    401 -> AppError.Network.Unauthorized
    403 -> AppError.Network.Forbidden
    404 -> AppError.Network.NotFound
    in 500..599 -> AppError.Network.ServerError
    else -> AppError.Network.Unknown(code = this)
}
