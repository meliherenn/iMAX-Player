package com.imax.player.ui.series

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.imax.player.core.designsystem.theme.ImaxColors
import com.imax.player.core.designsystem.theme.LocalImaxDimens
import com.imax.player.core.model.Series
import com.imax.player.data.repository.ContentRepository
import com.imax.player.data.repository.PlaylistRepository
import com.imax.player.ui.components.*
import com.imax.player.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.compose.ui.res.stringResource
import com.imax.player.R

data class SeriesState(
    val series: List<Series> = emptyList(),
    val categories: List<String> = emptyList(),
    val selectedCategory: String? = null,
    val isLoading: Boolean = true
)

@HiltViewModel
class SeriesViewModel @Inject constructor(
    private val playlistRepository: PlaylistRepository,
    private val contentRepository: ContentRepository
) : ViewModel() {
    private val _state = MutableStateFlow(SeriesState())
    val state: StateFlow<SeriesState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            playlistRepository.getActivePlaylist().collectLatest { playlist ->
                if (playlist != null) {
                    launch {
                        contentRepository.getSeriesCategories(playlist.id).collect { cats ->
                            _state.update { it.copy(categories = cats) }
                        }
                    }
                    launch {
                        contentRepository.getSeries(playlist.id).collect { series ->
                            _state.update { it.copy(series = series, isLoading = false) }
                        }
                    }
                }
            }
        }
    }

    fun selectCategory(cat: String?) = _state.update { it.copy(selectedCategory = cat) }
}

