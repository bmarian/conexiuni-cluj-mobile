package online.bus.bmarian.conexiuniclujmobile.ui.home

import online.bus.bmarian.conexiuniclujmobile.ui.doodle.DoodleRowIcon
import online.bus.bmarian.conexiuniclujmobile.ui.doodle.DoodleMetrics
import online.bus.bmarian.conexiuniclujmobile.ui.doodle.DoodleChevron
import online.bus.bmarian.conexiuniclujmobile.ui.doodle.DoodleListRow
import online.bus.bmarian.conexiuniclujmobile.ui.theme.LocalDoodle
import online.bus.bmarian.conexiuniclujmobile.ui.doodle.cardFill
import online.bus.bmarian.conexiuniclujmobile.ui.doodle.InkThick
import online.bus.bmarian.conexiuniclujmobile.ui.doodle.lookOutline
import online.bus.bmarian.conexiuniclujmobile.ui.doodle.inkShape
import online.bus.bmarian.conexiuniclujmobile.ui.doodle.Mood
import online.bus.bmarian.conexiuniclujmobile.ui.doodle.DoodleMoment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import online.bus.bmarian.conexiuniclujmobile.ui.doodle.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import online.bus.bmarian.conexiuniclujmobile.R
import online.bus.bmarian.conexiuniclujmobile.Services
import online.bus.bmarian.conexiuniclujmobile.data.NetworkIndex
import online.bus.bmarian.conexiuniclujmobile.data.StationLook
import online.bus.bmarian.conexiuniclujmobile.logic.Ranked
import online.bus.bmarian.conexiuniclujmobile.logic.matching
import online.bus.bmarian.conexiuniclujmobile.ui.StationIcon
import online.bus.bmarian.conexiuniclujmobile.ui.StationLines
import androidx.compose.ui.unit.Dp
import online.bus.bmarian.conexiuniclujmobile.data.FavoritePlan
import online.bus.bmarian.conexiuniclujmobile.data.Fix
import online.bus.bmarian.conexiuniclujmobile.data.Search
import online.bus.bmarian.conexiuniclujmobile.data.SearchAnswer
import online.bus.bmarian.conexiuniclujmobile.data.Place
import online.bus.bmarian.conexiuniclujmobile.data.Route
import online.bus.bmarian.conexiuniclujmobile.data.Stop
import online.bus.bmarian.conexiuniclujmobile.logic.formatMeters
import online.bus.bmarian.conexiuniclujmobile.logic.haversineMeters
import online.bus.bmarian.conexiuniclujmobile.ui.RowIcon
import online.bus.bmarian.conexiuniclujmobile.ui.SubLabel
import online.bus.bmarian.conexiuniclujmobile.ui.squishClickable
import online.bus.bmarian.conexiuniclujmobile.ui.stop.RouteRow
import java.text.Normalizer

private val DIACRITICS = Regex("\\p{Mn}+")

const val RESULTS_PER_KIND = 3
// Shorter queries are matched on the device alone.
private const val SERVER_MIN_CHARS = 3
private const val ASK_DELAY_MS = 350L
private const val SAVED_SECTION = "saved"

/** Port of norm(). */
fun norm(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFD).replace(DIACRITICS, "").lowercase()

/** Port of matchingPlans in stores/favorites.ts. */
fun matchingPlans(plans: List<FavoritePlan>, query: String): List<FavoritePlan> {
    val q = norm(query.trim())
    if (q.isEmpty()) return emptyList()
    return matching(plans, { norm("${it.label.orEmpty()} ${it.name}") }, q).take(RESULTS_PER_KIND).map { it.item }
}

fun <T> sortByDistance(items: List<T>, lat: Double, lon: Double, latOf: (T) -> Double, lonOf: (T) -> Double): List<T> =
    items.map { it to haversineMeters(lat, lon, latOf(it), lonOf(it)) }.sortedBy { it.second }.map { it.first }

@Stable
class SearchState {
    var query by mutableStateOf("")
    var answer by mutableStateOf<SearchAnswer?>(null)
        private set
    private var answerQuery by mutableStateOf("")
    var placesOpen by mutableStateOf(false)
    var openOnResults = false

    val active: Boolean get() = query.trim().isNotEmpty()

    val best: String? get() = answer?.best

    val places: List<Place> get() = answer?.places.orEmpty()

    fun placesLoading(online: Boolean): Boolean {
        val q = query.trim()
        return online && q.length >= SERVER_MIN_CHARS && answerQuery != q
    }

    fun routes(routes: List<Route>): List<Route> {
        val q = norm(query.trim())
        if (q.isEmpty()) return emptyList()
        answer?.let { found ->
            val byId = routes.associateBy { it.routeId }
            return found.lines.mapNotNull(byId::get).take(RESULTS_PER_KIND)
        }
        return matching(routes, { norm("${it.shortName} ${it.longName}") }, q).take(RESULTS_PER_KIND).map { it.item }
    }

