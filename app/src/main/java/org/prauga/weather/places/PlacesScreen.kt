// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

package org.prauga.weather.places

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prauga.pvot.coreui.PvotEmptyContent
import com.prauga.pvot.coreui.PvotErrorContent
import com.prauga.pvot.coreui.PvotLoadingContent
import com.prauga.pvot.designsystem.components.PvotSearchField
import com.prauga.pvot.designsystem.components.PvotSubScreen
import com.prauga.pvot.designsystem.components.button.PvotIconButton
import com.prauga.pvot.designsystem.components.button.PvotIconButtonDefaults
import com.prauga.pvot.designsystem.components.list.PvotListGroup
import com.prauga.pvot.designsystem.components.list.PvotListRow
import com.prauga.pvot.designsystem.theme.PvotSpacing
import kotlinx.coroutines.flow.Flow
import org.prauga.weather.CentredContent
import org.prauga.weather.R
import org.prauga.weather.core.model.Place
import org.prauga.weather.placeDetail
import org.prauga.weather.placeTitle

private val LOCATION_PERMISSIONS =
    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

/**
 * The saved places and the search for new ones; a pane beside the forecast when [onBack] is null.
 */
@Composable
fun PlacesScreen(
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    viewModel: PlacesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PlacesEffects(viewModel.effects, viewModel::onEvent, onClose = { onBack?.invoke() })
    PlacesContent(state, viewModel::onEvent, onBack, modifier)
}

@Composable
private fun PlacesEffects(
    effects: Flow<PlacesEffect>,
    onEvent: (PlacesEvent) -> Unit,
    onClose: () -> Unit,
) {
    val answer by rememberUpdatedState(onEvent)
    val activity = LocalActivity.current
    val close by rememberUpdatedState(onClose)
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            granted ->
            val canAskAgain = LOCATION_PERMISSIONS.any {
                activity != null &&
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
            }
            answer(PlacesEvent.LocationPermissionAnswered(granted.values.any { it }, canAskAgain))
        }
    LaunchedEffect(effects, permission) {
        effects.collect { effect ->
            when (effect) {
                PlacesEffect.Close -> close()
                PlacesEffect.AskForLocationPermission -> permission.launch(LOCATION_PERMISSIONS)
            }
        }
    }
}

@Composable
private fun PlacesContent(
    state: PlacesUiState,
    onEvent: (PlacesEvent) -> Unit,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(R.string.places)
    val spacing = Arrangement.spacedBy(PvotSpacing.M)
    if (onBack == null) {
        PlacesPane(title, spacing, modifier) { places(state, onEvent) }
    } else {
        PvotSubScreen(title, onBack, modifier, spacing) { places(state, onEvent) }
    }
}

private fun LazyListScope.places(state: PlacesUiState, onEvent: (PlacesEvent) -> Unit) {
    item {
        PvotSearchField(
            query = state.query,
            onQueryChange = { onEvent(PlacesEvent.QueryChanged(it)) },
            // Takes a new window's first focus, which would open the keyboard from the field
            // itself.
            modifier = Modifier.fillMaxWidth().focusable(),
            placeholder = stringResource(R.string.search_places),
        )
    }
    when (val search = state.search) {
        SearchState.Idle -> {
            item { MyLocation(state.location) { onEvent(PlacesEvent.MyLocationRequested) } }
            if (state.saved.isNotEmpty()) item { SavedPlaces(state, onEvent) }
        }
        SearchState.Searching -> item { CentredContent { PvotLoadingContent() } }
        SearchState.Failed ->
            item {
                CentredContent {
                    PvotErrorContent(
                        title = stringResource(R.string.search_failed_title),
                        message = stringResource(R.string.search_failed),
                        onRetry = { onEvent(PlacesEvent.SearchRetried) },
                    )
                }
            }
        is SearchState.Results -> item { Results(search) { onEvent(PlacesEvent.Added(it)) } }
    }
    item {
        Text(
            stringResource(R.string.search_credit),
            modifier = Modifier.padding(horizontal = PvotSpacing.XS, vertical = PvotSpacing.S),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MyLocation(state: LocationState, onLocate: () -> Unit) {
    val context = LocalContext.current
    PvotListGroup {
        item {
            PvotListRow(
                title = stringResource(R.string.use_my_location),
                supportingText =
                    when (state) {
                        LocationState.IDLE -> null
                        LocationState.LOCATING -> stringResource(R.string.locating)
                        LocationState.NOT_FOUND -> stringResource(R.string.locate_failed)
                        LocationState.DENIED -> stringResource(R.string.location_denied)
                        LocationState.BLOCKED -> stringResource(R.string.location_blocked)
                    },
                leading = {
                    Icon(painterResource(R.drawable.ic_my_location), contentDescription = null)
                },
                onClick = onLocate,
                enabled = state != LocationState.LOCATING,
            )
        }
        if (state == LocationState.BLOCKED) {
            item {
                PvotListRow(
                    title = stringResource(R.string.open_app_settings),
                    onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            )
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun SavedPlaces(state: PlacesUiState, onEvent: (PlacesEvent) -> Unit) {
    PvotListGroup(title = stringResource(R.string.saved_places)) {
        state.saved.forEach { place ->
            item {
                SavedPlaceRow(
                    place,
                    selected = place.id == state.selectedId,
                    onSelect = { onEvent(PlacesEvent.Selected(place)) },
                    onRemove = { onEvent(PlacesEvent.Removed(place)) },
                )
            }
        }
    }
}

@Composable
private fun SavedPlaceRow(
    place: Place,
    selected: Boolean,
    onSelect: () -> Unit,
    onRemove: () -> Unit,
) {
    PvotListRow(
        title = placeTitle(place),
        supportingText = placeDetail(place).ifEmpty { null },
        leading =
            if (place.isCurrentLocation) {
                { Icon(painterResource(R.drawable.ic_my_location), contentDescription = null) }
            } else null,
        trailing = {
            PvotIconButton(
                painterResource(R.drawable.ic_delete),
                stringResource(R.string.remove_place, placeTitle(place)),
                onRemove,
                colors = PvotIconButtonDefaults.plainColors(),
            )
        },
        selected = selected,
        onClick = onSelect,
    )
}

@Composable
private fun Results(results: SearchState.Results, onAdd: (Place) -> Unit) {
    if (results.places.isEmpty()) {
        CentredContent { PvotEmptyContent(stringResource(R.string.no_results)) }
        return
    }
    PvotListGroup {
        results.places.forEach { place ->
            item {
                PvotListRow(
                    title = place.name,
                    supportingText = placeDetail(place),
                    onClick = { onAdd(place) },
                )
            }
        }
    }
}
