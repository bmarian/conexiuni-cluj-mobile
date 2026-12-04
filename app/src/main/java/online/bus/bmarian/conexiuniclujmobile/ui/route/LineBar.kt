package online.bus.bmarian.conexiuniclujmobile.ui.route

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import online.bus.bmarian.conexiuniclujmobile.R
import online.bus.bmarian.conexiuniclujmobile.ui.LineLead
import online.bus.bmarian.conexiuniclujmobile.ui.MenuAction
import online.bus.bmarian.conexiuniclujmobile.ui.SheetTopBar
import online.bus.bmarian.conexiuniclujmobile.ui.doodle.Icon

@Composable
fun LineBar(
    shortName: String,
    color: String,
    direction: String,
    terminal: String,
    heading: Double?,
    shown: Boolean,
    menu: List<MenuAction>,
    onFlip: (() -> Unit)?,
) {
    val leadAlpha by animateFloatAsState(if (shown) 1f else 0f, label = "lead")
    SheetTopBar(
        null, false, menu = menu,
        lead = {
            Row(Modifier.weight(1f).graphicsLayer { alpha = leadAlpha }, verticalAlignment = Alignment.CenterVertically) {
                LineLead(shortName, color, terminal, icon = { LineDirectionArrow(direction, heading, on = true, still = true) }, maxLines = 2)
            }
        },
        actions = {
            if (onFlip != null) {
                IconButton(onClick = onFlip, Modifier.graphicsLayer { alpha = leadAlpha }, enabled = shown) {
                    Icon(Icons.Rounded.SwapHoriz, stringResource(R.string.group_flip))
                }
            }
        },
    )
}