    /** Port of searchStopResults. */
    fun stops(stops: List<Stop>, me: Fix?, index: NetworkIndex?): List<Stop> {
        val q = norm(query.trim())
        if (q.isEmpty()) return emptyList()
        val found = answer
        val byId = stops.associateBy { it.stopId }
        val matches = if (found != null) {
            found.stops.mapNotNull { hit -> byId[hit.id]?.let { Ranked(it, hit.rank) } }
        } else {
            matching(stops, { norm(it.name) }, q)
        }
        val sorted = if (me != null) sortByDistance(matches, me.lat, me.lon, { it.item.lat }, { it.item.lon }) else matches
        val ranked = sorted.sortedBy { it.rank }.map { it.item }
        val lead = found?.stops?.firstOrNull()?.id?.takeIf { best == SearchAnswer.BEST_STOP }?.let(byId::get)
        val shown = index?.oneStopPerStation(ranked) ?: ranked
        return (if (lead != null && lead in shown) listOf(lead) + (shown - lead) else shown).take(RESULTS_PER_KIND)
    }

    private fun nearestFirst(found: List<Place>, me: Fix?) =
        if (me != null) sortByDistance(found, me.lat, me.lon, { it.latitude ?: 0.0 }, { it.longitude ?: 0.0 }) else found

    // So nothing moves when the rest open.
    fun shownPlaces(me: Fix?): List<Place> {
        val lead = if (best == SearchAnswer.BEST_PLACE) places.take(1) else emptyList()
        val rest = places.drop(lead.size)
        val first = RESULTS_PER_KIND - lead.size
        return lead + nearestFirst(rest.take(first), me) + if (placesOpen) nearestFirst(rest.drop(first), me) else emptyList()
    }

    suspend fun ask(query: String, online: Boolean) {
        val trimmed = query.trim()
        if (answerQuery == trimmed) return
        answer = null
        if (!online || trimmed.length < SERVER_MIN_CHARS) {
            answerQuery = trimmed
            return
        }
        delay(ASK_DELAY_MS)
        answer = Search.find(trimmed)
        answerQuery = trimmed
    }
}

private val FIELD_CORNER = 28.dp
private const val FIELD_SEED = 9

@Composable
fun SearchField(query: String, onQuery: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, focusRequester: FocusRequester? = null) {
    val focus = LocalFocusManager.current
    val doodle = LocalDoodle.current != null
    val drawn = inkShape(FIELD_CORNER, FIELD_SEED)
    TextField(
        value = query,
        onValueChange = onQuery,
        modifier = modifier.fillMaxWidth().lookOutline(drawn, InkThick)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Rounded.Search, null) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQuery("") }) { Icon(Icons.Rounded.Close, contentDescription = null) }
            }
        } else null,
        singleLine = true,
        shape = if (doodle) drawn else CircleShape,
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
            unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
            focusedContainerColor = cardFill(MaterialTheme.colorScheme.surface),
            unfocusedContainerColor = cardFill(MaterialTheme.colorScheme.surface),
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
    )
}

private fun distanceFrom(me: Fix?, lat: Double, lon: Double): String? =
    me?.let { formatMeters(haversineMeters(it.lat, it.lon, lat, lon)) }

