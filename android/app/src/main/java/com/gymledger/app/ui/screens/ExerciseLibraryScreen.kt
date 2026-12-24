package com.gymledger.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gymledger.app.data.media.ExerciseVideoCatalog
import com.gymledger.app.domain.model.Exercise
import com.gymledger.app.domain.model.ExerciseCategory
import com.gymledger.app.domain.model.ExerciseLibraryState
import com.gymledger.app.domain.model.ExerciseSortOrder
import com.gymledger.app.domain.model.ExerciseType
import com.gymledger.app.ui.components.ExerciseMotionThumbnail
import com.gymledger.app.ui.components.categoryAccentColor
import com.gymledger.app.ui.theme.LocalGymColors
import com.gymledger.app.ui.theme.MonoLabelStyle
import com.gymledger.app.ui.viewmodel.MainUiState

private val BEGINNER_ESSENTIAL_IDS = listOf(
    "ex_bb_squat",
    "ex_bb_bench",
    "ex_lat_pulldown",
    "ex_seated_cable_row",
    "ex_ohp",
    "ex_rdl"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseLibraryScreen(
    uiState: MainUiState,
    onOpenExerciseDetail: (String) -> Unit,
    onSaveCustomExercise: (Exercise) -> Unit,
    onToggleArchive: (String, Boolean) -> Unit,
    onUpdateLibraryState: (resetScroll: Boolean, transform: (ExerciseLibraryState) -> ExerciseLibraryState) -> Unit,
    onResetLibraryFilters: () -> Unit,
    onSaveLibraryScroll: (index: Int, offset: Int) -> Unit
) {
    val gymColors = LocalGymColors.current
    val libState = uiState.exerciseLibraryState
    val hasActiveFilter = libState.hasActiveFilter

    var showCreateDialog by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = uiState.exerciseLibraryScrollIndex,
        initialFirstVisibleItemScrollOffset = uiState.exerciseLibraryScrollOffset
    )

    DisposableEffect(Unit) {
        onDispose {
            onSaveLibraryScroll(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        }
    }

    // Keep list scrolled to top when ViewModel explicitly resets scroll indices (e.g., filter change)
    LaunchedEffect(uiState.exerciseLibraryScrollIndex, uiState.exerciseLibraryScrollOffset) {
        if (uiState.exerciseLibraryScrollIndex == 0 && uiState.exerciseLibraryScrollOffset == 0 &&
            (listState.firstVisibleItemIndex != 0 || listState.firstVisibleItemScrollOffset != 0)
        ) {
            listState.scrollToItem(0)
        }
    }

    val filtered = remember(uiState.exercises, libState) {
        val q = libState.query.trim().lowercase()
        val matched = uiState.exercises.filter { ex ->
            (libState.showArchived || !ex.isArchived) &&
                (q.isEmpty() || ex.name.lowercase().contains(q)) &&
                (libState.selectedCategory == null || ex.category == libState.selectedCategory) &&
                (libState.selectedEquipmentId == null || ex.equipmentId == libState.selectedEquipmentId) &&
                (libState.selectedType == null || ex.exerciseType == libState.selectedType) &&
                (!libState.onlyCustom || ex.isCustom) &&
                (!libState.onlyWithVideo || ExerciseVideoCatalog.videoFileByExerciseId.containsKey(ex.id))
        }
        when (libState.sortOrder) {
            ExerciseSortOrder.NAME_ASC -> matched.sortedBy { it.name.lowercase() }
            ExerciseSortOrder.NAME_DESC -> matched.sortedByDescending { it.name.lowercase() }
            ExerciseSortOrder.MUSCLE -> matched.sortedWith(
                compareBy<Exercise>({ it.category.ordinal }, { it.name.lowercase() })
            )
            ExerciseSortOrder.VIDEO_FIRST -> matched.sortedWith(
                compareByDescending<Exercise> { ExerciseVideoCatalog.videoFileByExerciseId.containsKey(it.id) }
                    .thenBy { it.name.lowercase() }
            )
        }
    }

    val videoCount = remember(filtered) {
        filtered.count { ExerciseVideoCatalog.videoFileByExerciseId.containsKey(it.id) }
    }

    val countsByCat = remember(uiState.exercises) {
        uiState.exercises.filter { !it.isArchived }.groupingBy { it.category }.eachCount()
    }

    val videoCountsByCat = remember(uiState.exercises) {
        uiState.exercises.filter { !it.isArchived && ExerciseVideoCatalog.videoFileByExerciseId.containsKey(it.id) }
            .groupingBy { it.category }.eachCount()
    }

    val beginnerEssentials = remember(uiState.exercises) {
        BEGINNER_ESSENTIAL_IDS.mapNotNull { id -> uiState.exercisesById[id] }.filter { !it.isArchived }
    }

    val groupedByCategory = remember(filtered) {
        ExerciseCategory.entries.mapNotNull { cat ->
            val items = filtered.filter { it.category == cat }
            if (items.isEmpty()) null else cat to items
        }
    }

    val allSectionsCollapsed = groupedByCategory.isNotEmpty() &&
        groupedByCategory.all { (cat, _) -> cat in libState.collapsedCategories }

    if (showCreateDialog) {
        CreateCustomExerciseDialog(
            uiState = uiState,
            onSave = {
                onSaveCustomExercise(it)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Column {
                        Text("Exercise Library", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${filtered.size} moves • $videoCount HD videos",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    FilterChip(
                        selected = libState.filtersExpanded,
                        onClick = {
                            onUpdateLibraryState(false) { it.copy(filtersExpanded = !it.filtersExpanded) }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Toggle filters",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                if (libState.activeFilterCount > 0) "Filters (${libState.activeFilterCount})"
                                else "Filters"
                            )
                        },
                        modifier = Modifier.padding(end = 6.dp).testTag("lib_filters_toggle_btn")
                    )
                    FilterChip(
                        selected = libState.showArchived,
                        onClick = {
                            onUpdateLibraryState(true) { it.copy(showArchived = !it.showArchived) }
                        },
                        label = { Text("Archived") },
                        modifier = Modifier.padding(end = 10.dp).testTag("lib_toggle_archived")
                    )
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Custom") },
                modifier = Modifier.testTag("lib_create_custom_btn")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Pinned Search Bar
            OutlinedTextField(
                value = libState.query,
                onValueChange = { newQuery ->
                    onUpdateLibraryState(true) { it.copy(query = newQuery) }
                },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (libState.query.isNotEmpty()) {
                        IconButton(
                            onClick = { onUpdateLibraryState(true) { it.copy(query = "") } },
                            modifier = Modifier.testTag("lib_clear_search_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                placeholder = { Text("Search 110+ exercises...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("lib_search_input")
            )

            // Pinned View Mode + Sort Control Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                    SegmentedButton(
                        selected = libState.viewMode == 0,
                        onClick = { onUpdateLibraryState(true) { it.copy(viewMode = 0) } },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("lib_mode_organized")
                    ) { Text("Organized", maxLines = 1) }
                    SegmentedButton(
                        selected = libState.viewMode == 1,
                        onClick = { onUpdateLibraryState(true) { it.copy(viewMode = 1) } },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("lib_mode_all")
                    ) { Text("All A–Z", maxLines = 1) }
                }

                Box {
                    OutlinedButton(
                        onClick = { showSortMenu = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("lib_sort_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Sort exercises",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(libState.sortOrder.displayName, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        ExerciseSortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = { Text(order.displayName) },
                                trailingIcon = if (libState.sortOrder == order) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = {
                                    onUpdateLibraryState(true) { it.copy(sortOrder = order) }
                                    showSortMenu = false
                                },
                                modifier = Modifier.testTag("lib_sort_${order.name}")
                            )
                        }
                    }
                }
            }

            // Collapsible Multi-Facet Filter Tray
            AnimatedVisibility(visible = libState.filtersExpanded) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, gymColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        LabeledFilterRow(label = "MUSCLE") {
                            LazyRow(
                                modifier = Modifier.testTag("lib_cat_row"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(ExerciseCategory.entries) { cat ->
                                    FilterChip(
                                        selected = libState.selectedCategory == cat,
                                        onClick = {
                                            onUpdateLibraryState(true) {
                                                it.copy(selectedCategory = if (it.selectedCategory == cat) null else cat)
                                            }
                                        },
                                        label = { Text(cat.displayName) },
                                        modifier = Modifier.testTag("lib_cat_${cat.name}")
                                    )
                                }
                            }
                        }
                        LabeledFilterRow(label = "EQUIP") {
                            LazyRow(
                                modifier = Modifier.testTag("lib_eq_row"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(uiState.equipmentList) { eq ->
                                    FilterChip(
                                        selected = libState.selectedEquipmentId == eq.id,
                                        onClick = {
                                            onUpdateLibraryState(true) {
                                                it.copy(selectedEquipmentId = if (it.selectedEquipmentId == eq.id) null else eq.id)
                                            }
                                        },
                                        label = { Text(eq.name) },
                                        modifier = Modifier.testTag("lib_eq_${eq.name}")
                                    )
                                }
                            }
                        }
                        LabeledFilterRow(label = "TYPE") {
                            LazyRow(
                                modifier = Modifier.testTag("lib_type_row"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(ExerciseType.entries) { t ->
                                    FilterChip(
                                        selected = libState.selectedType == t,
                                        onClick = {
                                            onUpdateLibraryState(true) {
                                                it.copy(selectedType = if (it.selectedType == t) null else t)
                                            }
                                        },
                                        label = { Text(t.displayName) },
                                        modifier = Modifier.testTag("lib_type_${t.name}")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = libState.onlyWithVideo,
                                        onClick = {
                                            onUpdateLibraryState(true) { it.copy(onlyWithVideo = !it.onlyWithVideo) }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.PlayCircleOutline,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text("HD Video") },
                                        modifier = Modifier.testTag("lib_filter_video")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = libState.onlyCustom,
                                        onClick = {
                                            onUpdateLibraryState(true) { it.copy(onlyCustom = !it.onlyCustom) }
                                        },
                                        label = { Text("Custom") },
                                        modifier = Modifier.testTag("lib_filter_custom")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Active Filter Summary Strip (always visible when filtering, even with tray collapsed)
            if (hasActiveFilter) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            Text(
                                "${filtered.size} match${if (filtered.size == 1) "" else "es"}",
                                style = MonoLabelStyle,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 2.dp)
                            )
                        }
                        libState.selectedCategory?.let { cat ->
                            item {
                                ActiveFilterPill(label = cat.displayName) {
                                    onUpdateLibraryState(true) { it.copy(selectedCategory = null) }
                                }
                            }
                        }
                        libState.selectedEquipmentId?.let { eqId ->
                            val name = uiState.equipmentById[eqId]?.name ?: eqId
                            item {
                                ActiveFilterPill(label = name) {
                                    onUpdateLibraryState(true) { it.copy(selectedEquipmentId = null) }
                                }
                            }
                        }
                        libState.selectedType?.let { t ->
                            item {
                                ActiveFilterPill(label = t.displayName) {
                                    onUpdateLibraryState(true) { it.copy(selectedType = null) }
                                }
                            }
                        }
                        if (libState.onlyWithVideo) {
                            item {
                                ActiveFilterPill(label = "HD Video") {
                                    onUpdateLibraryState(true) { it.copy(onlyWithVideo = false) }
                                }
                            }
                        }
                        if (libState.onlyCustom) {
                            item {
                                ActiveFilterPill(label = "Custom") {
                                    onUpdateLibraryState(true) { it.copy(onlyCustom = false) }
                                }
                            }
                        }
                        if (libState.showArchived) {
                            item {
                                ActiveFilterPill(label = "Archived") {
                                    onUpdateLibraryState(true) { it.copy(showArchived = false) }
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = onResetLibraryFilters,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("lib_clear_filters_btn")
                    ) { Text("Clear") }
                }
            }

            // Main Scrollable Content
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("lib_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, gymColors.cardBorder)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text("No exercises match your filters", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Try clearing a filter or broadening your search term.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(onClick = onResetLibraryFilters) {
                                    Text("Clear All Filters")
                                }
                            }
                        }
                    }
                } else if (libState.viewMode == 0 && !hasActiveFilter) {
                    // Quick Muscle Category Cards
                    item(key = "browse_muscles") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Browse by Muscle Group", style = MaterialTheme.typography.titleMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(ExerciseCategory.entries) { cat ->
                                    val accent = categoryAccentColor(cat)
                                    val count = countsByCat[cat] ?: 0
                                    val vidCount = videoCountsByCat[cat] ?: 0
                                    Card(
                                        modifier = Modifier
                                            .width(138.dp)
                                            .clickable {
                                                onUpdateLibraryState(true) { it.copy(selectedCategory = cat) }
                                            }
                                            .testTag("lib_card_cat_${cat.name}"),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(accent.copy(alpha = 0.18f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (cat == ExerciseCategory.CARDIO) Icons.AutoMirrored.Filled.DirectionsRun else Icons.Default.FitnessCenter,
                                                    contentDescription = null,
                                                    tint = accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(cat.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                            Text(
                                                "$count • $vidCount HD",
                                                style = MonoLabelStyle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Beginner Essentials Section
                    if (beginnerEssentials.isNotEmpty()) {
                        item(key = "beginner_essentials") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = gymColors.heroGradientStart.copy(alpha = 0.45f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = gymColors.prGold, modifier = Modifier.size(18.dp))
                                        Text("Start Here • Beginner Essentials", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text(
                                        "Tap any lift to watch its offline step-by-step form demo and common mistakes.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(beginnerEssentials, key = { "ess_${it.id}" }) { ex ->
                                            Column(
                                                modifier = Modifier
                                                    .width(116.dp)
                                                    .clickable { onOpenExerciseDetail(ex.id) },
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                ExerciseMotionThumbnail(exercise = ex, modifier = Modifier.size(72.dp))
                                                Text(
                                                    ex.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Accordion Controls Header
                    item(key = "sections_controls") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Exercises by Muscle Group", style = MaterialTheme.typography.titleMedium)
                            TextButton(
                                onClick = {
                                    onUpdateLibraryState(false) { current ->
                                        val nextCollapsed = if (allSectionsCollapsed) {
                                            emptySet()
                                        } else {
                                            groupedByCategory.map { it.first }.toSet()
                                        }
                                        current.copy(collapsedCategories = nextCollapsed)
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("lib_expand_collapse_all_btn")
                            ) {
                                Text(if (allSectionsCollapsed) "Expand All" else "Collapse All")
                            }
                        }
                    }

                    // Collapsible Muscle Group Accordions
                    groupedByCategory.forEach { (cat, catExercises) ->
                        val accent = categoryAccentColor(cat)
                        val isCollapsed = cat in libState.collapsedCategories
                        item(key = "hdr_${cat.name}") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onUpdateLibraryState(false) { current ->
                                            val updated = if (cat in current.collapsedCategories) {
                                                current.collapsedCategories - cat
                                            } else {
                                                current.collapsedCategories + cat
                                            }
                                            current.copy(collapsedCategories = updated)
                                        }
                                    }
                                    .testTag("lib_section_${cat.name}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                        Text(cat.displayName, style = MaterialTheme.typography.titleMedium)
                                        Surface(
                                            color = accent.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                "${catExercises.size}",
                                                style = MonoLabelStyle,
                                                color = accent,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = if (isCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                        contentDescription = if (isCollapsed) "Expand ${cat.displayName}" else "Collapse ${cat.displayName}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (!isCollapsed) {
                            items(catExercises, key = { "org_${it.id}" }) { ex ->
                                ExerciseLibraryRowCard(
                                    exercise = ex,
                                    muscleName = uiState.musclesById[ex.primaryMuscleId]?.name.orEmpty(),
                                    equipmentName = uiState.equipmentById[ex.equipmentId]?.name.orEmpty(),
                                    onClick = { onOpenExerciseDetail(ex.id) }
                                )
                            }
                        }
                    }
                } else {
                    // Flat Filtered or All A-Z List
                    items(filtered, key = { it.id }) { ex ->
                        ExerciseLibraryRowCard(
                            exercise = ex,
                            muscleName = uiState.musclesById[ex.primaryMuscleId]?.name.orEmpty(),
                            equipmentName = uiState.equipmentById[ex.equipmentId]?.name.orEmpty(),
                            onClick = { onOpenExerciseDetail(ex.id) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(90.dp)) }
            }
        }
    }
}

@Composable
private fun LabeledFilterRow(
    label: String,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MonoLabelStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(50.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}

@Composable
private fun ActiveFilterPill(
    label: String,
    onRemove: () -> Unit
) {
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        trailingIcon = {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove $label filter",
                modifier = Modifier.size(14.dp)
            )
        }
    )
}

@Composable
private fun ExerciseLibraryRowCard(
    exercise: Exercise,
    muscleName: String,
    equipmentName: String,
    onClick: () -> Unit
) {
    val gymColors = LocalGymColors.current
    val accent = categoryAccentColor(exercise.category)
    val hasVideo = ExerciseVideoCatalog.videoFileByExerciseId.containsKey(exercise.id)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("lib_item_${exercise.name}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, gymColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExerciseMotionThumbnail(exercise = exercise)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$muscleName • $equipmentName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = exercise.exerciseType.displayName,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                    Surface(
                        color = if (hasVideo) MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (hasVideo) "HD Video" else "Demo",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasVideo) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (exercise.suggestedRepMin != null && exercise.suggestedRepMax != null) {
                        Text(
                            text = "${exercise.suggestedRepMin}–${exercise.suggestedRepMax} reps",
                            style = MonoLabelStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (exercise.isCustom || exercise.isArchived) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (exercise.isArchived) "Archived" else "Custom",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Open form demo",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun CreateCustomExerciseDialog(
    uiState: MainUiState,
    onSave: (Exercise) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ExerciseCategory.SHOULDERS) }
    var equipmentId by remember { mutableStateOf("eq_barbell") }
    var type by remember { mutableStateOf(ExerciseType.COMPOUND) }
    var error by remember { mutableStateOf<String?>(null) }

    val primaryMuscleId = remember(category, uiState.muscleGroups) {
        uiState.muscleGroups.firstOrNull { it.category == category.name }?.id
            ?: uiState.muscleGroups.firstOrNull()?.id
            ?: "mg_full_body"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Exercise") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 100) name = it; error = null },
                    label = { Text("Exercise Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_ex_name_input")
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
                Text("Category", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(ExerciseCategory.entries) { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(c.displayName) },
                            modifier = Modifier.testTag("custom_ex_cat_${c.name}")
                        )
                    }
                }
                Text("Equipment", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(uiState.equipmentList) { eq ->
                        FilterChip(
                            selected = equipmentId == eq.id,
                            onClick = { equipmentId = eq.id },
                            label = { Text(eq.name) },
                            modifier = Modifier.testTag("custom_ex_eq_${eq.name}")
                        )
                    }
                }
                Text("Type", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(ExerciseType.entries) { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.displayName) },
                            modifier = Modifier.testTag("custom_ex_type_${t.name}")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        error = "Name is required"
                        return@Button
                    }
                    onSave(
                        Exercise(
                            id = "",
                            name = name.trim(),
                            category = category,
                            primaryMuscleId = primaryMuscleId,
                            equipmentId = equipmentId,
                            exerciseType = type,
                            startingPosition = "Custom exercise added locally.",
                            executionSteps = listOf("Perform with controlled form and full range of motion."),
                            commonMistakes = emptyList(),
                            suggestedRepMin = 8,
                            suggestedRepMax = 12,
                            isCustom = true
                        )
                    )
                },
                modifier = Modifier.testTag("custom_ex_save_btn")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
