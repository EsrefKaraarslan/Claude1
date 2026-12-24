package com.turkcedinle.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.turkcedinle.R
import com.turkcedinle.megabytes
import com.turkcedinle.phone.Models.Reason
import com.turkcedinle.phone.Models.Setup
import com.turkcedinle.text

/** İlk açılış: konuşma tanıma dosyaları bir kez iner. */
@Composable
fun SetupScreen(
    setup: Setup,
    totalBytes: Long,
    started: Boolean,
    metered: Boolean,
    lowMemory: Boolean,
    onDownload: () -> Unit,
    onPause: () -> Unit,
) {
    Page {
        Title()
        Panel(stringResource(R.string.setup_title)) {
            Body(stringResource(R.string.setup_body, totalBytes.megabytes()))
            if (lowMemory) Body(stringResource(R.string.setup_low_memory))
            when (setup) {
                is Setup.Downloading -> {
                    LinearProgressIndicator(
                        progress = { if (setup.total > 0) setup.done.toFloat() / setup.total else 0f },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 8.dp),
                    )
                    Text(
                        setup.text(LocalContext.current.resources),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Body(stringResource(R.string.setup_keep_going))
                    OutlinedButton(onClick = onPause, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.setup_pause))
                    }
                }

                Setup.Tuning -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth().heightIn(min = 8.dp))
                    Text(
                        stringResource(R.string.prepare_tuning),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                else -> {
                    if (setup is Setup.Failed) ErrorNote(stringResource(setup.reason.message()))
                    if (metered) Body(stringResource(R.string.setup_metered, totalBytes.megabytes()))
                    Button(onClick = onDownload, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(
                            stringResource(
                                when {
                                    setup is Setup.Failed -> R.string.setup_retry
                                    started -> R.string.setup_resume
                                    else -> R.string.setup_download
                                },
                            ),
                        )
                    }
                }
            }
        }
        Panel(stringResource(R.string.info_title)) {
            Body(stringResource(R.string.info_free))
            Body(stringResource(R.string.info_privacy))
        }
    }
}

private fun Reason.message() = when (this) {
    Reason.NO_SPACE -> R.string.setup_no_space
    Reason.DOWNLOAD -> R.string.setup_failed
    Reason.BROKEN -> R.string.setup_broken
}

@Preview(showBackground = true, heightDp = 780)
@Composable
private fun SetupPreview() = AppTheme {
    SetupScreen(Setup.Downloading(295_000_000, 682_000_000, offline = false), 682_000_000, started = true, metered = false, lowMemory = false, {}, {})
}
