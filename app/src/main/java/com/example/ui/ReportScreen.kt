package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserFeedback
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    viewModel: MainViewModel,
    evaluationId: Int,
    onNavigateBack: () -> Unit,
    onNavigateToChat: () -> Unit
) {
    val evaluations by viewModel.allEvaluations.collectAsState()
    val evaluation = remember(evaluations, evaluationId) {
        evaluations.find { it.id == evaluationId }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Evaluation Report", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Chat discussion anchor
                    IconButton(onClick = {
                        viewModel.selectEvaluation(evaluation)
                        onNavigateToChat()
                    }) {
                        Icon(Icons.Filled.Forum, contentDescription = "Discuss with Mentor", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (evaluation == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Error: Evaluation record not found.", color = MaterialTheme.colorScheme.error)
            }
        } else {
            val scrollState = rememberScrollState()
            var selectedTab by remember { mutableIntStateOf(0) }
            val tabTitles = listOf("Diagnostic", "Structure", "Action Plan", "Ideal Answer", "Thinking Trail")

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Primary Score Banner Module
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                SuggestionChip(
                                    onClick = {},
                                    label = { Text(evaluation.paper, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                )
                                Text(
                                    evaluation.subject,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            
                            // Circular score container
                            val pct = evaluation.scoreReceived / evaluation.maxMarks
                            val scoreColor = when {
                                pct >= 0.7 -> Color(0xFF16A34A)
                                pct >= 0.5 -> Color(0xFFD97706)
                                else -> Color(0xFFDC2626)
                            }
                            
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(scoreColor.copy(alpha = 0.1f), RoundedCornerShape(32.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        String.format(Locale.getDefault(), "%.1f", evaluation.scoreReceived),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Black,
                                        color = scoreColor
                                    )
                                    Text(
                                        "/${evaluation.maxMarks} Marks",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = scoreColor.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            evaluation.questionText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 20.sp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Tabs Navigation Row
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 16.dp,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.background,
                    modifier = Modifier.testTag("report_tabs_row")
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("report_tab_$index")
                        )
                    }
                }

                // Tab Content Panel
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp)
                        .verticalScroll(scrollState)
                ) {
                    when (selectedTab) {
                        0 -> DiagnosticTabContent(evaluation)
                        1 -> StructureTabContent(evaluation)
                        2 -> ActionPlanTabContent(evaluation)
                        3 -> IdealAnswerTabContent(evaluation)
                        4 -> ThinkingTrailTabContent(evaluation)
                    }
                }

                // Call to action bar at the footer
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    tonalElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Unsure about this evaluation?", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                            Text("Ask our mentor to draft alternatives!", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Button(
                            onClick = {
                                viewModel.selectEvaluation(evaluation)
                                onNavigateToChat()
                            },
                            modifier = Modifier.testTag("discuss_with_mentor_btn"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Filled.Forum, contentDescription = "Chat", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Discuss Answer")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DiagnosticTabContent(ev: UserFeedback) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Topper Comparison
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MilitaryTech, contentDescription = "Topper standard", tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Toppers' Match Assessment", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    ev.topperModelComparison,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Strengths Block
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Strengths", tint = Color(0xFF16A34A))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Your Strengths", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                ev.strengths,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Weaknesses Block
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Cancel, contentDescription = "Weaknesses", tint = Color(0xFFDC2626))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Areas of Friction", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                ev.weaknesses,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun StructureTabContent(ev: UserFeedback) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Schema, contentDescription = "Structure", tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("UPSC 3-Tier Structure Analysis", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                ev.structureAnalysis,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ActionPlanTabContent(ev: UserFeedback) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Core Roadmap
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CompassCalibration, contentDescription = "Compass", tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Incremental Improvement Strategy", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onTertiaryContainer)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    ev.suggestionsPathToImprove,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Value addition specifics
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Lightbulb, contentDescription = "Value Addition", tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Recommended Premium Value Adds", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                ev.suggestedValueAdds,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun IdealAnswerTabContent(ev: UserFeedback) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "UPSC Elite Model Answer Sheet",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            "This model represents a baseline high-ranking score. Review headings, short points, explicit data facts, and bold terminology.",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.outline,
            lineHeight = 16.sp
        )

        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    ev.modelAnswerTopperStyle,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    fontFamily = FontFamily.Serif,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun ThinkingTrailTabContent(ev: UserFeedback) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Psychology, contentDescription = "Thinking mode", tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Deep Thinking Telemetry Logs", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        
        Text(
            "This section preserves the chain-of-thought logs of the high-thinking model (gemini-3.1-pro-preview with thinkingLevel HIGH), showing the criteria matching process.",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.outline,
            lineHeight = 16.sp
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)), RoundedCornerShape(8.dp))
                .padding(12.dp)
        ) {
            Text(
                ev.thinkingProgress ?: "Deep thinking trace completed silently.",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp
            )
        }
    }
}
