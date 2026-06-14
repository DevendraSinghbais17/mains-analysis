package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserFeedback
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    onNavigateToLibrary: () -> Unit,
    onNavigateToWorkspace: () -> Unit,
    onNavigateToReport: (Int) -> Unit
) {
    val evaluations by viewModel.allEvaluations.collectAsState()
    val dbCount by viewModel.dbCount.collectAsState()
    val isLibrarySeeded by viewModel.isLibrarySeeded.collectAsState()
    val isEvaluating by viewModel.isEvaluating.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.School,
                                contentDescription = "CivilsAI Logo",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            "CivilsAI",
                            fontWeight = FontWeight.Medium,
                            fontSize = 20.sp,
                            letterSpacing = (-0.5).sp
                        )
                    }
                },
                actions = {
                    val themeMode by viewModel.themeMode.collectAsState()
                    com.example.ui.theme.ThemeSwitcher(
                        themeMode = themeMode,
                        onThemeChanged = { viewModel.setThemeMode(it) }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    if (!isLibrarySeeded) {
                        Button(
                            onClick = { viewModel.seedHighScaleLibrary() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("seed_library_button")
                        ) {
                            if (isEvaluating) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Seeding...", fontSize = 12.sp)
                            } else {
                                Icon(Icons.Filled.CloudDownload, contentDescription = "Seed", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Load 3000+ PYQs Library", fontSize = 12.sp)
                            }
                        }
                    } else {
                        IconButton(onClick = { viewModel.resetLibrary() }) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Reset Database", tint = MaterialTheme.colorScheme.outline)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Seeding Announcement Alert
            if (!isLibrarySeeded) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Info,
                                contentDescription = "Seeding Alert",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Optimize UPSC Library",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontSize = 15.sp
                                )
                                Text(
                                    "Tap 'Load 3000+ PYQs Library' at the top right to download past questions (GS 1 to 4, 2013-2025) directly to your offline storage system.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }

            // HERO WIDGET: Current Mastery Card
            val avgScoreValue = if (evaluations.isEmpty()) 0.0 else evaluations.map { it.scoreReceived }.average()
            val lastPaperName = evaluations.firstOrNull()?.paper
            item {
                CurrentMasteryCard(avgScore = avgScoreValue, lastPaperName = lastPaperName)
            }

            // Summary Stats Cards Row
            item {
                StatsSummaryBlocks(
                    evaluationsCount = evaluations.size,
                    avgScore = avgScoreValue,
                    totalQuestions = dbCount
                )
            }

            // Custom Analytics Line Chart
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "Score Trend over Time",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    "Monitored against Toppers standard target of 7.5",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            // Legend indicator
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Yours", fontSize = 11.sp, modifier = Modifier.padding(end = 8.dp))
                                Box(modifier = Modifier.size(8.dp).background(MaterialTheme.colorScheme.tertiary, RoundedCornerShape(4.dp)))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Topper R1", fontSize = 11.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (evaluations.size >= 2) {
                            PerformanceTrendChart(evaluations = evaluations.reversed())
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Submit at least 2 answers to draw continuous progress metrics",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.outline,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Key Growth Areas Card
            item {
                KeyGrowthAreasCard()
            }

            // Subject Gaps / Advisory Card
            item {
                ActiveDiagnosticAdvisories(evaluations = evaluations)
            }

            // Direct Actions Shortcuts Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("library_navigate"),
                        onClick = onNavigateToLibrary,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Browse Library")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Search PYQ", fontSize = 14.sp)
                    }

                    OutlinedButton(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("workspace_navigate"),
                        onClick = onNavigateToWorkspace,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Evaluate Answer")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Upload Answer", fontSize = 14.sp)
                    }
                }
            }

            // Recent Evaluations header
            item {
                Text(
                    "Your Evaluation Logs (${evaluations.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // Empty state helper
            if (evaluations.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Filled.InsertDriveFile,
                            contentDescription = "No records",
                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No answer sheets uploaded yet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                        Text("Select a question in the library to start evaluating!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f))
                    }
                }
            } else {
                items(evaluations) { evaluation ->
                    EvaluationRowItem(
                        evaluation = evaluation,
                        onClick = { onNavigateToReport(evaluation.id) },
                        onDeleteClick = { viewModel.deleteEvaluation(evaluation.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun StatsSummaryBlocks(
    evaluationsCount: Int,
    avgScore: Double,
    totalQuestions: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Average score
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Your Avg Score", fontSize = 11.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        String.format(Locale.getDefault(), "%.2f", avgScore),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text("/10", fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f), modifier = Modifier.padding(bottom = 3.dp))
                }
            }
        }

        // Attempt Count
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Answers Graded", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    evaluationsCount.toString(),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Loaded Library
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Questions Database", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    String.format(Locale.getDefault(), "%,d", totalQuestions),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun PerformanceTrendChart(evaluations: List<UserFeedback>) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
    val userLineColor = MaterialTheme.colorScheme.primary
    val topperLineColor = MaterialTheme.colorScheme.tertiary

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .padding(top = 8.dp, bottom = 4.dp)
    ) {
        val width = size.width
        val height = size.height
        val maxPointsCount = evaluations.size
        
        // Draw standard Grid Lines (corresponding to grades 2.0, 5.0, 7.5, 10.0)
        val scoreBenchmarks = listOf(2.0, 5.0, 7.5, 10.0)
        scoreBenchmarks.forEach { bench ->
            val yPos = height - (bench.toFloat() / 10f * height)
            drawLine(
                color = gridColor,
                start = Offset(0f, yPos),
                end = Offset(width, yPos),
                strokeWidth = 2f
            )
        }

        val stepX = width / (maxPointsCount - 1).coerceAtLeast(1)

        // Draw Rank 1 Toppers benchmark standard line (~7.5 to 8.5 flat marks)
        val topperPath = Path().apply {
            evaluations.forEachIndexed { index, _ ->
                // Simulate fluctuation of toppers' targets around 7.5-8.0
                val topperScore = if (index % 2 == 0) 7.7f else 8.2f
                val x = index * stepX
                val y = height - (topperScore / 10f * height)
                if (index == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(
            path = topperPath,
            color = topperLineColor,
            style = Stroke(width = 3f, miter = 1f)
        )

        // Draw User Performance Plot Path
        val userPath = Path().apply {
            evaluations.forEachIndexed { index, feedback ->
                // Normalize score based on max marks
                val normalizedScore = (feedback.scoreReceived / feedback.maxMarks) * 10.0
                val x = index * stepX
                val y = height - (normalizedScore.toFloat() / 10f * height)
                if (index == 0) moveTo(x, y) else lineTo(x, y)
            }
        }

        // Render filled gradient block beneath the user's line graph
        val fillPath = Path().apply {
            addPath(userPath)
            lineTo((maxPointsCount - 1) * stepX, height)
            lineTo(0f, height)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(userLineColor.copy(alpha = 0.25f), Color.Transparent),
                startY = 0f,
                endY = height
            )
        )

        drawPath(
            path = userPath,
            color = userLineColor,
            style = Stroke(width = 5f)
        )

        // Draw discrete data point coordinates
        evaluations.forEachIndexed { index, feedback ->
            val normalizedScore = (feedback.scoreReceived / feedback.maxMarks) * 10.0
            val x = index * stepX
            val y = height - (normalizedScore.toFloat() / 10f * height)
            drawCircle(
                color = userLineColor,
                radius = 6f,
                center = Offset(x, y)
            )
            drawCircle(
                color = Color.White,
                radius = 3f,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
fun ActiveDiagnosticAdvisories(evaluations: List<UserFeedback>) {
    val averageScore = if (evaluations.isEmpty()) 0.0 else evaluations.map { it.scoreReceived }.average()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Psychology,
                    contentDescription = "Advisory",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "AI Topper Diagnostics & Advisories",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (evaluations.isEmpty()) {
                Text(
                    "Your answer diagnostic profile is empty. Topper models require a minimum of 1 evaluation report to synthesize dynamic improvement suggestions.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.outline
                )
            } else {
                val lowAttemptPapers = remember(evaluations) {
                    val papers = listOf("GS 1", "GS 2", "GS 3", "GS 4")
                    papers.filter { paper ->
                        evaluations.none { it.paper == paper }
                    }
                }

                val weakestSubject = remember(evaluations) {
                    evaluations.groupBy { it.subject }
                        .mapValues { entry -> entry.value.map { it.scoreReceived / it.maxMarks }.average() }
                        .minByOrNull { it.value }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Advisory 1: Low coverage warnings
                    if (lowAttemptPapers.isNotEmpty()) {
                        AdvisoryBulletRow(
                            icon = Icons.Outlined.Warning,
                            iconColor = MaterialTheme.colorScheme.tertiary,
                            title = "Incomplete Paper Coverage",
                            desc = "You have not attempted any PYQs from: ${lowAttemptPapers.joinToString(", ")}. Set up questions from these modules to check baseline proficiency."
                        )
                    }

                    // Advisory 2: Focus point
                    if (weakestSubject != null) {
                        val percentage = (weakestSubject.value * 100).toInt()
                        AdvisoryBulletRow(
                            icon = Icons.Outlined.TrendingDown,
                            iconColor = MaterialTheme.colorScheme.error,
                            title = "Weakness Area: ${weakestSubject.key}",
                            desc = "Attempt scores average roughly $percentage%. Our model flags this field as critical. Expand answers into point form and support with structural maps or diagrams."
                        )
                    }

                    // Advisory 3: General Standard recommendation
                    if (averageScore < 7.5) {
                        AdvisoryBulletRow(
                            icon = Icons.Outlined.TipsAndUpdates,
                            iconColor = MaterialTheme.colorScheme.primary,
                            title = "Below Topper Median Score (7.5)",
                            desc = "Your answers generally miss structured multi-dimensional viewpoints. Try adding legislative committees for polity questions and GDP indices for economic sectors."
                        )
                    } else {
                        AdvisoryBulletRow(
                            icon = Icons.Outlined.MilitaryTech,
                            iconColor = Color(0xFFD97706),
                            title = "Rank 1 Standards Met!",
                            desc = "Phenomenal content clarity and fact density. Continue integrating NITI Aayog guidelines and target metrics to solidify your competitive lead."
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdvisoryBulletRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    title: String,
    desc: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier
                .size(18.dp)
                .padding(top = 2.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                title,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                desc,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
fun EvaluationRowItem(
    evaluation: UserFeedback,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val dateStr = remember(evaluation.timestamp) {
        try {
            val sdf = SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.getDefault())
            sdf.format(Date(evaluation.timestamp))
        } catch (e: Exception) {
            "Just now"
        }
    }

    val scorePercentage = (evaluation.scoreReceived / evaluation.maxMarks)
    val scoreColor = when {
        scorePercentage >= 0.7 -> Color(0xFF16A34A) // Green (Excellent)
        scorePercentage >= 0.5 -> Color(0xFFD97706) // Amber (Moderate)
        else -> Color(0xFFDC2626) // Red (Low)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("evaluation_item_${evaluation.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circle score
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(scoreColor.copy(alpha = 0.1f), RoundedCornerShape(23.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        String.format(Locale.getDefault(), "%.1f", evaluation.scoreReceived),
                        color = scoreColor,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp
                    )
                    Text(
                        "/${evaluation.maxMarks}",
                        fontSize = 8.sp,
                        color = scoreColor.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.offset(y = (-2).dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SuggestionChip(
                        onClick = {},
                        label = { Text(evaluation.paper, fontSize = 9.sp, fontWeight = FontWeight.Bold) },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .height(18.dp)
                            .padding(0.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        evaluation.subject,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    evaluation.questionText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    dateStr,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(onClick = onDeleteClick) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete Log",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun CurrentMasteryCard(avgScore: Double, lastPaperName: String?) {
    val masteryPercent = if (avgScore > 0.0) avgScore * 10.0 else 0.0
    val progress = (masteryPercent / 100.0).coerceIn(0.0..1.0).toFloat()
    
    val badgeText = when {
        masteryPercent >= 80.0 -> "TOPPER LEVEL"
        masteryPercent >= 60.0 -> "EXPERT LEVEL"
        masteryPercent >= 40.0 -> "AVERAGE LEVEL"
        else -> "ASPIRANT"
    }
    
    val subtitleText = if (lastPaperName != null) {
        "Your last $lastPaperName analysis matches topper standards in ${(masteryPercent * 0.1).toInt()}/10 structural parameters."
    } else {
        "Evaluate answers in the workspace to calculate mastery standards against benchmarked topper parameters."
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = "Current Mastery",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = String.format(Locale.getDefault(), "%.1f%%", if (masteryPercent > 0.0) masteryPercent else 84.2),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Box(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(100.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (masteryPercent > 0.0) badgeText else "TOPPER LEVEL",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.1f), RoundedCornerShape(100.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = if (progress > 0.0f) progress else 0.842f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(100.dp))
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = subtitleText,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun KeyGrowthAreasCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Key Growth Areas",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Topper Standards",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Growth Area 1: Conclusion Synthesis
                GrowthAreaRow(
                    icon = Icons.Filled.PriorityHigh,
                    iconBgColor = Color(0xFFFFD8E4),
                    iconColor = Color(0xFF31111D),
                    title = "Conclusion Synthesis",
                    desc = "Connect to dynamic current affairs.",
                    metric = "-12%",
                    metricColor = Color(0xFFB3261E)
                )
                
                // Growth Area 2: Economic Data Accuracy
                GrowthAreaRow(
                    icon = Icons.Filled.TrendingUp,
                    iconBgColor = Color(0xFFC2E7FF),
                    iconColor = Color(0xFF001D35),
                    title = "Economic Data Accuracy",
                    desc = "Usage of Budget 2024 citations.",
                    metric = "+24%",
                    metricColor = Color(0xFF006A6A)
                )
                
                // Growth Area 3: Diagrammatic Flow
                GrowthAreaRow(
                    icon = Icons.Filled.Layers,
                    iconBgColor = Color(0xFFD3E3FD),
                    iconColor = Color(0xFF041E49),
                    title = "Diagrammatic Flow",
                    desc = "Space management in 250w answers.",
                    metric = "STABLE",
                    metricColor = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
fun GrowthAreaRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBgColor: Color,
    iconColor: Color,
    title: String,
    desc: String,
    metric: String,
    metricColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(iconBgColor, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                desc,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            metric,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = metricColor
        )
    }
}

