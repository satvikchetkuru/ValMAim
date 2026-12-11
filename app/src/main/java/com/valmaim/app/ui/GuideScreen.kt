package com.valmaim.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private data class Card(val title: String, val body: String)

private val cards = listOf(
    Card(
        "Before you start",
        "You need Shizuku running, the overlay permission, and screen capture on. All three rows on the Play tab must be green. Nothing is armed until you tap the bubble."
    ),
    Card(
        "One-time setup",
        "Open Shizuku and start it with wireless debugging. Come back here and tap Fix on the Shizuku row. Approve the prompt. Then Fix the overlay row and the capture row. This takes a few minutes once and never again."
    ),
    Card(
        "Your first session",
        "Open the game. Tap the bubble to arm. Aim roughly at an enemy and let the app pull the last part. Tap the bubble again to release. Long press it if anything goes wrong."
    ),
    Card(
        "Calibrating sensitivity",
        "Every phone and scope moves a different amount per finger pixel. Go to Diag, tap Grab patch on a textured wall, swipe 600 px straight, then tap Measure. If it says it could not find the patch, try a busier wall."
    ),
    Card(
        "Tuning from clips",
        "Turn on recording in Settings. Play a few rounds. Review the clips and look for overshoot, undershoot or target hopping. Adjust one dial at a time and test again."
    ),
    Card(
        "The presets",
        "Snappy is the default: fast and direct. Balanced is calmer for mid range. Stealth is slow so it looks hand made. Pick one, then touch any dial and it becomes Custom."
    ),
    Card(
        "Per-weapon profiles",
        "Each weapon has its own scope multiplier. Scoped weapons need a smaller pull because the crosshair travels further per finger pixel. Calibrate once per weapon and it stays saved."
    ),
    Card(
        "Reading the colours",
        "Solid red means in reach and being pulled. Faded red means seen but too far. The green circle means settled and on target. The dashed line shows which enemy is locked."
    ),
    Card(
        "If something goes wrong",
        "Long press the bubble first, always. Then check the three rows. If the finger is stuck, disarm and rearm. If nothing moves, raise Reach or recalibrate."
    ),
    Card(
        "Storage and privacy",
        "Everything stays on the phone. Clips live in the app files folder, capped at your buffer size, oldest deleted first. No account, no upload, nothing leaves the device."
    ),
    Card(
        "Limits worth knowing",
        "The app sees red outlines only. It cannot read health or ammo. It cannot see through walls. Screen capture costs a few milliseconds. It is an assist, not a replacement for aim."
    )
)

@Composable
fun GuideScreen() {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        item {
            Text(
                "GUIDE",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 14.dp, bottom = 2.dp, start = 4.dp)
            )
            Text(
                "Plain language, no jargon.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
            )
        }
        items(cards) { card ->
            var open by remember { mutableStateOf(false) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .background(Theme.Surface, RoundedCornerShape(4.dp))
                    .border(1.dp, Theme.Outline, RoundedCornerShape(4.dp))
                    .clickable { open = !open }
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        card.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        if (open) "\u2212" else "+",
                        color = Theme.Accent,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                AnimatedVisibility(visible = open) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            card.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = Theme.OnSurface
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(30.dp)) }
    }
}
