package com.example.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Question
import java.io.InputStream
import java.util.Locale

fun renderPdfUriToBitmaps(context: android.content.Context, uri: android.net.Uri): List<Bitmap> {
    val list = mutableListOf<Bitmap>()
    try {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r")
        if (pfd != null) {
            val renderer = android.graphics.pdf.PdfRenderer(pfd)
            val pageCount = minOf(renderer.pageCount, 6) // limit to 6 pages to avoid memory overflows
            for (i in 0 until pageCount) {
                val page = renderer.openPage(i)
                val scale = 1.5f
                val w = (page.width * scale).toInt()
                val h = (page.height * scale).toInt()
                val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(android.graphics.Color.WHITE)
                page.render(bitmap, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                list.add(bitmap)
                page.close()
            }
            renderer.close()
            pfd.close()
        }
    } catch (e: Exception) {
        android.util.Log.e("UPSC_PDF_RENDER", "PDF conversion error", e)
    }
    return list
}

fun createMockAnswerPage(pageNumber: Int): Bitmap {
    val bmp = Bitmap.createBitmap(600, 800, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    
    // Background: Parchment paper
    bmp.eraseColor(android.graphics.Color.rgb(254, 252, 245))
    
    val paint = android.graphics.Paint()
    
    // Draw UPSC margins
    paint.color = android.graphics.Color.rgb(220, 180, 180)
    paint.strokeWidth = 2f
    canvas.drawLine(70f, 0f, 70f, 800f, paint)
    canvas.drawLine(530f, 0f, 530f, 800f, paint)
    
    // Draw horizontal lines (ruled sheet style)
    paint.color = android.graphics.Color.rgb(225, 230, 240)
    for (y in 80..760 step 30) {
        canvas.drawLine(70f, y.toFloat(), 530f, y.toFloat(), paint)
    }
    
    // Draw handwritten-styled texts
    paint.color = android.graphics.Color.rgb(20, 30, 80) // Dark Blue ink
    paint.textSize = 20f
    paint.isAntiAlias = true
    
    if (pageNumber == 1) {
        canvas.drawText("UPSC GS-II Mains Answer Sheet (Page 1)", 90f, 60f, paint)
        canvas.drawText("Q. Analyze discretionary powers of the Governor.", 90f, 110f, paint)
        canvas.drawText("Ans: Under Article 163, the Governor has certain", 90f, 170f, paint)
        canvas.drawText("discretionary powers. Unlike the President, the", 90f, 200f, paint)
        canvas.drawText("Governor's dual role (constitutional head and", 90f, 230f, paint)
        canvas.drawText("agent of the Centre) creates federal friction.", 90f, 260f, paint)
        canvas.drawText("1. Area of Friction (Article 200): Reservation", 90f, 320f, paint)
        canvas.drawText("of Bills for Presidential Assent. Often used to", 90f, 350f, paint)
        canvas.drawText("stall state legislations dynamically.", 90f, 380f, paint)
    } else if (pageNumber == 2) {
        canvas.drawText("UPSC Mains Answer Sheet - Page 2", 90f, 60f, paint)
        canvas.drawText("2. Recommendations of commissions:", 90f, 110f, paint)
        canvas.drawText("a) Sarkaria Commission (1988) suggested that", 90f, 170f, paint)
        canvas.drawText("discretion should be used sparingly, only in", 90f, 200f, paint)
        canvas.drawText("extreme situations under constitutional check.", 90f, 230f, paint)
        canvas.drawText("b) Punchhi Commission (2010) recommended guidelines", 90f, 290f, paint)
        canvas.drawText("on choosing Chief Minister during hung assemblies.", 90f, 320f, paint)
        canvas.drawText("The Governor should follow standard ordering rule.", 90f, 350f, paint)
    } else {
        canvas.drawText("UPSC Mains Answer Sheet - Page 3", 90f, 60f, paint)
        canvas.drawText("Conclusion / Path Forward:", 90f, 110f, paint)
        canvas.drawText("- The office of Governor is crucial for federal unity.", 90f, 170f, paint)
        canvas.drawText("- Impartiality should be reinforced. Selection should", 90f, 200f, paint)
        canvas.drawText("incorporate advice from Chief Minister or committee.", 90f, 230f, paint)
        canvas.drawText("- Align with ethical governance frameworks (2nd ARC).", 90f, 290f, paint)
        canvas.drawText("This ensures smooth legislative workflow across states.", 90f, 320f, paint)
    }
    
    return bmp
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    onEvaluationCompleted: (Int) -> Unit
) {
    val context = LocalContext.current
    val selectedQuestion by viewModel.selectedQuestion.collectAsState()
    val isEvaluating by viewModel.isEvaluating.collectAsState()
    val evaluationError by viewModel.evaluationError.collectAsState()

    // Form states
    var answerText by remember { mutableStateOf("") }
    var customQuestionText by remember { mutableStateOf("") }
    var customPaper by remember { mutableStateOf("GS 1") }
    var customSubject by remember { mutableStateOf("History") }
    
    // Image attachment states
    var imageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachSpecimenName by remember { mutableStateOf<String?>(null) }

    // PDF attachment and Page OCR states
    var attachedPdfName by remember { mutableStateOf<String?>(null) }
    var pdfBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var selectedPdfPageIndex by remember { mutableStateOf(0) }
    
    val isOcrLoading by viewModel.isOcrLoading.collectAsState()
    val ocrError by viewModel.ocrError.collectAsState()

    // Activity launchers
    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
                val bmp = BitmapFactory.decodeStream(inputStream)
                if (bmp != null) {
                    imageBitmap = bmp
                    attachSpecimenName = "Uploaded Answer Photo"
                    // Reset PDF when image is attached
                    attachedPdfName = null
                    pdfBitmaps = emptyList()
                    selectedPdfPageIndex = 0
                }
            } catch (e: Exception) {
                android.util.Log.e("UPSC_IMAGE_PICK", "Pick image error", e)
            }
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                // Get filename
                var name = "unnamed.pdf"
                val cursor = context.contentResolver.query(uri, null, null, null, null)
                cursor?.use {
                    if (it.moveToFirst()) {
                        val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (nameIndex != -1) {
                            name = it.getString(nameIndex)
                        }
                    }
                }
                
                // Render PDF to Bitmaps
                val bitmaps = renderPdfUriToBitmaps(context, uri)
                if (bitmaps.isNotEmpty()) {
                    pdfBitmaps = bitmaps
                    attachedPdfName = name
                    selectedPdfPageIndex = 0
                    // Set active bitmap to first page preview
                    imageBitmap = bitmaps[0]
                    attachSpecimenName = "$name (Page 1)"
                } else {
                    android.util.Log.e("PDF_PICKER", "Zero bitmaps rendered from PDF")
                }
            } catch (e: Exception) {
                android.util.Log.e("UPSC_PDF_PICK", "Pick PDF error", e)
            }
        }
    }

    val papersList = listOf("GS 1", "GS 2", "GS 3", "GS 4")
    val subjectsByPaper = mapOf(
        "GS 1" to listOf("History", "Geography", "Art & Culture", "Indian Society"),
        "GS 2" to listOf("Polity", "Governance", "Constitution", "Social Justice", "International Relations"),
        "GS 3" to listOf("Economy", "Environment", "Agriculture", "Science & Tech", "Internal Security"),
        "GS 4" to listOf("Ethics-Theory", "Ethics-Case Study", "Integrity", "Aptitude")
    )

    // UPSC Motivational Quote list for loading state
    val loadingQuotes = listOf(
        "\"The function of leadership is to produce more leaders, not more followers.\" — Ralph Nader",
        "\"Your answer is evaluated against actual Rank 1 standards. Be precise, be multi-dimensional.\"",
        "\"Structure is the backbone. Always balance your facts with social recommendations.\"",
        "\"Connecting Article 21 or NITI Aayog guidelines elevates an average answer to a topper-grade response.\"",
        "\"Writing is the ultimate crystallization of thought. Do not fear strict metrics; they guide progress.\""
    )
    var quoteIndex by remember { mutableIntStateOf(0) }
    
    // Periodically change quote during rating compilation
    LaunchedEffect(isEvaluating) {
        if (isEvaluating) {
            quoteIndex = 0
            while (true) {
                kotlinx.coroutines.delay(6000)
                quoteIndex = (quoteIndex + 1) % loadingQuotes.size
            }
        }
    }

    if (isEvaluating) {
        // Immersive processing screen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 5.dp,
                    modifier = Modifier.size(64.dp)
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Text(
                    "Compiling Diagnostic Metrics...",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "Executing dual neural thinking channels (gemini-3.1-pro-preview with HIGH Thinking level) to assess writing structure, OCR-transcribe uploaded sketches/handwriting, and compile feedback against R1 Toppers.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.outline,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(32.dp))

                // Custom dynamic cards showing progress step indicators
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "ASPIRANT GUIDELINES ADVISORY",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.tertiary,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            loadingQuotes[quoteIndex],
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp,
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }
        }
    } else {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            if (selectedQuestion != null) "Drafting Workspace" else "Custom Sheet Upload",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        val themeMode by viewModel.themeMode.collectAsState()
                        com.example.ui.theme.ThemeSwitcher(
                            themeMode = themeMode,
                            onThemeChanged = { viewModel.setThemeMode(it) }
                        )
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // If a question is selected, show question summary card
                selectedQuestion?.let { question ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${question.paper} • ${question.subject} (${question.year})",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    "Weight: ${question.marks} Marks",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                question.questionText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 18.sp
                            )
                        }
                    }
                } ?: run {
                    // Custom upload controls
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("CUSTOM QUESTION SETUP", fontSize = 11.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                            
                            OutlinedTextField(
                                value = customQuestionText,
                                onValueChange = { customQuestionText = it },
                                placeholder = { Text("E.g., Critically examine the impact of Governor's discretion on cooperative federalism...") },
                                modifier = Modifier.fillMaxWidth().height(80.dp).testTag("custom_question_field"),
                                label = { Text("UPSC GS Mains Question Text", fontSize = 12.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Paper Dropdown Selector
                                var paperExp by remember { mutableStateOf(false) }
                                Box(modifier = Modifier.weight(1f)) {
                                    OutlinedButton(
                                        onClick = { paperExp = true },
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("$customPaper ▼", fontSize = 11.sp)
                                    }
                                    DropdownMenu(expanded = paperExp, onDismissRequest = { paperExp = false }) {
                                        papersList.forEach { p ->
                                            DropdownMenuItem(
                                                text = { Text(p) },
                                                onClick = {
                                                    customPaper = p
                                                    customSubject = subjectsByPaper[p]?.firstOrNull() ?: "General"
                                                    paperExp = false
                                                }
                                            )
                                        }
                                    }
                                }

                                // Subject Dropdown Selector
                                var subExp by remember { mutableStateOf(false) }
                                Box(modifier = Modifier.weight(1f)) {
                                    OutlinedButton(
                                        onClick = { subExp = true },
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("$customSubject ▼", fontSize = 11.sp)
                                    }
                                    DropdownMenu(expanded = subExp, onDismissRequest = { subExp = false }) {
                                        val subjects = subjectsByPaper[customPaper] ?: listOf("General")
                                        subjects.forEach { s ->
                                            DropdownMenuItem(
                                                text = { Text(s) },
                                                onClick = {
                                                    customSubject = s
                                                    subExp = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // SPECIMEN ANSWERS INTEGRATION
                Text(
                    "PREMIUM SELECTION SPECIMEN HANDWRITING SHEET",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.tertiary,
                    letterSpacing = 0.5.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                attachedPdfName = null
                                pdfBitmaps = emptyList()
                                selectedPdfPageIndex = 0
                                attachSpecimenName = "Chola Dynasty Temple Art & Metal Sheet"
                                answerText = """
                                Chola architecture and sculpting reached its zenith in medieval South India. 
                                1. TEMPLE ARCHITECTURE STRUCTURE:
                                - Pioneered the Dravida Vimana style. Elaborate pyramidal towers (e.g., Gangaikondacholapuram and Tanjore Tanjavur).
                                - Massive gateways (Gopurams) developed extensively.
                                - Mandapas served as civic courts and social convergence hubs.
                                - Monolithic sculptures, e.g., Nandi at Thanjavur.
                                
                                2. METALLURGY (Chola Bronze Casting):
                                - Used 'Cire Perdue' or lost-wax casting technique.
                                - Nataraja (dancing Shiva) remains the benchmark:
                                  a. Right hand in Abhayahasta (reassurance).
                                  b. Upper left hand holds Agni (destruction).
                                  c. Left hand points downwards (Gajahasta) signifying salvation path.
                                  d. Standing on Apasmara Dwarf representing ignorance.
                                
                                Temples of the Chola era were not mere ritual shrines but micro-economic administrative units holding local wealth.
                                """.trimIndent()

                                val conf = Bitmap.Config.ARGB_8888
                                imageBitmap = Bitmap.createBitmap(300, 300, conf).apply {
                                    eraseColor(android.graphics.Color.rgb(250, 240, 220))
                                }
                            }
                            .testTag("specimen_1"),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = if (attachSpecimenName?.startsWith("Chola") == true) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = "Specimen", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Chola Art & Bronzes", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("GS1 History Sample Image included", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                        }
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                attachedPdfName = null
                                pdfBitmaps = emptyList()
                                selectedPdfPageIndex = 0
                                attachSpecimenName = "Climate Impact & Asian Hunger Sheet"
                                answerText = """
                                Climate transition represents a crucial vector for agricultural sustainability in South Asian agrarian modules.
                                
                                1. DIRECT VULNERABILITIES FOR INDIA:
                                - Monsoon volatility: shifts in spatial-temporal patterns delay Rabi and Kharif crops.
                                - Crop Heat-Shock: Heatwaves in Punjab/Haryana curtail grain-filling steps, lowering wheat productivity by 15% like in 2022.
                                - Evapotranspiration hikes cause progressive water table depletion.
                                
                                2. FOOD LOSS IMPACT:
                                - Smallholder farmers suffer. Post-harvest losses due to cyclonic floods in coastal Andhra and Bengal.
                                - Import dependence rises, causing supply chain spikes.
                                
                                3. MITIGATIVE WAY FORWARD:
                                - Shift focus back to Millets (Shree Anna) as drought-hardy grains.
                                - Deploy drip lines and sensor-based soil diagnostics.
                                - Setup cold chain supply linkages protected from heating shocks.
                                """.trimIndent()

                                val conf = Bitmap.Config.ARGB_8888
                                imageBitmap = Bitmap.createBitmap(300, 300, conf).apply {
                                    eraseColor(android.graphics.Color.rgb(240, 245, 250))
                                }
                            }
                            .testTag("specimen_2"),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = if (attachSpecimenName?.startsWith("Climate") == true) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = "Specimen", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Climate Food Shock", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("GS3 Agriculture Sample Image included", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }

                // ANSWER COPIES UPLOAD SECTION (PDF AND IMAGES)
                Text(
                    "UPSC ANSWER SHEET COPIES SOURCE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 0.5.sp
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Choose Upload Mechanism",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            
                            // Quick clear button if anything is uploaded
                            if (imageBitmap != null || attachedPdfName != null) {
                                TextButton(
                                    onClick = {
                                        imageBitmap = null
                                        attachSpecimenName = null
                                        attachedPdfName = null
                                        pdfBitmaps = emptyList()
                                        selectedPdfPageIndex = 0
                                    }
                                ) {
                                    Text("Clear All", fontSize = 11.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Action Buttons: Files and Camer/Gallery Pickers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Upload PDF button
                            Button(
                                onClick = { pdfPickerLauncher.launch("application/pdf") },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = "PDF Picker", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Upload PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            // Picker Image Button
                            Button(
                                onClick = { galleryPickerLauncher.launch("image/*") },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Image Picker", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Upload Image", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Specimen generation button for easy emulator/client testing
                        OutlinedButton(
                            onClick = {
                                val doc = listOf(createMockAnswerPage(1), createMockAnswerPage(2), createMockAnswerPage(3))
                                pdfBitmaps = doc
                                attachedPdfName = "specimen_evaluated_answers.pdf"
                                selectedPdfPageIndex = 0
                                imageBitmap = doc[0]
                                attachSpecimenName = "specimen_evaluated_answers.pdf (Page 1)"
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.AutoStories, contentDescription = "Specimen PDF", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generate Scanned Booklet PDF (To test Page OCR)", fontSize = 11.sp)
                        }

                        // Detailed viewer panel depending on state (Single Image or multi-page PDF)
                        if (attachedPdfName != null && pdfBitmaps.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                "PDF Document: $attachedPdfName",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            // Page quick navigator thumbnails
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                pdfBitmaps.forEachIndexed { index, bitmap ->
                                    val isSelected = selectedPdfPageIndex == index
                                    Card(
                                        modifier = Modifier
                                            .size(width = 50.dp, height = 65.dp)
                                            .clickable {
                                                selectedPdfPageIndex = index
                                                imageBitmap = bitmap
                                                attachSpecimenName = "$attachedPdfName (Page ${index + 1})"
                                            },
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                        )
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            Image(
                                                bitmap = bitmap.asImageBitmap(),
                                                contentDescription = "Page ${index + 1}",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .align(Alignment.BottomCenter)
                                                    .background(Color.Black.copy(alpha = 0.6f))
                                                    .padding(vertical = 2.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    "P.${index + 1}",
                                                    color = Color.White,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Large preview of active PDF Page
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Gray.copy(alpha = 0.05f))
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                pdfBitmaps.getOrNull(selectedPdfPageIndex)?.let { activePageBmp ->
                                    Image(
                                        bitmap = activePageBmp.asImageBitmap(),
                                        contentDescription = "Active page preview",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f), RoundedCornerShape(bottomEnd = 8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        "Viewing Page ${selectedPdfPageIndex + 1} of ${pdfBitmaps.size}",
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // OCR Action Controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // OCR Current Selected Page
                                Button(
                                    onClick = {
                                        val activeBmp = pdfBitmaps.getOrNull(selectedPdfPageIndex)
                                        if (activeBmp != null) {
                                            viewModel.performOcrOnBitmap(activeBmp) { extractedText ->
                                                val separator = if (answerText.trim().isNotEmpty()) "\n\n" else ""
                                                answerText += "$separator[Page ${selectedPdfPageIndex + 1} OCR]:\n$extractedText"
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    enabled = !isOcrLoading,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                                ) {
                                    if (isOcrLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Reading...", fontSize = 11.sp)
                                    } else {
                                        Icon(Icons.Filled.ContentPasteSearch, contentDescription = "OCR Page", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("OCR Active Page", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                // OCR All Pages (Combine and OCR)
                                Button(
                                    onClick = {
                                        val pagesToMerge = pdfBitmaps.take(3)
                                        if (pagesToMerge.isNotEmpty()) {
                                            viewModel.performOcrOnBitmap(pagesToMerge[0]) { page1Text ->
                                                if (pagesToMerge.size > 1) {
                                                    viewModel.performOcrOnBitmap(pagesToMerge[1]) { page2Text ->
                                                        if (pagesToMerge.size > 2) {
                                                            viewModel.performOcrOnBitmap(pagesToMerge[2]) { page3Text ->
                                                                answerText = "--- OCR TRANSCRIBED ANSWER BOOKLET ---\n\n$page1Text\n\n$page2Text\n\n$page3Text"
                                                            }
                                                        } else {
                                                            answerText = "--- OCR TRANSCRIBED ANSWER BOOKLET ---\n\n$page1Text\n\n$page2Text"
                                                        }
                                                    }
                                                } else {
                                                    answerText = "--- OCR TRANSCRIBED ANSWER BOOKLET ---\n\n$page1Text"
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1.2f),
                                    enabled = !isOcrLoading,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    if (isOcrLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Extracting all...", fontSize = 11.sp)
                                    } else {
                                        Icon(Icons.Filled.DynamicFeed, contentDescription = "OCR Booklet", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Extract Whole Booklet", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else if (imageBitmap != null) {
                            // Active single image upload layout preview
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Gray.copy(alpha = 0.05f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = imageBitmap!!.asImageBitmap(),
                                    contentDescription = "Answer page attachment",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(topStart = 8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        attachSpecimenName ?: "Answer Page Uploaded",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // OCR Single Image text transcription button
                            Button(
                                onClick = {
                                    viewModel.performOcrOnBitmap(imageBitmap!!) { extractedText ->
                                        answerText = extractedText
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !isOcrLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                            ) {
                                if (isOcrLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Color.White)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Transcribing handwritten text...", fontSize = 12.sp)
                                } else {
                                    Icon(Icons.Filled.ContentPasteSearch, contentDescription = "OCR active sheet", modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Extract Answers from Photo via OCR", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            // No uploads yet view
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(80.dp)
                                    .background(MaterialTheme.colorScheme.background, RoundedCornerShape(10.dp))
                                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)), RoundedCornerShape(10.dp))
                                    .clickable { galleryPickerLauncher.launch("image/*") },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Filled.CloudUpload, contentDescription = "Camera Icon", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Tap to pick answer sheets PDF or images for OCR integration", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }

                        // Any OCR Error box
                        ocrError?.let { err ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Warning, contentDescription = "Warning", tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(err, color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // Written answer Text Field input
                OutlinedTextField(
                    value = answerText,
                    onValueChange = { answerText = it },
                    placeholder = {
                        Text(
                            "Type your answer text here (UPSC Main answers are strictly structured around 150-250 words depending on marks. Ensure you cover all parts of the question)...",
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .testTag("user_answer_text_field"),
                    label = { Text("Draft Answer Sheet Content", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                    shape = RoundedCornerShape(10.dp)
                )

                // Error alert box
                evaluationError?.let { err ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Error, contentDescription = "Error", tint = MaterialTheme.colorScheme.onErrorContainer)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(err, color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 12.sp)
                        }
                    }
                }

                // Evaluate performance action
                Button(
                    onClick = {
                        viewModel.submitAnswerForEvaluation(
                            customQuestionText = if (selectedQuestion == null) customQuestionText else null,
                            customPaper = customPaper,
                            customSubject = customSubject,
                            answerText = answerText,
                            attachedBitmap = imageBitmap,
                            onSuccess = onEvaluationCompleted
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("trigger_evaluation_button"),
                    shape = RoundedCornerShape(10.dp),
                    enabled = answerText.isNotBlank() && (selectedQuestion != null || customQuestionText.isNotBlank())
                ) {
                    Icon(Icons.Filled.MilitaryTech, contentDescription = "Evaluate")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Evaluate Standards vs Toppers", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