fun LazyListScope.searchResults(
    state: SearchState,
    routes: List<Route>,
    stops: List<Stop>,
    plans: List<FavoritePlan>,
    me: Fix?,
    online: Boolean,
    navigatingRouteId: Int?,
    onPlan: (FavoritePlan) -> Unit,
    onPlace: (Place) -> Unit,
    onRoute: (Route) -> Unit,
    onStop: (Stop) -> Unit,
    onDropPin: () -> Unit,
    top: SearchTopActions,
) {
    val savedResults = if (online) matchingPlans(plans, state.query) else emptyList()
    val routeResults = state.routes(routes)
    val index = Services.repository.network.index.value
    val stopResults = state.stops(stops, me, index)
    val places = if (online) state.shownPlaces(me) else emptyList()
    val loading = state.placesLoading(online)
    if (loading) {
        item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) }
    }
    val answer = if (online) state.answer else null
    answer?.let { searchTop(it, routes, stops, top) }
    val best = answer?.best
    val headed = { header: Boolean, text: Int -> if (header) item { SubLabel(stringResource(text), Modifier.padding(top = 8.dp)) } }
    val sections = linkedMapOf<String, (Boolean) -> Unit>(
        SAVED_SECTION to { header ->
            if (savedResults.isNotEmpty()) {
                headed(header, R.string.w_favorite_plans)
                items(savedResults, key = { "saved-result-${it.lat}-${it.lon}-${it.originLat}" }) { plan ->
                    ResultRow(
                        icon = { RowIcon(Icons.Rounded.Place, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer) },
                        title = plan.label ?: plan.name,
                        distance = null,
                        subtitle = plan.name.takeIf { plan.label != null },
                        onClick = { onPlan(plan) },
                    )
                }
            }
        },
        SearchAnswer.BEST_LINE to { header ->
            if (routeResults.isNotEmpty()) {
                headed(header, R.string.w_search_results_routes)
                routeResults.forEachIndexed { i, route ->
                    item(key = "route-${route.routeId}") {
                        if (i == 0 && best == SearchAnswer.BEST_LINE) {
                            BestLine(route, answer?.show == SearchAnswer.SHOW_TIMETABLE, top)
                        } else {
                            RouteRow(route.shortName, route.color, route.longName, busy = navigatingRouteId == route.routeId) { onRoute(route) }
                        }
                    }
                }
            }
        },
        SearchAnswer.BEST_STOP to { header ->
            if (stopResults.isNotEmpty()) {
                headed(header, R.string.w_search_results_stops)
                items(stopResults, key = { "stop-${it.stopId}" }) { stop ->
                    StationRow(stop, index?.look(stop.stopId), distanceFrom(me, stop.lat, stop.lon)) { onStop(stop) }
                }
            }
        },
        SearchAnswer.BEST_PLACE to { header ->
            if (places.isNotEmpty()) {
                headed(header, R.string.w_search_results_places)
                items(places, key = { "place-${it.id}" }) { place ->
                    ResultRow(
                        icon = { RowIcon(Icons.Rounded.Place, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer) },
                        title = place.name,
                        distance = place.latitude?.let { lat -> place.longitude?.let { lon -> distanceFrom(me, lat, lon) } },
                        subtitle = place.detail.ifEmpty { null },
                        onClick = { onPlace(place) },
                    )
                }
                if (!state.placesOpen && state.places.size > RESULTS_PER_KIND) {
                    item(key = "more-places") {
                        ResultRow(
                            icon = {
                                RowIcon(Icons.Rounded.ExpandMore, MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            title = stringResource(R.string.w_route_change_show_more),
                            distance = null,
                            onClick = { state.placesOpen = true },
                        )
                    }
                }
            }
        },
    )
    val leading = best?.let(sections::get)
    leading?.invoke(false)
    sections.values.forEach { if (it !== leading) it(true) }
    val nothing = places.isEmpty() && savedResults.isEmpty() && routeResults.isEmpty() && stopResults.isEmpty()
    if (!loading && nothing && answer?.best == null && answer?.notice == null) {
        item { DoodleMoment(Mood.Look, caption = stringResource(R.string.w_no_results)) }
        item {
            if (LocalDoodle.current != null) {
                if (online) DoodleListRow(stringResource(R.string.w_drop_pin), onDropPin, icon = { DoodleRowIcon(Icons.Rounded.Place) }) { DoodleChevron() }
            } else if (online) {
                Row(
                    Modifier.fillMaxWidth().squishClickable(onClick = onDropPin).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RowIcon(Icons.Rounded.PushPin, MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurfaceVariant)
                    Column {
                        Text(stringResource(R.string.w_no_results), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(R.string.w_drop_pin),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Text(stringResource(R.string.w_no_results), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun StationRow(
    stop: Stop,
    look: StationLook?,
    distance: String?,
    iconSize: Dp = 36.dp,
    favorite: Boolean = false,
    lines: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    if (LocalDoodle.current != null) {
        val icon = @Composable { StationIcon(look, size = DoodleMetrics.RowIcon, heart = favorite) }
        return DoodleListRow(stop.name, onClick, icon = icon, lines = lines ?: { StationLines(look) }) {
            distance?.let { Text(it, fontSize = DoodleMetrics.RowSubtitle, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            DoodleChevron()
        }
    }
    Row(
        Modifier.fillMaxWidth().squishClickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = if (lines == null) Alignment.CenterVertically else Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StationIcon(look, size = iconSize, heart = favorite)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stop.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (lines != null) lines() else StationLines(look)
        }
        distance?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.outline)
    }
}

@Composable
fun ResultRow(icon: @Composable () -> Unit, title: String, distance: String?, subtitle: String? = null, modifier: Modifier = Modifier, onClick: () -> Unit) {
    if (LocalDoodle.current != null) {
        return DoodleListRow(title, onClick, modifier, icon = icon, subtitle = subtitle) {
            distance?.let {
                Text(it, Modifier.align(Alignment.CenterVertically), fontSize = DoodleMetrics.RowSubtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            DoodleChevron()
        }
    }
    Row(
        modifier.fillMaxWidth().squishClickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        icon()
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        distance?.let {
            Box(Modifier.clip(CircleShape).padding(horizontal = 2.dp)) {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.outline)
    }
}
