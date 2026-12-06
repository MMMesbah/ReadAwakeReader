package com.readawake.reader.ui.cover

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.readawake.reader.R
import com.readawake.reader.domain.InstitutionSemesterSystem
import com.readawake.reader.domain.UniversityProfile
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class UniversityProfileEditorSubmission(
    val existingId: String?,
    val createdAt: Long,
    val name: String,
    val shortCode: String,
    val tagline: String,
    val address: String,
    val semesterSystem: InstitutionSemesterSystem,
    val primaryColorArgb: Long,
    val secondaryColorArgb: Long,
    val customDepartments: List<String>,
    val existingCrestPath: String?,
    val existingBannerPath: String?,
    val existingCampusPhotoPath: String?,
    val newCrestUri: Uri?,
    val newBannerUri: Uri?,
    val newCampusPhotoUri: Uri?,
    val clearCrest: Boolean,
    val clearBanner: Boolean,
    val clearCampusPhoto: Boolean
)

@Composable
internal fun ActiveUniversitySwitcherPill(
    activeProfile: UniversityProfile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            UniversityMiniBadge(
                profile = activeProfile,
                size = 28.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = activeProfile.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (activeProfile.isOfficialPreset) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color(activeProfile.primaryColorArgb).copy(alpha = 0.14f)
                        }
                    ) {
                        Text(
                            text = if (activeProfile.isOfficialPreset) {
                                "Official"
                            } else {
                                activeProfile.sanitizedShortCode()
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (activeProfile.isOfficialPreset) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                Color(activeProfile.primaryColorArgb)
                            },
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = "Switch university",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun UniversityMiniBadge(
    profile: UniversityProfile,
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    if (profile.id == UniversityProfile.OFFICIAL_SU_ID) {
        Surface(
            color = Color.White,
            shape = CircleShape,
            shadowElevation = 1.dp,
            border = BorderStroke(1.dp, Color(0xFF302080).copy(alpha = 0.28f)),
            modifier = modifier.size(size)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(3.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.su_logo),
                    contentDescription = profile.name,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        return
    }

    val crestBmp by rememberLocalPathBitmap(profile.crestLogoPath)
    if (crestBmp != null && !crestBmp!!.isRecycled) {
        Surface(
            color = Color.White,
            shape = CircleShape,
            border = BorderStroke(1.dp, Color(profile.primaryColorArgb).copy(alpha = 0.35f)),
            modifier = modifier.size(size)
        ) {
            Image(
                bitmap = crestBmp!!.asImageBitmap(),
                contentDescription = profile.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(profile.primaryColorArgb),
                            Color(profile.secondaryColorArgb)
                        )
                    )
                )
        ) {
            Text(
                text = profile.sanitizedShortCode().take(3),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UniversityProfilePickerSheet(
    profiles: List<UniversityProfile>,
    activeProfileId: String,
    onSelectProfile: (UniversityProfile) -> Unit,
    onAddProfile: () -> Unit,
    onEditProfile: (UniversityProfile) -> Unit,
    onDeleteProfile: (UniversityProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var profilePendingDelete by remember { mutableStateOf<UniversityProfile?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Select University / College",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "All 5 A4 templates adapt automatically to the selected institution.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
            ) {
                items(profiles, key = { it.id }) { profile ->
                    val isSelected = profile.id == activeProfileId
                    Surface(
                        onClick = { onSelectProfile(profile) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            UniversityMiniBadge(profile = profile, size = 38.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = profile.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (profile.isOfficialPreset) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Text(
                                                text = "Official",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = buildString {
                                        append(profile.sanitizedShortCode())
                                        append(" · ")
                                        append(profile.semesterSystem.shortLabel)
                                        if (profile.tagline.isNotBlank()) {
                                            append(" · ")
                                            append(profile.tagline)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (!profile.isOfficialPreset) {
                                IconButton(
                                    onClick = { onEditProfile(profile) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit ${profile.name}",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { profilePendingDelete = profile },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete ${profile.name}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Active",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onAddProfile,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 22.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Add University / College",
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }

    val pendingDelete = profilePendingDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { profilePendingDelete = null },
            title = { Text("Delete University Profile?") },
            text = {
                Text("Remove \"${pendingDelete.name}\"? Existing saved cover pages will automatically keep displaying with default styling.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProfile(pendingDelete)
                        profilePendingDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { profilePendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
internal fun UniversityProfileEditorDialog(
    initialProfile: UniversityProfile?,
    onDismiss: () -> Unit,
    onSave: (UniversityProfileEditorSubmission) -> Unit
) {
    val isEditing = initialProfile != null && !initialProfile.isOfficialPreset
    var name by remember { mutableStateOf(initialProfile?.name.orEmpty()) }
    var shortCode by remember { mutableStateOf(initialProfile?.shortCode.orEmpty()) }
    var tagline by remember { mutableStateOf(initialProfile?.tagline.orEmpty()) }
    var address by remember { mutableStateOf(initialProfile?.address.orEmpty()) }
    var semesterSystem by remember {
        mutableStateOf(initialProfile?.semesterSystem ?: InstitutionSemesterSystem.TRI_SEMESTER)
    }
    var primaryColorArgb by remember {
        mutableLongStateOf(initialProfile?.primaryColorArgb ?: UniversityProfile.ACADEMIC_COLOR_PALETTE[0].colorArgb)
    }
    var secondaryColorArgb by remember {
        mutableLongStateOf(initialProfile?.secondaryColorArgb ?: UniversityProfile.ACADEMIC_COLOR_PALETTE[1].colorArgb)
    }
    var departmentsInput by remember {
        mutableStateOf(initialProfile?.customDepartments?.joinToString(", ").orEmpty())
    }

    var newCrestUri by remember { mutableStateOf<Uri?>(null) }
    var newBannerUri by remember { mutableStateOf<Uri?>(null) }
    var newCampusPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var clearCrest by remember { mutableStateOf(false) }
    var clearBanner by remember { mutableStateOf(false) }
    var clearCampusPhoto by remember { mutableStateOf(false) }

    val crestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            newCrestUri = uri
            clearCrest = false
        }
    }
    val bannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            newBannerUri = uri
            clearBanner = false
        }
    }
    val campusPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            newCampusPhotoUri = uri
            clearCampusPhoto = false
        }
    }

    val effectiveCrestPath = if (clearCrest) null else initialProfile?.crestLogoPath
    val effectiveBannerPath = if (clearBanner) null else initialProfile?.bannerLogoPath
    val effectiveCampusPath = if (clearCampusPhoto) null else initialProfile?.campusPhotoPath

    val canSave = name.trim().isNotEmpty() && shortCode.trim().isNotEmpty()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isEditing) "Edit University Profile" else "Add University / College",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Institution Name *") },
                        placeholder = { Text("e.g. Dhaka International University") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = shortCode,
                        onValueChange = { input ->
                            if (input.length <= 10) shortCode = input
                        },
                        label = { Text("Short Code / Acronym *") },
                        placeholder = { Text("e.g. DIU, NSU, NU") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = tagline,
                        onValueChange = { tagline = it },
                        label = { Text("Tagline / Motto (Optional)") },
                        placeholder = { Text("e.g. Knowledge is Power") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Campus Address (Optional)") },
                        placeholder = { Text("Shown at footer of generated cover pages") },
                        maxLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Semester System",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        InstitutionSemesterSystem.entries.forEach { system ->
                            FilterChip(
                                selected = semesterSystem == system,
                                onClick = { semesterSystem = system },
                                label = { Text(system.label, maxLines = 1) }
                            )
                        }
                    }

                    Text(
                        text = "Upload Logos & Campus Photo",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ProfileAssetUploadCard(
                            title = "Crest Logo",
                            subtitle = "PNG recommended",
                            uri = newCrestUri,
                            existingPath = effectiveCrestPath,
                            onPick = {
                                crestLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onClear = {
                                newCrestUri = null
                                clearCrest = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ProfileAssetUploadCard(
                            title = "Banner Logo",
                            subtitle = "Optional",
                            uri = newBannerUri,
                            existingPath = effectiveBannerPath,
                            onPick = {
                                bannerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onClear = {
                                newBannerUri = null
                                clearBanner = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ProfileAssetUploadCard(
                            title = "Campus Photo",
                            subtitle = "Optional",
                            uri = newCampusPhotoUri,
                            existingPath = effectiveCampusPath,
                            onPick = {
                                campusPhotoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onClear = {
                                newCampusPhotoUri = null
                                clearCampusPhoto = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    BrandColorPaletteRow(
                        title = "Primary Brand Color",
                        selectedArgb = primaryColorArgb,
                        onSelect = { primaryColorArgb = it }
                    )

                    BrandColorPaletteRow(
                        title = "Secondary Accent Color",
                        selectedArgb = secondaryColorArgb,
                        onSelect = { secondaryColorArgb = it }
                    )

                    OutlinedTextField(
                        value = departmentsInput,
                        onValueChange = { departmentsInput = it },
                        label = { Text("Departments (Optional, comma-separated)") },
                        placeholder = { Text("CSE, EEE, BBA, English, Law") },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(
                                UniversityProfileEditorSubmission(
                                    existingId = initialProfile?.id?.takeIf { !initialProfile.isOfficialPreset },
                                    createdAt = initialProfile?.createdAt ?: 0L,
                                    name = name.trim(),
                                    shortCode = shortCode.trim(),
                                    tagline = tagline.trim(),
                                    address = address.trim(),
                                    semesterSystem = semesterSystem,
                                    primaryColorArgb = primaryColorArgb,
                                    secondaryColorArgb = secondaryColorArgb,
                                    customDepartments = UniversityProfile.parseDepartmentsInput(departmentsInput),
                                    existingCrestPath = effectiveCrestPath,
                                    existingBannerPath = effectiveBannerPath,
                                    existingCampusPhotoPath = effectiveCampusPath,
                                    newCrestUri = newCrestUri,
                                    newBannerUri = newBannerUri,
                                    newCampusPhotoUri = newCampusPhotoUri,
                                    clearCrest = clearCrest,
                                    clearBanner = clearBanner,
                                    clearCampusPhoto = clearCampusPhoto
                                )
                            )
                        },
                        enabled = canSave
                    ) {
                        Text(if (isEditing) "Save Changes" else "Create University")
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandColorPaletteRow(
    title: String,
    selectedArgb: Long,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            UniversityProfile.ACADEMIC_COLOR_PALETTE.forEach { option ->
                val selected = selectedArgb == option.colorArgb
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(option.colorArgb) }
                        .padding(vertical = 4.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(option.colorArgb))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    Color.White.copy(alpha = 0.5f)
                                },
                                shape = CircleShape
                            )
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = option.label,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileAssetUploadCard(
    title: String,
    subtitle: String,
    uri: Uri?,
    existingPath: String?,
    onPick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bmp by rememberAssetPreviewBitmap(uri = uri, path = existingPath)
    val hasImage = bmp != null && !bmp!!.isRecycled
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Surface(
            onClick = onPick,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                if (hasImage) {
                    Image(
                        bitmap = bmp!!.asImageBitmap(),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.62f))
                            .clickable(onClick = onClear)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Remove $title",
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.AddPhotoAlternate,
                            contentDescription = title,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Upload",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun rememberLocalPathBitmap(path: String?) =
    produceState<Bitmap?>(initialValue = null, key1 = path) {
        val trimmed = path?.trim().orEmpty()
        if (trimmed.isBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            decodeSampledFileThumbnail(trimmed, maxW = 200, maxH = 200)
        }
    }

@Composable
private fun rememberAssetPreviewBitmap(
    uri: Uri?,
    path: String?
): androidx.compose.runtime.State<Bitmap?> {
    val appContext = LocalContext.current.applicationContext
    return produceState<Bitmap?>(initialValue = null, key1 = uri, key2 = path) {
        value = withContext(Dispatchers.IO) {
            when {
                uri != null -> runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    appContext.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, bounds)
                    }
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = computeAssetSampleSize(bounds.outWidth, bounds.outHeight, 280, 220)
                    }
                    appContext.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, opts)
                    }
                }.getOrNull()
                !path.isNullOrBlank() -> decodeSampledFileThumbnail(path, maxW = 280, maxH = 220)
                else -> null
            }
        }
    }
}

private fun decodeSampledFileThumbnail(path: String, maxW: Int, maxH: Int): Bitmap? = runCatching {
    val file = File(path.trim())
    if (!file.exists()) return@runCatching null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    val opts = BitmapFactory.Options().apply {
        inSampleSize = computeAssetSampleSize(bounds.outWidth, bounds.outHeight, maxW, maxH)
    }
    BitmapFactory.decodeFile(file.absolutePath, opts)
}.getOrNull()

private fun computeAssetSampleSize(outW: Int, outH: Int, maxW: Int, maxH: Int): Int {
    var sample = 1
    while (outW / sample > maxW || outH / sample > maxH) {
        sample *= 2
    }
    return sample.coerceAtLeast(1)
}