@Composable
fun SeriesScreen(
    isTv: Boolean,
    onNavigate: (String) -> Unit,
    onSeriesClick: (Long) -> Unit,
    viewModel: SeriesViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var isDrawerExpanded by remember { mutableStateOf(false) }

    if (isTv) {
        ImaxDrawer(
            isExpanded = isDrawerExpanded,
            selectedRoute = Routes.SERIES,
            isTv = true,
            onToggle = { isDrawerExpanded = !isDrawerExpanded },
            onNavigate = onNavigate
        ) {
            if (state.isLoading) LoadingScreen()
            else TvSeriesContent(state, viewModel, onSeriesClick)
        }
    } else {
        if (state.isLoading) LoadingScreen()
        else MobileSeriesContent(state, viewModel, onSeriesClick)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvSeriesContent(
    state: SeriesState,
    viewModel: SeriesViewModel,
    onSeriesClick: (Long) -> Unit
) {
    val dimens = LocalImaxDimens.current
    val allCategoryFocusRequester = remember { FocusRequester() }
    val display = if (state.selectedCategory != null) {
        state.series.filter { it.categoryName == state.selectedCategory }
    } else {
        state.series
    }
    val firstSeriesFocusRequester = remember(display.firstOrNull()?.id) { FocusRequester() }
    var hasRequestedInitialFocus by remember { mutableStateOf(false) }

    // Preserve the current category/grid focus across filtering and data refreshes. The
    // category panel itself is always composed, so it is a safe initial target once loading
    // finishes without continuously stealing focus from the remote user.
    LaunchedEffect(state.isLoading) {
        if (hasRequestedInitialFocus || state.isLoading) return@LaunchedEffect
        withFrameNanos { }
        allCategoryFocusRequester.requestFocusSafely()
        hasRequestedInitialFocus = true
    }

    Row(modifier = Modifier.fillMaxSize()) {
        TvCategoryPanel {
            item(key = "__all_series__") {
                TvRailCategoryItem(
                    name = stringResource(R.string.category_all),
                    isSelected = state.selectedCategory == null,
                    modifier = Modifier
                        .focusRequester(allCategoryFocusRequester)
                        .focusProperties {
                            right = if (display.isNotEmpty()) {
                                firstSeriesFocusRequester
                            } else {
                                FocusRequester.Cancel
                            }
                            up = FocusRequester.Cancel
                        },
                    onClick = { viewModel.selectCategory(null) }
                )
            }
            itemsIndexed(state.categories, key = { _, cat -> cat }) { index, cat ->
                TvRailCategoryItem(
                    name = cat,
                    isSelected = state.selectedCategory == cat,
                    modifier = Modifier.focusProperties {
                        right = if (display.isNotEmpty()) {
                            firstSeriesFocusRequester
                        } else {
                            FocusRequester.Cancel
                        }
                        if (index == state.categories.lastIndex) {
                            down = FocusRequester.Cancel
                        }
                    },
                    onClick = { viewModel.selectCategory(cat) }
                )
            }
        }

        if (display.isEmpty()) {
            EmptyScreen(message = stringResource(R.string.no_content))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(dimens.gridColumns),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(top = 18.dp, end = 20.dp, bottom = 18.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(dimens.cardSpacing),
                verticalArrangement = Arrangement.spacedBy(dimens.cardSpacing)
            ) {
                items(display, key = { it.id }) { s ->
                    ContentPosterCard(title = s.name, posterUrl = s.posterUrl, rating = s.rating, year = s.year, isTv = true,
                        modifier = if (s.id == display.firstOrNull()?.id) {
                            Modifier.focusRequester(firstSeriesFocusRequester)
                        } else {
                            Modifier
                        },
                        onClick = { onSeriesClick(s.id) })
                }
            }
        }
    }
}

private fun FocusRequester.requestFocusSafely() {
    runCatching { requestFocus() }
}

@Composable
private fun MobileSeriesContent(
    state: SeriesState,
    viewModel: SeriesViewModel,
    onSeriesClick: (Long) -> Unit
) {
    val dimens = LocalImaxDimens.current
    val config = LocalConfiguration.current
    val columns = if (config.screenWidthDp > 600) 4 else if (config.screenWidthDp > 400) 3 else 2
    var showCategorySheet by remember { mutableStateOf(false) }
    var recentCategories by remember { mutableStateOf(listOf<String>()) }
    var pinnedCategories by remember { mutableStateOf(listOf<String>()) }

    val categoryCounts = remember(state.series) {
        state.series.groupBy { it.categoryName }.mapValues { it.value.size }
    }

    Column(modifier = Modifier.fillMaxSize().padding(top = dimens.screenPadding)) {
        Text(stringResource(R.string.series), style = MaterialTheme.typography.headlineMedium, color = ImaxColors.TextPrimary,
            modifier = Modifier.padding(horizontal = dimens.screenPadding))
        Spacer(modifier = Modifier.height(12.dp))

        QuickCategoryBar(
            categories = state.categories,
            selectedCategory = state.selectedCategory,
            recentCategories = recentCategories,
            onCategorySelected = { cat ->
                viewModel.selectCategory(cat)
                if (cat != null && cat !in recentCategories) {
                    recentCategories = (listOf(cat) + recentCategories).take(10)
                }
            },
            onBrowseAll = { showCategorySheet = true }
        )

        Spacer(modifier = Modifier.height(8.dp))

        val display = if (state.selectedCategory != null) state.series.filter { it.categoryName == state.selectedCategory } else state.series

        if (display.isEmpty()) {
            EmptyScreen(message = stringResource(R.string.no_content))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = dimens.screenPadding, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(dimens.cardSpacing),
                verticalArrangement = Arrangement.spacedBy(dimens.cardSpacing)
            ) {
                items(display, key = { it.id }) { s ->
                    ContentPosterCard(title = s.name, posterUrl = s.posterUrl, rating = s.rating, year = s.year, isTv = false,
                        onClick = { onSeriesClick(s.id) })
                }
            }
        }
    }

    CategoryBottomSheet(
        isVisible = showCategorySheet,
        categories = state.categories,
        categoryCounts = categoryCounts,
        selectedCategory = state.selectedCategory,
        recentCategories = recentCategories,
        pinnedCategories = pinnedCategories,
        onCategorySelected = { cat ->
            viewModel.selectCategory(cat)
            if (cat != null && cat !in recentCategories) {
                recentCategories = (listOf(cat) + recentCategories).take(10)
            }
        },
        onDismiss = { showCategorySheet = false },
        onTogglePin = { cat ->
            pinnedCategories = if (cat in pinnedCategories) pinnedCategories - cat else pinnedCategories + cat
        }
    )
}
