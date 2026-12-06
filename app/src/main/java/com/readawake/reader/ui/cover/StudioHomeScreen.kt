package com.readawake.reader.ui.cover

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readawake.reader.domain.AppWindowSizeClass
import com.readawake.reader.domain.CoverPageData
import com.readawake.reader.domain.CoverTemplateId
import com.readawake.reader.domain.LocalAdaptiveLayoutSpec
import com.readawake.reader.domain.SuAccentPreset
import com.readawake.reader.domain.UniversityProfile
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioHomeScreen(
    viewModel: StudioHomeViewModel,
    onCreateCover: (templateId: CoverTemplateId?) -> Unit,
    onEditCover: (coverId: Long) -> Unit,
    onDuplicateCover: (coverId: Long) -> Unit,
    onOpenSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val layoutSpec = LocalAdaptiveLayoutSpec.current
    val horizontalPad = layoutSpec.horizontalPaddingDp.dp

    var showUniversityPicker by remember { mutableStateOf(false) }
    var editingUniversity by remember { mutableStateOf<UniversityProfile?>(null) }
    var showCreateUniversityDialog by remember { mutableStateOf(false) }
    var coverPendingDelete by remember { mutableStateOf<CoverPageData?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val profileMap = remember(uiState.availableUniversities) {
        uiState.availableUniversities.associateBy { it.id }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Cover Studio",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Multi-University A4 Cover Generator",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        val constrainedModifier = if (layoutSpec.windowSizeClass == AppWindowSizeClass.EXPANDED) {
            Modifier.widthIn(max = 900.dp).fillMaxWidth()
        } else {
            Modifier.fillMaxWidth()
        }

        LazyColumn(
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = 6.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 1. Active University Switcher Pill
            item(key = "active_university_switcher") {
                Box(modifier = constrainedModifier) {
                    ActiveUniversitySwitcherPill(
                        activeProfile = uiState.activeUniversity,
                        onClick = { showUniversityPicker = true }
                    )
                }
            }

            // 2. Hero Create Card + Quick-Start Templates
            item(key = "studio_hero_launcher") {
                Box(modifier = constrainedModifier) {
                    StudioHeroLaunchCard(
                        activeProfile = uiState.activeUniversity,
                        savedCoversCount = uiState.coverHistory.size,
                        onSwitchUniversity = { showUniversityPicker = true },
                        onNewCover = { onCreateCover(null) },
                        onSelectTemplate = { tpl -> onCreateCover(tpl) }
                    )
                }
            }

            // 3. Saved Cover History Header & Search
            item(key = "history_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = constrainedModifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = "Saved Cover History",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${uiState.filteredCovers.size} of ${uiState.coverHistory.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (uiState.coverHistory.isNotEmpty()) {
                item(key = "history_search") {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = viewModel::onSearchQueryChange,
                        placeholder = { Text("Search course, topic, or university...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = constrainedModifier
                    )
                }
            }

            if (uiState.filteredCovers.isEmpty()) {
                item(key = "history_empty") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = constrainedModifier
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (uiState.coverHistory.isEmpty()) {
                                    "No Saved Cover Pages Yet"
                                } else {
                                    "No matching saved cover pages"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (uiState.coverHistory.isEmpty()) {
                                    "Create print-ready A4 cover pages for Sonargaon University or add your own college/university preset."
                                } else {
                                    "Try clearing your search query."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (layoutSpec.windowSizeClass == AppWindowSizeClass.COMPACT) {
                items(uiState.filteredCovers, key = { it.id }) { cover ->
                    val uni = profileMap[cover.universityProfileId] ?: UniversityProfile.OFFICIAL_SU_PRESET
                    Box(modifier = constrainedModifier) {
                        SavedCoverHistoryCard(
                            cover = cover,
                            universityProfile = uni,
                            onEdit = { onEditCover(cover.id) },
                            onDuplicate = { onDuplicateCover(cover.id) },
                            onDelete = { coverPendingDelete = cover }
                        )
                    }
                }
            } else {
                val rows = uiState.filteredCovers.chunked(2)
                items(rows, key = { pair -> "row_${pair.first().id}" }) { rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = constrainedModifier
                    ) {
                        rowItems.forEach { cover ->
                            val uni = profileMap[cover.universityProfileId]
                                ?: UniversityProfile.OFFICIAL_SU_PRESET
                            Box(modifier = Modifier.weight(1f)) {
                                SavedCoverHistoryCard(
                                    cover = cover,
                                    universityProfile = uni,
                                    onEdit = { onEditCover(cover.id) },
                                    onDuplicate = { onDuplicateCover(cover.id) },
                                    onDelete = { coverPendingDelete = cover }
                                )
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    if (showUniversityPicker) {
        UniversityProfilePickerSheet(
            profiles = uiState.availableUniversities,
            activeProfileId = uiState.activeUniversity.id,
            onSelectProfile = { chosen ->
                viewModel.selectUniversityProfile(chosen.id)
                showUniversityPicker = false
            },
            onAddProfile = {
                showUniversityPicker = false
                editingUniversity = null
                showCreateUniversityDialog = true
            },
            onEditProfile = { profile ->
                showUniversityPicker = false
                editingUniversity = profile
                showCreateUniversityDialog = true
            },
            onDeleteProfile = { profile ->
                viewModel.deleteUniversityProfile(profile.id)
            },
            onDismiss = { showUniversityPicker = false }
        )
    }

    if (showCreateUniversityDialog) {
        UniversityProfileEditorDialog(
            initialProfile = editingUniversity,
            onDismiss = { showCreateUniversityDialog = false },
            onSave = { submission ->
                viewModel.saveUniversityProfile(submission)
                showCreateUniversityDialog = false
            }
        )
    }

    val pendingDeleteCover = coverPendingDelete
    if (pendingDeleteCover != null) {
        val coverTitle = listOfNotNull(
            pendingDeleteCover.courseCode.takeIf { it.isNotBlank() },
            pendingDeleteCover.resolvedDocumentTypeTitle
        ).joinToString(" · ")
        AlertDialog(
            onDismissRequest = { coverPendingDelete = null },
            title = { Text("Delete Cover Page?") },
            text = { Text("Remove \"$coverTitle\" from Cover Page History?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCoverPage(pendingDeleteCover.id)
                        coverPendingDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { coverPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StudioHeroLaunchCard(
    activeProfile: UniversityProfile,
    savedCoversCount: Int,
    onSwitchUniversity: () -> Unit,
    onNewCover: () -> Unit,
    onSelectTemplate: (CoverTemplateId) -> Unit
) {
    val brandPrimary = Color(activeProfile.primaryColorArgb)
    val brandSecondary = Color(activeProfile.secondaryColorArgb)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            brandPrimary.copy(alpha = 0.14f),
                            brandSecondary.copy(alpha = 0.08f)
                        )
                    )
                )
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        UniversityMiniBadge(profile = activeProfile, size = 46.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "${activeProfile.sanitizedShortCode()} Cover Workspace",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "5 A4 templates · Auto profile · PDF merge · $savedCoversCount saved",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onSwitchUniversity) {
                            Text("Universities")
                        }
                        Button(
                            onClick = onNewCover,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create Cover", maxLines = 1)
                        }
                    }
                }

                // Quick-Start Templates
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Quick Start by Template",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        CoverTemplateId.entries.forEach { tpl ->
                            AssistChip(
                                onClick = { onSelectTemplate(tpl) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesomeMosaic,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(tpl.label, maxLines = 1) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedCoverHistoryCard(
    cover: CoverPageData,
    universityProfile: UniversityProfile,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH) }
    val stripeArgb = if (cover.accentColorId == SuAccentPreset.PROFILE_BRAND_ID) {
        universityProfile.primaryColorArgb
    } else {
        cover.effectiveAccentPreset.colorArgb
    }
    val heading = listOfNotNull(
        cover.courseCode.trim().takeIf { it.isNotBlank() },
        cover.resolvedDocumentTypeTitle
    ).joinToString(" · ")
    val subtitle = cover.topicTitle.trim()
        .ifBlank { cover.courseTitle.trim() }
        .ifBlank { "${cover.departmentCode} · ${cover.semester}".trim(' ', '·') }

    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(74.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(stripeArgb))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(universityProfile.primaryColorArgb).copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = universityProfile.sanitizedShortCode(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(universityProfile.primaryColorArgb),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = cover.templateId.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = cover.submissionDate.format(dateFormatter),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                Text(
                    text = heading,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit cover",
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(onClick = onDuplicate, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Duplicate cover",
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete cover",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}
