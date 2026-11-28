package com.example.saathi.feature.conversation.data

import com.example.saathi.core.domain.DataError
import com.example.saathi.core.domain.Result
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.serialization.ContentConvertException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.SerializationException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException

// Feature-local copy of the skill's safeCall, with a hard timeout so the fallback provider kicks in fast.
internal suspend inline fun <reified T> safeCall(
    timeoutMillis: Long,
    crossinline execute: suspend () -> HttpResponse
): Result<T, DataError.Network> = try {
    withTimeout(timeoutMillis) { responseToResult<T>(execute()) }
} catch (e: TimeoutCancellationException) {
    Result.Error(DataError.Network.REQUEST_TIMEOUT)
} catch (e: CancellationException) {
    throw e
} catch (e: UnknownHostException) {
    Result.Error(DataError.Network.NO_INTERNET)
} catch (e: ConnectException) {
    Result.Error(DataError.Network.NO_INTERNET)
} catch (e: SocketTimeoutException) {
    Result.Error(DataError.Network.REQUEST_TIMEOUT)
} catch (e: SerializationException) {
    Result.Error(DataError.Network.SERIALIZATION)
} catch (e: ContentConvertException) {
    Result.Error(DataError.Network.SERIALIZATION)
} catch (e: Exception) {
    Result.Error(DataError.Network.UNKNOWN)
}

internal suspend inline fun <reified T> responseToResult(response: HttpResponse): Result<T, DataError.Network> =
    when (response.status.value) {
        in 200..299 -> Result.Success(response.body<T>())
        400, 422 -> Result.Error(DataError.Network.BAD_REQUEST)
        401 -> Result.Error(DataError.Network.UNAUTHORIZED)
        403 -> Result.Error(DataError.Network.FORBIDDEN)
        404 -> Result.Error(DataError.Network.NOT_FOUND)
        408 -> Result.Error(DataError.Network.REQUEST_TIMEOUT)
        429 -> Result.Error(DataError.Network.TOO_MANY_REQUESTS)
        503 -> Result.Error(DataError.Network.SERVICE_UNAVAILABLE)
        in 500..599 -> Result.Error(DataError.Network.SERVER_ERROR)
        else -> Result.Error(DataError.Network.UNKNOWN)
    }
