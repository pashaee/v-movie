package com.example.v_movie.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.v_movie.R

private val PROGRESS_SIZE = 20.dp
private const val PROGRESS_STROKE_WIDTH = 2

/**
 * Footer of the movie grid: shows the pagination spinner or an inline retry button
 * when loading the next page failed (already loaded items stay untouched).
 */
@Composable
fun GridFooter(
    isAppending: Boolean,
    appendError: Boolean,
    onRetryAppend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!isAppending && !appendError) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (isAppending) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(PROGRESS_SIZE),
                    strokeWidth = PROGRESS_STROKE_WIDTH.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.state_loading_more),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        } else {
            Text(
                text = stringResource(R.string.append_error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = onRetryAppend) {
                Text(text = stringResource(R.string.action_retry))
            }
        }
    }
}
