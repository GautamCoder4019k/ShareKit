package io.github.gautamcoder4019k.sharekit.core.flow

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onEach

fun <T> Flow<T>.safeCatch(action: suspend FlowCollector<T>.(cause: Throwable) -> Unit = {}): Flow<T> =
    catch { cause ->
        println("ShareKit: ${cause.message}")
        action(cause)
    }

inline fun <T> Flow<T>.onEachCatching(crossinline action: suspend (value: T) -> Unit): Flow<T> =
    onEach { value -> runSafeIgnore { action(value) } }

inline fun <R> runSafeIgnore(block: () -> R): R? =
    try {
        block()
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        null
    }

fun <T> Result<T>.rethrowCancellation(): Result<T> =
    onFailure { if (it is CancellationException) throw it }
