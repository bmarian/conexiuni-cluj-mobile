package online.bus.bmarian.conexiuniclujmobile.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun RowScope.LineLead(
    shortName: String,
    color: String,
    title: String,
    badge: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    maxLines: Int = 1,
) {
    LineBadge(shortName, color, badge.padding(start = 4.dp), height = 32.dp, minWidth = 40.dp, corner = 10.dp)
    if (icon != null) Box(Modifier.padding(start = 8.dp)) { icon() }
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        title,
        Modifier.weight(1f),
        transitionSpec = {
            (fadeIn(motion.fastEffectsSpec()) + slideInVertically(motion.fastSpatialSpec()) { it / 2 }) togetherWith
                (fadeOut(motion.fastEffectsSpec()) + slideOutVertically(motion.fastSpatialSpec()) { -it / 2 })
        },
        label = "lead",
    ) { shown ->
        Text(
            shown,
            Modifier.padding(horizontal = 8.dp),
            style = MaterialTheme.typography.titleMedium.copy(lineHeight = MaterialTheme.typography.titleSmall.lineHeight),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
