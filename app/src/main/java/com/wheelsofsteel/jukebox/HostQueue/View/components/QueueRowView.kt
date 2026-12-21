package com.wheelsofsteel.jukebox.HostQueue.View.components

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.wheelsofsteel.jukebox.HostQueue.Model.HostQueueItem
import com.wheelsofsteel.jukebox.R
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * One queue row: drag handle, title and who added it, score, and up/down buttons, and below the title the host's "Play next" and "Remove" buttons.
 * Dragging is not the only way to reorder (WCAG 2.5.7): the buttons do the same. [onMove] gets the new index.
 */
@Composable
fun QueueRowView(item: HostQueueItem, index: Int, lastIndex: Int, onMove: (Int) -> Unit, onRemove: () -> Unit, onPinToNext: () -> Unit, modifier: Modifier = Modifier) {
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var rowHeight by remember { mutableIntStateOf(1) }
    val moveUp = stringResource(R.string.queue_move_up)
    val moveDown = stringResource(R.string.queue_move_down)
    val pinLabel = stringResource(R.string.queue_pin_next_description, item.title)
    val removeLabel = stringResource(R.string.queue_remove_description, item.title)
    val handleLabel = stringResource(R.string.queue_drag_handle, item.title)
    Row(
        modifier
            .heightIn(min = 64.dp)
            .onSizeChanged { rowHeight = it.height }
            .offset { IntOffset(0, dragOffset.roundToInt()) }
            .zIndex(if (dragOffset != 0f) 1f else 0f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(48.dp)
                .semantics { contentDescription = handleLabel }
                .pointerInput(item.id, index) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            val steps = (dragOffset / rowHeight).roundToInt()
                            dragOffset = 0f
                            if (steps != 0) onMove((index + steps).coerceIn(0, lastIndex))
                        },
                        onDragCancel = { dragOffset = 0f },
                    ) { change, amount -> change.consume(); dragOffset += amount }
                },
            contentAlignment = Alignment.Center,
        ) { GripIcon(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)) }
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis) // a long title must not push the buttons off the row
            Text(
                stringResource(R.string.queue_row_subtitle, item.artist, item.addedBy),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onPinToNext, enabled = index > 0, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = pinLabel }) {
                    Text(stringResource(R.string.queue_pin_next), maxLines = 1)
                }
                TextButton(onClick = onRemove, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = removeLabel }) {
                    Text(stringResource(R.string.queue_remove), maxLines = 1)
                }
            }
        }
        // Just the number on screen (the long "0 votes" label squeezed the title); TalkBack still hears the full "N votes".
        val scoreLabel = pluralStringResource(R.plurals.queue_score, abs(item.score), item.score)
        Text(
            item.score.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 32.dp).semantics { contentDescription = scoreLabel },
        )
        TextButton(onClick = { onMove(index - 1) }, enabled = index > 0, modifier = Modifier.size(48.dp)) {
            ChevronIcon(up = true, color = MaterialTheme.colorScheme.onBackground.copy(alpha = if (index > 0) 1f else 0.38f), Modifier.semantics { contentDescription = moveUp })
        }
        TextButton(onClick = { onMove(index + 1) }, enabled = index < lastIndex, modifier = Modifier.size(48.dp)) {
            ChevronIcon(up = false, color = MaterialTheme.colorScheme.onBackground.copy(alpha = if (index < lastIndex) 1f else 0.38f), Modifier.semantics { contentDescription = moveDown })
        }
    }
}
