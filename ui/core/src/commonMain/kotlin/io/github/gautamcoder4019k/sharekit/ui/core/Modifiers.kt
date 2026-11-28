package io.github.gautamcoder4019k.sharekit.ui.core

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

private class DebounceGate(private val interval: Duration) {
    private var last: TimeSource.Monotonic.ValueTimeMark? = null

    fun tryPass(): Boolean {
        val now = TimeSource.Monotonic.markNow()
        val previous = last
        if (previous != null && previous.elapsedNow() < interval) return false
        last = now
        return true
    }
}

@Composable
fun rememberDebounceAction(interval: Duration = 500.milliseconds, action: () -> Unit): () -> Unit {
    val gate = remember(interval) { DebounceGate(interval) }
    val currentAction by rememberUpdatedState(action)
    return remember(gate) { { if (gate.tryPass()) currentAction() } }
}

@Composable
fun Modifier.debounceClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    interval: Duration = 500.milliseconds,
    onClick: () -> Unit,
): Modifier = clickable(
    enabled = enabled,
    onClickLabel = onClickLabel,
    role = role,
    onClick = rememberDebounceAction(interval, onClick),
)

inline fun Modifier.ifTrue(condition: Boolean, block: Modifier.() -> Modifier): Modifier =
    if (condition) block() else this

inline fun <T : Any> Modifier.ifNotNull(value: T?, block: Modifier.(T) -> Modifier): Modifier =
    if (value != null) block(value) else this
