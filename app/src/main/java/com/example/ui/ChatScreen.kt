package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatMessage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit
) {
    val currentEvaluation by viewModel.currentEvaluation.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val isChatLoading by viewModel.isChatLoading.collectAsState()

    var textInput by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // Scroll to bottom when messages list size changes
    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty()) {
            scope.launch {
                listState.animateScrollToItem(chatMessages.size - 1)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("GS Mentor Coach", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            if (currentEvaluation != null) "Discussing sheet #${currentEvaluation!!.id}" else "General GS Coaching",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Context header block
            currentEvaluation?.let { ev ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.MenuBook, contentDescription = "Context", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Discussing: '${ev.questionText}'",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.selectEvaluation(null) },
                            modifier = Modifier.size(16.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear Context", modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }

            // Message Thread Area
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                // Greeting if thread is empty
                if (chatMessages.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Filled.Face,
                                contentDescription = "Chat Greeting",
                                tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "UPSC Coach Chat Session",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 15.sp
                            )
                            Text(
                                "Ask me to formulate schematic diagrams, draft introduction structures, or explain dynamic sub-topics of the GS Syllabus.",
                                textAlign = TextAlign.Center,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                } else {
                    items(chatMessages) { message ->
                        ChatBubbleItem(message = message)
                    }
                }

                // AI is typing loader
                if (isChatLoading) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("GS Coach is articulating response structure...", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }

            // Quick Suggestion Chips Row
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val suggestions = if (currentEvaluation != null) {
                    listOf("How to fix my weaknesses?", "Draft the ideal Introduction", "Suggest flowcharts")
                } else {
                    listOf("Explain Basic Structure", "Ethics case-study strategy", "Polity study sources")
                }

                suggestions.forEach { prompt ->
                    SuggestionChip(
                        onClick = {
                            val contextString = currentEvaluation?.let {
                                "Score received: ${it.scoreReceived}/${it.maxMarks}.\nStrengths: ${it.strengths}.\nWeaknesses: ${it.weaknesses}.\nSuggestions: ${it.suggestionsPathToImprove}"
                            }
                            viewModel.sendMentorMessage(
                                evaluationId = currentEvaluation?.id ?: -1,
                                contextText = contextString ?: "",
                                messageText = prompt
                            )
                        },
                        label = { Text(prompt, fontSize = 10.sp, fontWeight = FontWeight.Medium) },
                        modifier = Modifier.testTag("chat_suggest_${prompt.take(10)}")
                    )
                }
            }

            // Keyboard/Input Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 24.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = { Text("Ask your mentor coach...", fontSize = 13.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_text"),
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (textInput.isNotBlank()) {
                                val userTxt = textInput
                                textInput = ""
                                val contextString = currentEvaluation?.let {
                                    "Score received: ${it.scoreReceived}/${it.maxMarks}.\nStrengths: ${it.strengths}.\nWeaknesses: ${it.weaknesses}.\nSuggestions: ${it.suggestionsPathToImprove}"
                                }
                                viewModel.sendMentorMessage(
                                    evaluationId = currentEvaluation?.id ?: -1,
                                    contextText = contextString ?: "",
                                    messageText = userTxt
                                )
                            }
                        }
                    )
                )

                FloatingActionButton(
                    onClick = {
                        if (textInput.isNotBlank()) {
                            val userTxt = textInput
                            textInput = ""
                            val contextString = currentEvaluation?.let {
                                "Score received: ${it.scoreReceived}/${it.maxMarks}.\nStrengths: ${it.strengths}.\nWeaknesses: ${it.weaknesses}.\nSuggestions: ${it.suggestionsPathToImprove}"
                            }
                            viewModel.sendMentorMessage(
                                evaluationId = currentEvaluation?.id ?: -1,
                                contextText = contextString ?: "",
                                messageText = userTxt
                            )
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_send_button"),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Filled.Send, contentDescription = "Send", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun ChatBubbleItem(message: ChatMessage) {
    val isUser = message.sender == "user"
    val align = if (isUser) Alignment.End else Alignment.Start
    val bg = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val textColor = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    val corner = if (isUser) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 2.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 2.dp, bottomEnd = 16.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = align
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .clip(corner)
                .background(bg)
                .padding(12.dp)
        ) {
            Text(
                message.text,
                fontSize = 13.sp,
                color = textColor,
                lineHeight = 18.sp
            )
        }
    }
}
