package com.attan.forge.ui.screens.progress

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.attan.forge.ForgeApp
import com.attan.forge.core.theme.ForgeTheme
import com.attan.forge.core.theme.JetBrainsMonoFamily
import com.attan.forge.core.util.FormatUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.attan.forge.data.model.PhotoPoseSpec
import com.attan.forge.data.seed.WorkoutPlanSeed
import com.attan.forge.ui.components.ForgeCard
import com.attan.forge.ui.components.ForgePillBadge
import com.attan.forge.ui.components.PoseGuideCanvas
import com.attan.forge.ui.viewmodel.MainUiState
import java.io.File
import java.time.LocalDate

@Composable
fun PhotoStudioScreen(
    state: MainUiState,
    onSavePhoto: (date: String, poseId: String, poseName: String, subShot: String, filePath: String) -> Unit,
    onDeletePhoto: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var selectedPose by remember { mutableStateOf(WorkoutPlanSeed.PHOTO_POSES.first()) }
    var selectedSubShot by remember(selectedPose) { mutableStateOf(selectedPose.subShots.first()) }
    var showCamera by remember { mutableStateOf(false) }
    var useFrontCam by remember { mutableStateOf(true) }
    var ghostOpacity by remember { mutableFloatStateOf(0.32f) }
    var showOutlineGuide by remember { mutableStateOf(true) }
    var compareSplit by remember { mutableFloatStateOf(0.5f) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
        if (granted) showCamera = true
    }

    // Store photos directly in app-external progress_photos/ so zero duplicates exist,
    // Antigravity can pull + verify + delete over USB, and uninstall wipes them automatically!
    val photoDir = remember { File(context.getExternalFilesDir(null), "progress_photos").apply { mkdirs() } }
    val today = remember { LocalDate.now() }
    val todayStr = today.toString()
    val startDate = remember(state.prefs.planStartDate) { FormatUtils.parseDate(state.prefs.planStartDate) }
    val isBaselineDay0 = today.isBefore(startDate)

    // System confirmation dialog to DELETE/MOVE original imported gallery image so Pixel 4 saves storage!
    val deleteOriginalLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { /* If user confirmed, original gallery file is moved/removed cleanly! */ }

    val pickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val safeSub = selectedSubShot.lowercase().replace(" ", "_")
                val dest = File(photoDir, "${todayStr}_${selectedPose.poseId}_${safeSub}_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { out -> input.copyTo(out) }
                }
                onSavePhoto(todayStr, selectedPose.poseId, selectedPose.name, selectedSubShot, dest.absolutePath)

                // Move original: request clean deletion from Gallery on Android 11+ (Pixel 4 Android 13!)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && uri.scheme == "content") {
                    runCatching {
                        val pi = MediaStore.createDeleteRequest(context.contentResolver, listOf(uri))
                        deleteOriginalLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                    }
                }
            }
        }
    }

    val matchingPhotos = remember(state.photos, selectedPose, selectedSubShot) {
        state.photos.filter { it.poseId == selectedPose.poseId && it.subShot == selectedSubShot }
            .sortedBy { it.date }
    }
    val localMatching = remember(matchingPhotos) { matchingPhotos.filter { File(it.filePath).exists() } }
    val latestGhost = localMatching.lastOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ForgeTheme.colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        if (showCamera && hasCameraPermission) {
            BackHandler { showCamera = false }
            CameraGhostOverlayView(
                pose = selectedPose,
                subShot = selectedSubShot,
                ghostFilePath = latestGhost?.filePath,
                ghostOpacity = ghostOpacity,
                showOutlineGuide = showOutlineGuide,
                onToggleOutline = { showOutlineGuide = !showOutlineGuide },
                useFrontCam = useFrontCam,
                onFlip = { useFrontCam = !useFrontCam },
                onOpacityChange = { ghostOpacity = it },
                onCaptured = { path ->
                    showCamera = false
                    onSavePhoto(todayStr, selectedPose.poseId, selectedPose.name, selectedSubShot, path)
                },
                onClose = { showCamera = false },
                outputDir = photoDir,
                dateStr = todayStr,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(ForgeTheme.colors.surface)
                                .border(1.dp, ForgeTheme.colors.border, CircleShape)
                                .clickable { onBack() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = ForgeTheme.colors.textPrimary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isBaselineDay0) "BASELINE DAY 0 · PHOTO STUDIO" else "PROGRESS PHOTO STUDIO",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isBaselineDay0) ForgeTheme.colors.lime else ForgeTheme.colors.legsViolet,
                                fontWeight = FontWeight.Bold,
                            )
                            Text("6 Reference Poses", style = MaterialTheme.typography.headlineMedium, color = ForgeTheme.colors.textPrimary)
                        }
                        val posesDoneToday = WorkoutPlanSeed.PHOTO_POSES.count { pose ->
                            state.photos.any { it.date == todayStr && it.poseId == pose.poseId }
                        }
                        ForgePillBadge(
                            "$posesDoneToday/6 TODAY",
                            if (posesDoneToday >= 6) ForgeTheme.colors.success else ForgeTheme.colors.legsViolet,
                        )
                    }
                }

                item {
                    ForgeCard(containerColor = ForgeTheme.colors.legsViolet.copy(alpha = 0.08f), contentPadding = 12.dp) {
                        Text(
                            "Morning fasted, same lighting, camera at chest height ~1.5–2 m, NO wrist wraps. Imported photos move into app storage so your gallery stays light & clean!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ForgeTheme.colors.textPrimary,
                        )
                    }
                }

                // Pose Selector Pills
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WorkoutPlanSeed.PHOTO_POSES.forEach { pose ->
                            val sel = selectedPose.poseId == pose.poseId
                            val doneToday = state.photos.any { it.date == todayStr && it.poseId == pose.poseId }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (sel) ForgeTheme.colors.legsViolet else ForgeTheme.colors.surface)
                                    .border(
                                        1.dp,
                                        if (sel) ForgeTheme.colors.legsViolet else if (doneToday) ForgeTheme.colors.success.copy(alpha = 0.55f) else ForgeTheme.colors.border,
                                        RoundedCornerShape(14.dp),
                                    )
                                    .clickable { selectedPose = pose }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                            ) {
                                Text(
                                    (if (doneToday && !sel) "✓ " else "") + "${pose.poseNumber}. ${pose.name.substringBefore(" (")}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sel) ForgeTheme.colors.onLime else if (doneToday) ForgeTheme.colors.success else ForgeTheme.colors.textSecondary,
                                )
                            }
                        }
                    }
                }

                // Active Pose Detail + Animated Silhouette Reference + Actions!
                item {
                    ForgeCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            ForgePillBadge(if (isBaselineDay0) "DAY 0 · POSE ${selectedPose.poseNumber}" else "POSE ${selectedPose.poseNumber}", ForgeTheme.colors.legsViolet)
                            selectedPose.subShots.forEach { sub ->
                                val sel = selectedSubShot == sub
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (sel) ForgeTheme.colors.lime else ForgeTheme.colors.surfaceElevated)
                                        .clickable { selectedSubShot = sub }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(sub, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (sel) ForgeTheme.colors.onLime else ForgeTheme.colors.textSecondary)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(selectedPose.name, style = MaterialTheme.typography.titleLarge, color = ForgeTheme.colors.textPrimary)
                        Spacer(Modifier.height(8.dp))

                        // ★ Live Animated Pose Reference Card!
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(206.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(ForgeTheme.colors.background)
                                .border(1.dp, ForgeTheme.colors.legsViolet.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
                        ) {
                            PoseGuideCanvas(
                                poseId = selectedPose.poseId,
                                subShot = selectedSubShot,
                                outlineColor = ForgeTheme.colors.lime,
                                outlineOnly = false,
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                            )
                            ForgePillBadge(
                                text = "ANIMATED POSE GUIDE",
                                accent = ForgeTheme.colors.legsViolet,
                                modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(selectedPose.execution, style = MaterialTheme.typography.bodyMedium, color = ForgeTheme.colors.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text("Tracks: ${selectedPose.tracks}", style = MaterialTheme.typography.labelSmall, color = ForgeTheme.colors.lime)

                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    if (hasCameraPermission) showCamera = true
                                    else permLauncher.launch(Manifest.permission.CAMERA)
                                },
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = ForgeTheme.colors.lime, contentColor = ForgeTheme.colors.onLime),
                            ) {
                                Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ghost Camera", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Button(
                                onClick = { pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = ForgeTheme.colors.surfaceElevated, contentColor = ForgeTheme.colors.textPrimary),
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("From Gallery", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }

                // Compare Slider when 2+ local shots exist
                if (localMatching.size >= 2) {
                    item {
                        val first = localMatching.first()
                        val last = localMatching.last()
                        ForgeCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Compare, null, tint = ForgeTheme.colors.lime, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Compare: ${FormatUtils.monthDay(first.date)} vs ${FormatUtils.monthDay(last.date)}", style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                            }
                            Spacer(Modifier.height(10.dp))
                            Box(modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f).clip(RoundedCornerShape(16.dp))) {
                                AsyncImage(model = File(first.filePath), contentDescription = "Before", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                AsyncImage(model = File(last.filePath), contentDescription = "After", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().alpha(compareSplit))
                            }
                            Slider(
                                value = compareSplit,
                                onValueChange = { compareSplit = it },
                                colors = SliderDefaults.colors(thumbColor = ForgeTheme.colors.lime, activeTrackColor = ForgeTheme.colors.lime),
                            )
                        }
                    }
                }

                // Saved shots (gracefully marks shots moved off-phone to PC!)
                item {
                    if (matchingPhotos.isEmpty()) {
                        ForgeCard(contentPadding = 18.dp) {
                            Text(
                                "No shots yet for ${selectedPose.name} ($selectedSubShot). Zero-shame baseline starts right now — future you will love seeing Day 0!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ForgeTheme.colors.textSecondary,
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            matchingPhotos.reversed().forEach { entry ->
                                val existsLocally = File(entry.filePath).exists()
                                ForgeCard(contentPadding = 10.dp) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (existsLocally) {
                                            AsyncImage(
                                                model = File(entry.filePath),
                                                contentDescription = entry.poseName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(width = 62.dp, height = 84.dp).clip(RoundedCornerShape(12.dp)),
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 62.dp, height = 84.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(ForgeTheme.colors.surfaceElevated)
                                                    .border(1.dp, ForgeTheme.colors.success.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Icon(Icons.Rounded.CheckCircle, null, tint = ForgeTheme.colors.success, modifier = Modifier.size(20.dp))
                                                    Text("On PC", fontSize = 9.sp, color = ForgeTheme.colors.success, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(FormatUtils.shortDate(entry.date), style = MaterialTheme.typography.titleMedium, color = ForgeTheme.colors.textPrimary)
                                            Text(
                                                "${entry.poseName} · ${entry.subShot}" + if (!existsLocally) " · Moved to PC archive" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ForgeTheme.colors.textSecondary,
                                            )
                                        }
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            "Delete",
                                            tint = ForgeTheme.colors.danger,
                                            modifier = Modifier.size(22.dp).clickable { onDeletePhoto(entry.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraGhostOverlayView(
    pose: PhotoPoseSpec,
    subShot: String,
    ghostFilePath: String?,
    ghostOpacity: Float,
    showOutlineGuide: Boolean,
    onToggleOutline: () -> Unit,
    useFrontCam: Boolean,
    onFlip: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onCaptured: (String) -> Unit,
    onClose: () -> Unit,
    outputDir: File,
    dateStr: String,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val imageCapture = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build() }
    val previewView = remember { PreviewView(context) }
    var timerSeconds by remember { mutableIntStateOf(3) }
    var countdownLeft by remember { mutableIntStateOf(0) }
    var capturingFlash by remember { mutableStateOf(false) }

    fun fireShutter() {
        capturingFlash = true
        val safeSub = subShot.lowercase().replace(" ", "_")
        val file = File(outputDir, "${dateStr}_${pose.poseId}_${safeSub}_${System.currentTimeMillis()}.jpg")
        val opts = ImageCapture.OutputFileOptions.Builder(file).build()
        imageCapture.takePicture(opts, ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                capturingFlash = false
                onCaptured(file.absolutePath)
            }
            override fun onError(exception: ImageCaptureException) {
                capturingFlash = false
                onClose()
            }
        })
    }

    LaunchedEffect(useFrontCam) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            runCatching {
                val provider = future.get()
                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                val selector = if (useFrontCam) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        // Previous photo onion-skin ghost overlay!
        if (ghostFilePath != null && File(ghostFilePath).exists()) {
            AsyncImage(
                model = File(ghostFilePath),
                contentDescription = "Ghost overlay",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(ghostOpacity),
            )
        }

        // ★ Animated Pose Outline Overlay directly over CameraX viewfinder!
        if (showOutlineGuide) {
            PoseGuideCanvas(
                poseId = pose.poseId,
                subShot = subShot,
                outlineColor = Color(0xFFCEFF3E),
                outlineOnly = true,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 64.dp, bottom = 160.dp, start = 20.dp, end = 20.dp),
            )
        }

        // Chest-height & center alignment reticle guide
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 12f))
            drawLine(Color(0xFF38BDF8).copy(alpha = 0.45f), Offset(size.width / 2f, size.height * 0.14f), Offset(size.width / 2f, size.height * 0.78f), 2f, pathEffect = dash)
            drawLine(Color(0xFF38BDF8).copy(alpha = 0.45f), Offset(size.width * 0.10f, size.height * 0.34f), Offset(size.width * 0.90f, size.height * 0.34f), 2f, pathEffect = dash)
        }

        // Top HUD
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp).align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ForgePillBadge("${pose.name.substringBefore(" (")} · $subShot", ForgeTheme.colors.lime)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (showOutlineGuide) Color(0xFFCEFF3E).copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.6f))
                        .border(1.dp, if (showOutlineGuide) Color(0xFFCEFF3E) else Color.White.copy(alpha = 0.3f), RoundedCornerShape(50))
                        .clickable { onToggleOutline() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PersonOutline, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Outline", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .clickable { onClose() }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text("CLOSE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Bottom controls
        Column(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).background(Color.Black.copy(alpha = 0.72f)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (ghostFilePath != null && File(ghostFilePath).exists()) {
                Text("Previous Shot Ghost Opacity", color = Color.White, fontSize = 11.sp)
                Slider(value = ghostOpacity, onValueChange = onOpacityChange, valueRange = 0f..0.75f, colors = SliderDefaults.colors(thumbColor = Color(0xFFCEFF3E), activeTrackColor = Color(0xFFCEFF3E)))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)).clickable { onFlip() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.FlipCameraAndroid, "Flip", tint = Color.White)
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(if (countdownLeft > 0) Color(0xFFF59E0B) else Color(0xFFCEFF3E))
                        .border(4.dp, Color.White, CircleShape)
                        .clickable {
                            if (countdownLeft > 0) {
                                countdownLeft = 0
                            } else if (timerSeconds == 0) {
                                fireShutter()
                            } else {
                                scope.launch {
                                    val sounds = (context.applicationContext as? ForgeApp)?.sounds
                                    countdownLeft = timerSeconds
                                    while (countdownLeft > 0) {
                                        sounds?.beepTick()
                                        delay(1000L)
                                        if (countdownLeft == 0) return@launch // cancelled
                                        countdownLeft -= 1
                                    }
                                    fireShutter()
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (countdownLeft > 0) {
                        Text("$countdownLeft", fontFamily = JetBrainsMonoFamily, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.Black)
                    }
                }
                // Hands-free Self-Timer cycle button (0s / 3s / 5s / 10s)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (timerSeconds > 0) Color(0xFFCEFF3E).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.18f))
                        .border(1.dp, if (timerSeconds > 0) Color(0xFFCEFF3E) else Color.Transparent, CircleShape)
                        .clickable {
                            countdownLeft = 0
                            timerSeconds = when (timerSeconds) {
                                0 -> 3
                                3 -> 5
                                5 -> 10
                                else -> 0
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Timer, "Self timer", tint = Color.White, modifier = Modifier.size(16.dp))
                        Text(if (timerSeconds == 0) "OFF" else "${timerSeconds}s", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        // Big center countdown numeral when hands-free self-timer is ticking
        if (countdownLeft > 0) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "$countdownLeft",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 96.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFCEFF3E).copy(alpha = 0.9f),
                )
            }
        }
        if (capturingFlash) {
            Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.7f)))
        }
    }
}
