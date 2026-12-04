package online.bus.bmarian.conexiuniclujmobile.ui.route

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.stringResource
import online.bus.bmarian.conexiuniclujmobile.R
import online.bus.bmarian.conexiuniclujmobile.ui.LineLead
import online.bus.bmarian.conexiuniclujmobile.ui.MenuAction
import online.bus.bmarian.conexiuniclujmobile.ui.SheetTopBar
import online.bus.bmarian.conexiuniclujmobile.ui.rise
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
    SheetTopBar(
        null, false, menu = menu,
        lead = {
            Box(Modifier.weight(1f).fillMaxHeight().clipToBounds(), contentAlignment = Alignment.CenterStart) {
                Row(Modifier.fillMaxWidth().rise(shown), verticalAlignment = Alignment.CenterVertically) {
                    LineLead(shortName, color, terminal, icon = { LineDirectionArrow(direction, heading, on = true, still = true) }, maxLines = 2)
                }
            }
        },
        actions = {
            if (onFlip != null) {
                Box(Modifier.clipToBounds()) {
                    IconButton(onClick = onFlip, Modifier.rise(shown, beat = 1), enabled = shown) {
                        Icon(Icons.Rounded.SwapHoriz, stringResource(R.string.group_flip))
                    }
                }
            }
        },
    )
}
