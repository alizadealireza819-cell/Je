package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.example.data.database.FormulaEntity
import com.example.data.database.HistoryEntity
import com.example.ui.theme.AppThemeColor
import com.example.ui.viewmodel.CalculatorViewModel
import com.example.util.MathEvaluator
import java.text.DecimalFormat
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

@Composable
fun MainCalculatorScreen(viewModel: CalculatorViewModel) {
    val context = LocalContext.current
    val view = LocalView.current
    val clipboardManager = LocalClipboardManager.current
    
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val isSoundEnabled by viewModel.isSoundEnabled.collectAsStateWithLifecycle()
    val isEnglish by viewModel.isEnglish.collectAsStateWithLifecycle()
    val scratchpadText by viewModel.scratchpadText.collectAsStateWithLifecycle()
    var showScratchpad by remember { mutableStateOf(false) }

    // Tab index state
    // 0: Calculator, 1: Base & Graph, 2: Converters, 3: Tools, 4: Settings
    var selectedTab by remember { mutableStateOf(0) }

    fun playClickSound() {
        if (isSoundEnabled) {
            view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
        }
    }

    // Capture physical keyboard key presses
    val focusRequester = remember { FocusRequester() }
    
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    val keyChar = keyEvent.utf16CodePoint.toChar()
                    when {
                        keyChar.isDigit() -> {
                            playClickSound()
                            viewModel.appendText(keyChar.toString())
                            true
                        }
                        keyChar == '+' || keyChar == '-' || keyChar == '*' || keyChar == '/' || keyChar == '%' || keyChar == '^' || keyChar == '(' || keyChar == ')' || keyChar == '.' -> {
                            playClickSound()
                            val rep = when (keyChar) {
                                '*' -> "×"
                                '/' -> "÷"
                                '-' -> "−"
                                else -> keyChar.toString()
                            }
                            viewModel.appendText(rep)
                            true
                        }
                        keyEvent.key == Key.Enter || keyChar == '=' -> {
                            playClickSound()
                            viewModel.evaluateExpression()
                            true
                        }
                        keyEvent.key == Key.Backspace -> {
                            playClickSound()
                            viewModel.backspace()
                            true
                        }
                        keyEvent.key == Key.Escape -> {
                            playClickSound()
                            viewModel.clear()
                            true
                        }
                        else -> false
                    }
                } else false
            },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEnglish) "Smart Multi-Calculator 🌌" else "ابرحسابگر هوشمند 🌌",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable {
                                playClickSound()
                                viewModel.setEnglish(!isEnglish)
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Language, contentDescription = "Language", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(
                                text = if (isEnglish) "English" else "فارسی",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    IconButton(
                        modifier = Modifier.size(32.dp),
                        onClick = {
                            playClickSound()
                            showScratchpad = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.NoteAlt,
                            contentDescription = "Scratchpad",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                val tabs = listOf(
                    Triple(if (isEnglish) "Math" else "ریاضی", Icons.Default.Calculate, 0),
                    Triple(if (isEnglish) "Graph" else "رسم و پایه", Icons.Default.AutoGraph, 1),
                    Triple(if (isEnglish) "Convert" else "تبدیل‌ها", Icons.Default.CompareArrows, 2),
                    Triple(if (isEnglish) "Tools" else "ابزارها", Icons.Default.Build, 3),
                    Triple(if (isEnglish) "Settings" else "تنظیمات", Icons.Default.Settings, 4)
                )
                tabs.forEach { (title, icon, index) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = {
                            playClickSound()
                            selectedTab = index
                        },
                        icon = { Icon(icon, contentDescription = title) },
                        label = { Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { paddingValues ->
        if (showScratchpad) {
            AlertDialog(
                onDismissRequest = { showScratchpad = false },
                title = {
                    Text(
                        text = if (isEnglish) "Calculation Scratchpad 📝" else "دفترچه یادداشت محاسبات 📝",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = if (isEnglish) 
                                "Jot down intermediate values, formulas, or steps. Notes are saved automatically." 
                                else "یادداشت‌ها، فرمول‌ها یا مراحل خود را در این بخش بنویسید. این مقادیر خودکار ذخیره می‌شوند:",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                        OutlinedTextField(
                            value = scratchpadText,
                            onValueChange = { viewModel.setScratchpadText(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            label = { Text(if (isEnglish) "Your Notes" else "یادداشت‌های شما") }
                        )
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    playClickSound()
                                    clipboardManager.getText()?.let {
                                        val current = scratchpadText
                                        viewModel.setScratchpadText(if (current.isEmpty()) it.text else "$current\n${it.text}")
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                            ) {
                                Text(if (isEnglish) "Paste Clip" else "چسباندن کپی", fontSize = 10.sp)
                            }
                            
                            Button(
                                onClick = {
                                    playClickSound()
                                    viewModel.setScratchpadText("")
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)
                            ) {
                                Text(if (isEnglish) "Clear" else "پاکسازی", fontSize = 10.sp)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { playClickSound(); showScratchpad = false }) {
                        Text(if (isEnglish) "Close" else "بستن")
                    }
                }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (selectedTab) {
                0 -> CalculatorTab(viewModel, ::playClickSound)
                1 -> BaseAndGraphTab(viewModel, ::playClickSound)
                2 -> ConvertersTab(viewModel, ::playClickSound)
                3 -> ToolsTab(viewModel, ::playClickSound)
                4 -> SettingsTab(viewModel, ::playClickSound)
            }
        }
    }
}

// ==========================================
// 1. CALCULATOR MODE TAB (Standard/Scientific + History + Saved Formulas)
// ==========================================
@Composable
fun CalculatorTab(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val expr by viewModel.expression.collectAsStateWithLifecycle()
    val res by viewModel.result.collectAsStateWithLifecycle()
    val isDegree by viewModel.isDegree.collectAsStateWithLifecycle()
    val memory by viewModel.memoryValue.collectAsStateWithLifecycle()
    val history by viewModel.historyList.collectAsStateWithLifecycle()
    val formulas by viewModel.formulasList.collectAsStateWithLifecycle()
    val isEnglish by viewModel.isEnglish.collectAsStateWithLifecycle()

    val isHistoryLocked by viewModel.isHistoryLocked.collectAsStateWithLifecycle()
    val hasPinSet by viewModel.hasHistoryPinSet.collectAsStateWithLifecycle()
    val isUnlockedState by viewModel.isHistoryUnlockedState.collectAsStateWithLifecycle()

    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    var showSaveFormulaDialog by remember { mutableStateOf(false) }
    var formulaNameInput by remember { mutableStateOf("") }

    var showPinDialog by remember { mutableStateOf(false) }
    var pinSetupMode by remember { mutableStateOf(false) }
    var pinValue by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (spokenText != null) {
                playClickSound()
                viewModel.appendText(spokenText)
            }
        }
    }

    // Bottom sheets or expanders to view history
    var showHistory by remember { mutableStateOf(false) }
    var showSavedFormulas by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Upper action pill row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // DEG/RAD Toggle
            Button(
                onClick = {
                    playClickSound()
                    viewModel.toggleDegreeRadian()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(if (isDegree) "DEG" else "RAD", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            // Memory Status Indicator
            if (memory != 0.0) {
                Text(
                    text = "M: ${DecimalFormat("#.###").format(memory)}",
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Row {
                IconButton(onClick = {
                    playClickSound()
                    if (isHistoryLocked && !isUnlockedState) {
                        pinValue = ""
                        pinError = ""
                        pinSetupMode = !hasPinSet
                        showPinDialog = true
                    } else {
                        showHistory = !showHistory
                        showSavedFormulas = false
                    }
                }) {
                    Icon(
                        if (isHistoryLocked && !isUnlockedState) Icons.Default.Lock else Icons.Default.History,
                        contentDescription = "تاریخچه",
                        tint = if (showHistory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = {
                    playClickSound()
                    showSavedFormulas = !showSavedFormulas
                    showHistory = false
                }) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = "فرمول‌های ذخیره‌شده",
                        tint = if (showSavedFormulas) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Expanded screen for List views (History or Saved Formulas) or calculation display
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            if (showHistory) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEnglish) "Calculation History" else "تاریخچه محاسبات", 
                            fontWeight = FontWeight.Bold, 
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            // Print Report
                            IconButton(onClick = {
                                playClickSound()
                                if (history.isNotEmpty()) {
                                    printHistoryWeb(context, history, isEnglish)
                                } else {
                                    Toast.makeText(context, if (isEnglish) "History is empty!" else "تاریخچه خالی است!", Toast.LENGTH_SHORT).show()
                                }
                            }) {
                                Icon(Icons.Default.Print, contentDescription = "چاپ نتايج", tint = MaterialTheme.colorScheme.primary)
                            }

                            // Share TXT
                            IconButton(onClick = {
                                playClickSound()
                                if (history.isNotEmpty()) {
                                    shareHistoryAsTxt(context, history, isEnglish)
                                } else {
                                    Toast.makeText(context, if (isEnglish) "History is empty!" else "تاریخچه خالی است!", Toast.LENGTH_SHORT).show()
                                }
                            }) {
                                Icon(Icons.Default.Share, contentDescription = "خروجی متنی", tint = MaterialTheme.colorScheme.secondary)
                            }

                            // Delete Sweep
                            IconButton(onClick = {
                                playClickSound()
                                viewModel.clearAllHistory()
                            }) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = "حذف کل تاریخچه", tint = Color.Red)
                            }
                        }
                    }
                    Divider(modifier = Modifier.padding(vertical = 4.dp))
                    if (history.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isEnglish) "No history recorded yet" else "تاریخچه‌ای وجود ندارد", 
                                color = Color.Gray, 
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(history) { item ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    onClick = {
                                        playClickSound()
                                        viewModel.loadHistoryItem(item)
                                        showHistory = false
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.expression, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                                            Text("= ${item.result}", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(onClick = {
                                            playClickSound()
                                            viewModel.deleteHistoryItem(item)
                                        }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف این آیتم", tint = Color.Gray, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (showSavedFormulas) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Text("فرمول‌های پرکاربرد من", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Divider(modifier = Modifier.padding(vertical = 4.dp))
                    if (formulas.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("فرمول ذخیره شده‌ای وجود ندارد.\nمی‌توانید عبارتی بنویسید و با فشردن ستاره آن را ذخیره کنید.", color = Color.Gray, fontSize = 12.sp, textAlign = TextAlign.Center)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(formulas) { item ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    onClick = {
                                        playClickSound()
                                        viewModel.appendText(item.formulaExpression)
                                        showSavedFormulas = false
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            Text(item.formulaExpression, fontSize = 13.sp, color = Color.Gray)
                                        }
                                        IconButton(onClick = {
                                            playClickSound()
                                            viewModel.deleteFormula(item)
                                        }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف فرمول", tint = Color.Gray, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Classic Display Screen
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.End
                ) {
                    // Expression
                    Text(
                        text = expr.ifEmpty { "0" },
                        fontSize = 32.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        lineHeight = 38.sp
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))

                    // Result Row with Copy click
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (res.isNotEmpty() && res != "خطا") {
                                    playClickSound()
                                    clipboardManager.setText(AnnotatedString(res))
                                    Toast
                                        .makeText(context, "نتیجه با موفقیت کپی شد: $res", Toast.LENGTH_SHORT)
                                        .show()
                                }
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (expr.isNotEmpty()) {
                                        playClickSound()
                                        formulaNameInput = ""
                                        showSaveFormulaDialog = true
                                    }
                                },
                                modifier = Modifier.testTag("save_formula_button")
                            ) {
                                Icon(Icons.Default.StarOutline, contentDescription = "ذخیره عبارت به عنوان فرمول", tint = MaterialTheme.colorScheme.primary)
                            }

                            IconButton(
                                onClick = {
                                    playClickSound()
                                    try {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa")
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "مثلا بگویید: پنج ضربدر هفت")
                                        }
                                        voiceLauncher.launch(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "ورودی صوتی در این شبیه‌ساز در دسترس نیست", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Mic, contentDescription = "ورودی صوتی", tint = MaterialTheme.colorScheme.primary)
                            }
                        }

                        Text(
                            text = if (res.isNotEmpty()) "= $res" else "",
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState())
                        )
                    }
                }
            }
        }

        // Keypad (Standard & Scientific integrated beautifully)
        val keys = listOf(
            listOf("C", "⌫", "(", ")", "MC"),
            listOf("sin", "cos", "tan", "sqrt", "MR"),
            listOf("log", "ln", "^", "!", "M+"),
            listOf("7", "8", "9", "÷", "M-"),
            listOf("4", "5", "6", "×", "%"),
            listOf("1", "2", "3", "−", "π"),
            listOf("0", ".", "e", "+", "=")
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            keys.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { key ->
                        val isOp = key in listOf("÷", "×", "−", "+", "=", "%", "^", "!")
                        val isSci = key in listOf("sin", "cos", "tan", "sqrt", "log", "ln", "π", "e", "(", ")")
                        val isMem = key in listOf("MC", "MR", "M+", "M-")
                        val isClear = key in listOf("C", "⌫")

                        val containerColor = when {
                            key == "=" -> MaterialTheme.colorScheme.primary
                            isClear -> MaterialTheme.colorScheme.errorContainer
                            isOp -> MaterialTheme.colorScheme.secondaryContainer
                            isMem -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            isSci -> MaterialTheme.colorScheme.surfaceVariant
                            else -> MaterialTheme.colorScheme.surface
                        }

                        val contentColor = when {
                            key == "=" -> Color.White
                            isClear -> MaterialTheme.colorScheme.onErrorContainer
                            isOp -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        val weight = if (key == "=") 1f else 1f

                        Box(
                            modifier = Modifier
                                .weight(weight)
                                .aspectRatio(1.2f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(containerColor)
                                .clickable {
                                    playClickSound()
                                    when (key) {
                                        "C" -> viewModel.clear()
                                        "⌫" -> viewModel.backspace()
                                        "=" -> viewModel.evaluateExpression()
                                        "MC" -> viewModel.memoryClear()
                                        "MR" -> viewModel.memoryRecall()
                                        "M+" -> viewModel.memoryAdd()
                                        "M-" -> viewModel.memorySubtract()
                                        "sin", "cos", "tan", "log", "ln", "sqrt" -> viewModel.appendText("$key(")
                                        else -> viewModel.appendText(key)
                                    }
                                }
                                .testTag("btn_$key"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = key,
                                fontSize = if (isSci && key.length > 2) 13.sp else 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = contentColor
                            )
                        }
                    }
                }
            }
        }
    }

    // Save Formula Dialog
    if (showSaveFormulaDialog) {
        AlertDialog(
            onDismissRequest = { showSaveFormulaDialog = false },
            title = { Text("ذخیره فرمول پر کاربرد", textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth()) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("عبارت: $expr", fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = formulaNameInput,
                        onValueChange = { formulaNameInput = it },
                        label = { Text("نام یا عنوان فرمول") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    playClickSound()
                    viewModel.saveFormula(formulaNameInput, expr)
                    showSaveFormulaDialog = false
                }) {
                    Text("ذخیره")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    playClickSound()
                    showSaveFormulaDialog = false
                }) {
                    Text("انصراف")
                }
            }
        )
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(if (pinSetupMode) "تنظیم رمز تاریخچه" else "ورود رمز تاریخچه") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(if (pinSetupMode) "یک رمز عبور ۴ رقمی جهت حافظه رمزگذاری کنید:" else "برای دسترسی، رمز عبور را وارد کنید:")
                    OutlinedTextField(
                        value = pinValue,
                        onValueChange = { if (it.length <= 4) pinValue = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        label = { Text("رمز عبور") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pinError.isNotEmpty()) {
                        Text(pinError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        playClickSound()
                        if (pinValue.length < 4) {
                            pinError = "رمز عبور باید ۴ رقم باشد"
                        } else {
                            if (pinSetupMode) {
                                viewModel.setHistoryPin(pinValue)
                                viewModel.toggleHistoryLock(true)
                                viewModel.verifyHistoryPin(pinValue)
                                showPinDialog = false
                                showHistory = true
                                showSavedFormulas = false
                            } else {
                                if (viewModel.verifyHistoryPin(pinValue)) {
                                    showPinDialog = false
                                    showHistory = true
                                    showSavedFormulas = false
                                } else {
                                    pinError = "رمز عبور نامعتبر است ❌"
                                }
                            }
                        }
                    }
                ) {
                    Text("تایید")
                }
            },
            dismissButton = {
                TextButton(onClick = { playClickSound(); showPinDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}

// ==========================================
// 2. BASE & GRAPH TAB (Function Graphing & Programmer Calc)
// ==========================================
@Composable
fun BaseAndGraphTab(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    var subTab by remember { mutableStateOf(0) } // 0: Grapher, 1: Programmer Base
    
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        TabRow(
            selectedTabIndex = subTab,
            containerColor = Color.Transparent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(selected = subTab == 0, onClick = { playClickSound(); subTab = 0 }) {
                Text("رسم نمودار توابع", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold)
            }
            Tab(selected = subTab == 1, onClick = { playClickSound(); subTab = 1 }) {
                Text("ماشین حساب باینری/هگز", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold)
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        if (subTab == 0) {
            GrapherSection(viewModel, playClickSound)
        } else {
            ProgrammerSection(viewModel, playClickSound)
        }
    }
}

@Composable
fun GrapherSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val formula by viewModel.graphFormula.collectAsStateWithLifecycle()
    var formulaText by remember { mutableStateOf(formula) }

    // Calculate interactive coordinate points reactive to formula changes
    // Using simple points calculations
    val graphPoints = remember(formula) {
        val list = mutableListOf<Offset>()
        val normalized = formula.replace(" ", "").lowercase()
        // Compute x from -10 to +10, with stepping
        for (i in 0..160) {
            val xVal = -10.0 + (i / 160.0) * 20.0
            try {
                // Ensure correct notation replacements
                val parsedExpr = normalized.replace("x", "($xVal)")
                val yVal = MathEvaluator.evaluate(parsedExpr, isDegree = false)
                if (!yVal.isNaN() && !yVal.isInfinite()) {
                    list.add(Offset(xVal.toFloat(), yVal.toFloat()))
                }
            } catch (e: Exception) {
                // Skip rendering invalid values
            }
        }
        list
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("رسم توابع بر اساس x", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("ثابت‌ها و توابعی مانند cos(x)، sin(x)، x^2 یا x^3 پشتیبانی می‌شوند.", fontSize = 11.sp, color = Color.Gray)
            
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = formulaText,
                    onValueChange = { formulaText = it },
                    label = { Text("y = f(x)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Button(onClick = {
                    playClickSound()
                    viewModel.updateGraphFormula(formulaText)
                }, shape = RoundedCornerShape(12.dp)) {
                    Text("رسم")
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))

        // Visual Graph View
        Card(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                val axisColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                val curveColor = MaterialTheme.colorScheme.primary

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val centerX = w / 2
                    val centerY = h / 2

                    // Scaling: map X range [-10, 10] to width, Y range [-10, 10] to height
                    val scaleX = w / 20f
                    val scaleY = h / 20f // Invert Y when drawing on Android Canvas

                    // Draw grid lines
                    for (i in -10..10) {
                        val gx = centerX + (i * scaleX)
                        val gy = centerY - (i * scaleY)
                        // Vertical grid line
                        drawLine(color = gridColor, start = Offset(gx, 0f), end = Offset(gx, h), strokeWidth = 1f)
                        // Horizontal grid line
                        drawLine(color = gridColor, start = Offset(0f, gy), end = Offset(w, gy), strokeWidth = 1f)
                    }

                    // Main X and Y Axes
                    drawLine(color = axisColor, start = Offset(0f, centerY), end = Offset(w, centerY), strokeWidth = 3f)
                    drawLine(color = axisColor, start = Offset(centerX, 0f), end = Offset(centerX, h), strokeWidth = 3f)

                    // Draw coordinates of graphPoints
                    if (graphPoints.size > 1) {
                        val path = Path()
                        val first = graphPoints.first()
                        val firstPx = centerX + (first.x * scaleX)
                        val firstPy = centerY - (first.y * scaleY)
                        path.moveTo(firstPx, firstPy)

                        for (idx in 1 until graphPoints.size) {
                            val pt = graphPoints[idx]
                            val px = centerX + (pt.x * scaleX)
                            val py = centerY - (pt.y * scaleY)
                            // clip drawing overflow bounds
                            if (px in 0f..w && py in 0f..h) {
                                path.lineTo(px, py)
                            } else {
                                path.moveTo(px, py)
                            }
                        }
                        drawPath(path = path, color = curveColor, style = Stroke(width = 5f))
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "دامنه x و y نمایش داده شده: [۱۰- تا ۱۰]",
            fontSize = 11.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun ProgrammerSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val progInput by viewModel.progInput.collectAsStateWithLifecycle()
    val binVal by viewModel.binaryVal.collectAsStateWithLifecycle()
    val hexVal by viewModel.hexVal.collectAsStateWithLifecycle()
    val octalVal by viewModel.octalVal.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    fun copyToClipboard(txt: String, label: String) {
        clipboard.setText(AnnotatedString(txt))
        Toast.makeText(context, "$label کپی شد: $txt", Toast.LENGTH_SHORT).show()
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("ماشین‌حساب مهندسی و پایه‌ها", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        
        OutlinedTextField(
            value = progInput,
            onValueChange = {
                if (it.isEmpty() || it.toLongOrNull() != null) {
                    viewModel.setProgInput(it)
                }
            },
            label = { Text("عدد دهدهی (Decimal)") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )

        Divider(modifier = Modifier.padding(vertical = 4.dp))

        // Conversions Displays
        val formats = listOf(
            Triple("مبنای ۲ (Binary)", binVal, "کپی دودویی"),
            Triple("مبنای ۱۶ (Hexadecimal)", hexVal, "کپی شانزده‌تایی"),
            Triple("مبنای ۸ (Octal)", octalVal, "کپی هشت‌تایی")
        )

        formats.forEach { (label, value, copyLbl) ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(value.ifEmpty { "0" }, fontSize = 18.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = {
                        playClickSound()
                        copyToClipboard(value, label)
                    }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "کپی")
                    }
                }
            }
        }
    }
}

// ==========================================
// 3. CONVERTERS TAB (Units: Length, Weight, Temp, Vol & Currency)
// ==========================================
@Composable
fun ConvertersTab(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val convType by viewModel.converterType.collectAsStateWithLifecycle()
    val convInput by viewModel.convInput.collectAsStateWithLifecycle()
    val sourceUnit by viewModel.convSourceUnit.collectAsStateWithLifecycle()
    val targetUnit by viewModel.convTargetUnit.collectAsStateWithLifecycle()
    val resultVal by viewModel.convResult.collectAsStateWithLifecycle()

    val types = listOf(
        Pair("طول", "LENGTH"),
        Pair("وزن", "WEIGHT"),
        Pair("حجم", "VOLUME"),
        Pair("دما", "TEMPERATURE"),
        Pair("تبدیل ارز", "CURRENCY")
    )

    val unitsForType = when (convType) {
        "LENGTH" -> listOf("متر", "کیلومتر", "سانتی‌متر", "میلی‌متر", "اینچ", "مایل")
        "WEIGHT" -> listOf("گرم", "کیلوگرم", "میلی‌گرم", "پوند", "اونس")
        "VOLUME" -> listOf("لیتر", "میلی‌لیتر", "گالن", "فنجان")
        "TEMPERATURE" -> listOf("سلسیوس", "فارنهایت", "کلوین")
        "CURRENCY" -> listOf("دلار (USD)", "یورو (EUR)", "ریال (IRR)", "درهم (AED)")
        else -> emptyList()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("تبدیل واحدها و ارز", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)

        // Type select chip row
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            types.forEach { (title, key) ->
                FilterChip(
                    selected = convType == key,
                    onClick = {
                        playClickSound()
                        viewModel.setConverterType(key)
                    },
                    label = { Text(title, fontWeight = FontWeight.Bold) }
                )
            }
        }

        OutlinedTextField(
            value = convInput,
            onValueChange = {
                viewModel.setConvInput(it)
            },
            label = { Text("مقدار ورودی") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Source Unit Dropdowns (Represented beautifully with selectable chips inside a Row)
            Column(modifier = Modifier.weight(1f)) {
                Text("از واحد:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                unitsForType.forEach { unit ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (sourceUnit == unit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        onClick = {
                            playClickSound()
                            viewModel.setConverterUnits(unit, targetUnit)
                        }
                    ) {
                        Text(
                            unit,
                            modifier = Modifier.padding(8.dp).fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            color = if (sourceUnit == unit) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Target Unit Selector
            Column(modifier = Modifier.weight(1f)) {
                Text("به واحد:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(4.dp))
                unitsForType.forEach { unit ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (targetUnit == unit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        onClick = {
                            playClickSound()
                            viewModel.setConverterUnits(sourceUnit, unit)
                        }
                    ) {
                        Text(
                            unit,
                            modifier = Modifier.padding(8.dp).fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            color = if (targetUnit == unit) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Result Card with copy functional trigger
        val clipboard = LocalClipboardManager.current
        val context = LocalContext.current
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    playClickSound()
                    clipboard.setText(AnnotatedString(resultVal))
                    Toast.makeText(context, "نتیجه کپی شد: $resultVal", Toast.LENGTH_SHORT).show()
                },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("خروجی تبدیل", fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(
                    text = "$resultVal $targetUnit",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center
                )
                Text("برای کپی کلیک کنید", fontSize = 10.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f))
            }
        }
    }
}

// ==========================================
// 4. TOOLS TAB (Grid Dashboard + Sub-tools)
// ==========================================
@Composable
fun ToolsTab(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    var activeTool by remember { mutableStateOf(-1) } // -1: Dashboard
    val isEnglish by viewModel.isEnglish.collectAsStateWithLifecycle()
    val context = LocalContext.current

    if (activeTool == -1) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (isEnglish) "Smart Tools Dashboard 🔧" else "داشبورد ابزارهای هوشمند", 
                fontWeight = FontWeight.ExtraBold, 
                fontSize = 18.sp, 
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = if (isEnglish) "Explore utility metrics, physics formulas, and smart AI simulations:" else "ابزارهای کاربردی، مهندسی، یا شبیه‌سازها را انتخاب کنید:", 
                fontSize = 12.sp, 
                color = Color.Gray
            )

            // Grid of Cards
            val tools = listOf(
                Triple(
                    if (isEnglish) "AI Assistant 🧠" else "دستیار هوش مصنوعی 🧠",
                    if (isEnglish) "Analyze math text queries using Gemini AI models" else "محاسبه و تحلیل عبارات متنی با هوش مصنوعی",
                    Color(0xFF673AB7)
                ),
                Triple(
                    if (isEnglish) "Formula Scanner 📷" else "اسکنر فرمول 📷",
                    if (isEnglish) "Instantly read & solve formulas from images" else "تشخیص مسائل و فرمول‌ها از تصویر با هوش مصنوعی",
                    Color(0xFFE91E63)
                ),
                Triple(
                    if (isEnglish) "Math Games 🎮" else "بازی‌های ریاضی 🎮",
                    if (isEnglish) "Test your mental arithmetic speed and challenge yourself" else "مسابقه سرعت ذهن و رقابت صحیح/غلط ریاضی",
                    Color(0xFF4CAF50)
                ),
                Triple(
                    if (isEnglish) "Stats & Prob 📊" else "آمار و احتمال 📊",
                    if (isEnglish) "Mean, median, variance, and standard deviation" else "محاسبه میانگین، میانه، واریانس و انحراف معیار",
                    Color(0xFF00BCD4)
                ),
                Triple(
                    if (isEnglish) "Financial Math 💹" else "محاسبات مالی 💹",
                    if (isEnglish) "Loan payments, amortization interest estimators" else "محاسبات وام، سود و قسط ماهانه سریع",
                    Color(0xFFFF9800)
                ),
                Triple(
                    if (isEnglish) "Advanced Sci 🧬" else "علمی پیشرفته 🧬",
                    if (isEnglish) "GCD, LCM, Factorial, Combinations, Primes" else "ب.م.م، ک.م.م، جایگشت، ترکیب و عدد اول",
                    Color(0xFF9C27B0)
                ),
                Triple(
                    if (isEnglish) "Equation Solver 📐" else "حل معادلات 📐",
                    if (isEnglish) "Roots of linear and quadratic polynomial formulas" else "ریشه‌یابی و حل معادلات درجه اول و دوم",
                    Color(0xFF2196F3)
                ),
                Triple(
                    if (isEnglish) "Num to Words ✍️" else "عدد به حروف ✍️",
                    if (isEnglish) "Convert numerical values to spoken Persian script" else "تبدیل شماره‌های عددی به حروف فارسی باروانی",
                    Color(0xFF009688)
                ),
                Triple(
                    if (isEnglish) "Random Gen 🎲" else "تولید عدد تصادفی 🎲",
                    if (isEnglish) "Generate randomized integers in customizable ranges" else "ایجاد اعداد تصادفی با بازه تعیین شده",
                    Color(0xFF795548)
                ),
                Triple(
                    if (isEnglish) "Chronometer ⏱️" else "کرونومتر و تایمر ⏱️",
                    if (isEnglish) "Precision stopwatch with visual lap-time tracking" else "سنجش پیشرفته فعالیت‌های زمانی",
                    Color(0xFF607D8B)
                ),
                // --- NEW EXTIONSIONS ---
                Triple(
                    if (isEnglish) "Age Calculator 📅" else "محاسبه سن 📅",
                    if (isEnglish) "Calculate your exact age, astrological sign, and metrics" else "محاسبه دقیق سن، زمان سپری‌شده و برج فلکی",
                    Color(0xFF03A9F4)
                ),
                Triple(
                    if (isEnglish) "Date Interval 📆" else "فاصله دو تاریخ 📆",
                    if (isEnglish) "Calculate days, weeks, and months between two dates" else "حساب کردن فاصله روزها و ماه‌ها بین دو تاریخ",
                    Color(0xFF3F51B5)
                ),
                Triple(
                    if (isEnglish) "Motion / Velocity ⏱️" else "فیزیک حرکت ⏱️",
                    if (isEnglish) "Calculate relationship between speed, distance, and time" else "سنجش فرمول سرعت، مسافت پیموده شده یا زمان",
                    Color(0xFF009688)
                ),
                Triple(
                    if (isEnglish) "Periodic Table 🧪" else "جدول تناوبی 🧪",
                    if (isEnglish) "Interactive chemical element parameters & atomic facts" else "جدول عناصر شیمیایی با جزئیات کامل علمی",
                    Color(0xFF2196F3)
                ),
                Triple(
                    if (isEnglish) "ASCII & Unicode 📡" else "کدهای متنی 📡",
                    if (isEnglish) "ASCII/Unicode text converter with binary details" else "نمایش کدهای متنی کاراکتر و تبدیل متقابل آنها",
                    Color(0xFF9C27B0)
                ),
                Triple(
                    if (isEnglish) "Password Maker 🔑" else "ساخت رمز عبور 🔑",
                    if (isEnglish) "Generate customizable secure passwords on device" else "تولید رمزهای مستحکم با ویژگی‌های دلخواه",
                    Color(0xFF4CAF50)
                ),
                Triple(
                    if (isEnglish) "Dice & Coin 🎲" else "تاس و سکه 🎲",
                    if (isEnglish) "Physics coin flip simulation and dice rolling logs" else "انداختن واقع‌گرایانه سکه و پرتاب همزمان تاس",
                    Color(0xFFFF9800)
                ),
                Triple(
                    if (isEnglish) "Construction 🏗️" else "محاسبات ساختمانی 🏗️",
                    if (isEnglish) "Estimate materials, brick counts, concrete volumes" else "مسیر اندازه آجر، مصالح، حجم بتن و گچ ساختمان",
                    Color(0xFF795548)
                ),
                Triple(
                    if (isEnglish) "Electricity Cost ⚡" else "هزینه برق مصرفی ⚡",
                    if (isEnglish) "Estimates power usage fee, carbon emission impact" else "برآورد تعرفه برق دوره‌ای لوازم خانگی مختلف",
                    Color(0xFFFFC107)
                ),
                Triple(
                    if (isEnglish) "Car Fuel Math 🚗" else "مصرف سوخت 🚗",
                    if (isEnglish) "L/100km efficiency estimator with price calculation" else "سنجش بنزین مصرفی خودرو و متوسط هزینه مسیر",
                    Color(0xFF607D8B)
                ),
                Triple(
                    if (isEnglish) "Sudoku Solver 🧠" else "حل سودوکو 🧠",
                    if (isEnglish) "Solve any 9x9 Sudoku instantly via backtracking solver" else "ورود جدول سودوکو و دریافت حل آنی خانه ها",
                    Color(0xFFE91E63)
                ),
                Triple(
                    if (isEnglish) "Tic-Tac-Toe Game ♟️" else "بازی دوز چندنفره ♟️",
                    if (isEnglish) "Classic 3x3 match against friends or smart internal AI" else "بازی دوز خاطره‌انگیز با هوش مصنوعی یا دو نفره",
                    Color(0xFF673AB7)
                )
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(tools) { index, item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clickable {
                                playClickSound()
                                activeTool = index
                            }
                            .testTag("tool_card_${index}"),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ),
                        border = BorderStroke(1.dp, item.third.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(item.third.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(item.first.takeLast(1), fontSize = 16.sp)
                            }
                            Column {
                                Text(
                                    item.first.dropLast(2),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    item.second,
                                    fontSize = 9.sp,
                                    color = Color.Gray,
                                    lineHeight = 11.sp,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Tool view with return header
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { playClickSound(); activeTool = -1 }) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack, 
                        contentDescription = if (isEnglish) "Go Back" else "بازگشت به ابزارها"
                    )
                }
                val toolTitles = listOf(
                    "دستیار هوش مصنوعی 🧠", "اسکنر فرمول 📷", "بازی پیشرفته ریاضی 🎮", 
                    "آمار و احتمال 📊", "محاسبه مالی 💹", "علمی پیشرفته 🧬", 
                    "حل معادلات درجه ۱ و ۲ 📐", "تبدیل عدد به حروف ✍️", 
                    "تولید عدد تصادفی 🎲", "کرونومتر و تایمر ⏱️",
                    "محاسبه سن 📅", "فاصله دو تاریخ 📆", "رابطه سرعت و مسافت ⏱️",
                    "جدول تناوبی عناصر 🧪", "کدهای ASCII و یونیکد 📡", "تولید رمز عبور تصادفی 🔑",
                    "شبیه‌ساز تاس و سکه 🎲", "محاسبات ساختمانی 🏗️", "مصرف برق و هزینه آن ⚡",
                    "محاسبه مصرف سوخت خودرو 🚗", "حل‌کننده سودوکو 🧠", "بازی دوز چندنفره ♟️"
                )
                val engToolTitles = listOf(
                    "AI Assistant 🧠", "Formula Scanner 📷", "Math Quiz 🎮", 
                    "Stats & Prob 📊", "Financial Math 💹", "Advanced Sci 🧬", 
                    "Equation Solver 📐", "Num to Words ✍️", 
                    "Random Range 🎲", "Stopwatch & Timer ⏱️",
                    "Age Calculator 📅", "Date Interval 📆", "Speed, Distance, Time ⏱️",
                    "Periodic Elements 🧪", "ASCII & Unicode Codes 📡", "Secure Password Maker 🔑",
                    "Simulate Dice & Coin 🎲", "Construction Estimator 🏗️", "Electricity Consume Cost ⚡",
                    "Car Fuel Tracker 🚗", "Backtracking Sudoku Solver 🧠", "Bilingual Tic-Tac-Toe Game ♟️"
                )
                Text(
                    text = if (isEnglish) engToolTitles[activeTool] else toolTitles[activeTool], 
                    fontWeight = FontWeight.Bold, 
                    fontSize = 15.sp, 
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(48.dp))
            }

            Divider(modifier = Modifier.padding(vertical = 4.dp))

            Box(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                when (activeTool) {
                    0 -> AiAssistantSection(viewModel, playClickSound)
                    1 -> FormulaScanSection(viewModel, playClickSound)
                    2 -> MathGamesSection(viewModel, playClickSound)
                    3 -> StatisticsSection(viewModel, playClickSound)
                    4 -> FinancialSection(viewModel, playClickSound)
                    5 -> AdvancedScientificSection(viewModel, playClickSound)
                    6 -> EquationSolverSection(viewModel, playClickSound)
                    7 -> NumbersToWordsSection(viewModel, playClickSound)
                    8 -> RandomGeneratorSection(viewModel, playClickSound)
                    9 -> ChronoSection(viewModel, playClickSound)
                    // New requested sub-tools
                    10 -> AgeCalculatorSection(viewModel, playClickSound)
                    11 -> DateIntervalSection(viewModel, playClickSound)
                    12 -> MotionVelocitySection(viewModel, playClickSound)
                    13 -> PeriodicTableSection(viewModel, playClickSound)
                    14 -> AsciiUnicodeSection(viewModel, playClickSound)
                    15 -> PasswordMakerSection(viewModel, playClickSound)
                    16 -> DiceCoinSection(viewModel, playClickSound)
                    17 -> ConstructionSection(viewModel, playClickSound)
                    18 -> ElectricityCostSection(viewModel, playClickSound)
                    19 -> CarFuelSection(viewModel, playClickSound)
                    20 -> SudokuSolverSection(viewModel, playClickSound)
                    21 -> TicTacToeSection(viewModel, playClickSound)
                }
            }
        }
    }
}

// ------------------------------------------
// Sub-Tool 0: AI Assistant
// ------------------------------------------
@Composable
fun AiAssistantSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val aiInput by viewModel.aiInputText.collectAsStateWithLifecycle()
    val aiResult by viewModel.aiResultText.collectAsStateWithLifecycle()
    val loading by viewModel.aiLoading.collectAsStateWithLifecycle()
    
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (spokenText != null) {
                playClickSound()
                viewModel.setAiInputText(spokenText)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "عبارت متنی خود را به هر زبانی مانند «پنجاه ضربدر هفت» یا «۲۰ درصد ۳۵۰» بنویسید تا دستیار هوشمند آن را محاسبه کند:",
            fontSize = 11.sp,
            color = Color.Gray
        )

        OutlinedTextField(
            value = aiInput,
            onValueChange = { viewModel.setAiInputText(it) },
            label = { Text("مثال: پنجاه ضربدر هفت") },
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                IconButton(onClick = {
                    playClickSound()
                    try {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "بگویید مثلاً: پنجاه ضربدر هفت")
                        }
                        voiceLauncher.launch(intent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "ورودی صوتی پشتیبانی نمی‌شود", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Icon(Icons.Default.Mic, contentDescription = "گفتار")
                }
            }
        )

        Button(
            onClick = { playClickSound(); viewModel.calculateWithAi(aiInput) },
            modifier = Modifier.fillMaxWidth(),
            enabled = aiInput.isNotEmpty() && !loading
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Text("محاسبه با هوش مصنوعی")
            }
        }

        if (aiResult.isNotEmpty() || loading) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (aiResult.isNotEmpty()) {
                            clipboard.setText(AnnotatedString(aiResult))
                            Toast.makeText(context, "پاسخ کپی شد", Toast.LENGTH_SHORT).show()
                        }
                    },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("پاسخ دستیار هوش مصنوعی:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (loading) {
                        Text("درحال بررسی و تحلیل ریاضی توسط Gemini...", fontSize = 12.sp, color = Color.Gray)
                    } else {
                        Text(aiResult, fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("برای کپی سریع کلیک کنید 📋", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

// ------------------------------------------
// Sub-Tool 1: Formula Scanner
// ------------------------------------------
@Composable
fun FormulaScanSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val scanResult by viewModel.scanResultText.collectAsStateWithLifecycle()
    val loading by viewModel.scanLoading.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedPresetBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedPresetName by remember { mutableStateOf("") }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val input = context.contentResolver.openInputStream(uri)
                val bitmap = BitmapFactory.decodeStream(input)
                if (bitmap != null) {
                    selectedPresetBitmap = bitmap
                    selectedPresetName = "تصویر گالری"
                    viewModel.scanFormulaFromImage(bitmap)
                }
            } catch (e: Exception) {
                Toast.makeText(context, "خطا در بارگذاری تصویر", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("می‌توانید عکس فرمولی را از گالری بالا بیاورید یا از فرمول‌های پیش‌فرض معروف زیر برای آزمایش سرعت استفاده کنید:", fontSize = 11.sp, color = Color.Gray)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { playClickSound(); pickerLauncher.launch("image/*") },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = "گالری", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("گالری", fontSize = 12.sp)
            }
        }

        Text("آزمایش سریع با مثال‌های واقعی ریاضی/فیزیک:", fontWeight = FontWeight.Bold, fontSize = 12.sp)

        val samplePresets = listOf(
            "معادله درجه دوم: y = 2x^2 + 5x - 3",
            "بهره مرکب مالی: A = P(1 + r/n)^(nt)",
            "مساحت بیضی هندسی: A = π * a * b",
            "سرعت فیزیک نیوتن: v = u + a*t"
        )

        samplePresets.forEach { preset ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        playClickSound()
                        selectedPresetName = preset
                        val dummy = Bitmap.createBitmap(150, 150, Bitmap.Config.ARGB_8888)
                        selectedPresetBitmap = dummy
                        viewModel.scanFormulaFromImage(dummy)
                    },
                colors = CardDefaults.cardColors(
                    containerColor = if (selectedPresetName == preset) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("√", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(preset, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (selectedPresetBitmap != null) {
            Text("فرمول بارگذاری شده: $selectedPresetName", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }

        if (scanResult.isNotEmpty() || loading) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (scanResult.isNotEmpty()) {
                            clipboard.setText(AnnotatedString(scanResult))
                            Toast.makeText(context, "تحلیل فرمول ذخیره شد", Toast.LENGTH_SHORT).show()
                        }
                    },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("حل تشریحی توسط هوش مصنوعی Gemini:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (loading) {
                        Text("هوش مصنوعی در حال بازخوانی تصویر و تولید پاسخ تشریحی است...", fontSize = 12.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else {
                        Text(scanResult, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("جهت کپی تمام فرمول و محاسبات کلیک کنید 📋", fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

// ------------------------------------------
// Sub-Tool 2: Math Games Arena
// ------------------------------------------
@Composable
fun MathGamesSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val gameScore by viewModel.gameScore.collectAsStateWithLifecycle()
    val gameQuestion by viewModel.gameQuestion.collectAsStateWithLifecycle()
    val gameOptions by viewModel.gameOptions.collectAsStateWithLifecycle()
    val gameTimeLeft by viewModel.gameTimeLeft.collectAsStateWithLifecycle()
    val gameFeedback by viewModel.gameFeedback.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (gameState == 0) {
            Text("به استادیوم بازی ریاضی خوش‌آمدید! 🎮", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
            Text("مهارت ذهنی و سرعت عمل خود را بسنجید، رکورد جدید بزنید و برای تغییر سطح خود امتیاز XP کسب کنید!", fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { playClickSound(); viewModel.startSpeedMath() },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("⏱️", fontSize = 24.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("مسابقه سرعت ذهن", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("محاسبه سریع گزینه‌ای در ۳۰ ثانیه برای کسب امتیاز", fontSize = 10.sp, color = Color.Gray)
                    }
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { playClickSound(); viewModel.startTrueFalse() },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("⚖️", fontSize = 24.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("چالش صحیح یا غلط", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("بررسی سریع صحت تساوی نشان داده شده ریاضی در کمترین زمان", fontSize = 10.sp, color = Color.Gray)
                    }
                }
            }

            if (gameFeedback.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth().animateContentSize(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Text(gameFeedback, modifier = Modifier.padding(16.dp), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer, textAlign = TextAlign.Center)
                }
            }
        } else {
            // Active Quiz Game
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("امتیاز فعلی شما: $gameScore ⭐", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
                Text("زمان باقی‌مانده: $gameTimeLeft ثانیه ⏲️", fontWeight = FontWeight.Bold, color = if (gameTimeLeft < 8) Color.Red else MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
            }

            Text("فرمول یا پرسش جاری را محاسبه کنید:", fontSize = 11.sp, color = Color.Gray)
            
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Text(
                    gameQuestion, 
                    fontSize = 32.sp, 
                    fontWeight = FontWeight.ExtraBold, 
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    textAlign = TextAlign.Center
                )
            }

            if (gameFeedback.isNotEmpty()) {
                Text(gameFeedback, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Game Options Rows
            gameOptions.forEach { opt ->
                Button(
                    onClick = { playClickSound(); viewModel.submitGameAnswer(opt) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(opt, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(onClick = { playClickSound(); viewModel.quitGame() }) {
                Text("خروج داوطلبانه از چالش فعلی", color = Color.Red, fontSize = 12.sp)
            }
        }
    }
}

// ------------------------------------------
// Sub-Tool 3: Statistics Mode
// ------------------------------------------
@Composable
fun StatisticsSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val statsInput by viewModel.statsInput.collectAsStateWithLifecycle()
    val statsOutput by viewModel.statsOutput.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("اعداد مورد نظر را با کاما انگلیسی (,) جدا کرده و بنویسید تا آمار کامل آن را محاسبه کنیم:", fontSize = 11.sp, color = Color.Gray)

        OutlinedTextField(
            value = statsInput,
            onValueChange = { viewModel.setStatsInput(it) },
            label = { Text("مثال: 2, 4, 4, 4, 5, 5, 7, 9") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Button(
            onClick = { playClickSound(); viewModel.calculateStats() },
            modifier = Modifier.fillMaxWidth(),
            enabled = statsInput.isNotEmpty()
        ) {
            Text("محاسبه شاخص‌های کامل آماری 📊")
        }

        statsOutput?.let { out ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("مقادیر آماری استخراج شده:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                    Divider()
                    out.forEach { (key, valString) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(key, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(valString, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------
// Sub-Tool 4: Financial Calculation Section
// ------------------------------------------
@Composable
fun FinancialSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val principal by viewModel.finPrincipal.collectAsStateWithLifecycle()
    val rate by viewModel.finRate.collectAsStateWithLifecycle()
    val term by viewModel.finTerm.collectAsStateWithLifecycle()
    val result by viewModel.finResult.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("محاسبه سریع اقساط انواع وام‌های مسکن، خرید یا خودرو:", fontSize = 11.sp, color = Color.Gray)

        OutlinedTextField(
            value = principal,
            onValueChange = { viewModel.updateFinancialInputs(it, rate, term) },
            label = { Text("اصل مبلغ خالص وام (ریال)") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )

        OutlinedTextField(
            value = rate,
            onValueChange = { viewModel.updateFinancialInputs(principal, it, term) },
            label = { Text("سود درصد بانکی سالانه (درصد)") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )

        OutlinedTextField(
            value = term,
            onValueChange = { viewModel.updateFinancialInputs(principal, rate, it) },
            label = { Text("کل مدت بازپرداخت (تعداد ماه‌ها)") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )

        Button(
            onClick = { playClickSound(); viewModel.calculateFinancial() },
            modifier = Modifier.fillMaxWidth(),
            enabled = principal.isNotEmpty() && rate.isNotEmpty() && term.isNotEmpty()
        ) {
            Text("محاسبه قسط ماهانه و سود کل 💹")
        }

        result?.let { finMap ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("خروجی بازپرداخت اقساط:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                    Divider()
                    finMap.forEach { (key, valString) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(key, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(valString, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------
// Sub-Tool 5: Advanced Scientific Section
// ------------------------------------------
@Composable
fun AdvancedScientificSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val n by viewModel.sciInputN.collectAsStateWithLifecycle()
    val r by viewModel.sciInputR.collectAsStateWithLifecycle()
    val result by viewModel.sciResult.collectAsStateWithLifecycle()

    var aStr by remember { mutableStateOf("") }
    var bStr by remember { mutableStateOf("") }
    var primeNumStr by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Combinatorics nPr & nCr
        Text("ترکیب و جایگشت فاکتوریل (C(n,r) & P(n,r)):", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = n,
                onValueChange = { viewModel.updateSciInputs(it, r) },
                label = { Text("مقدار n") },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
            OutlinedTextField(
                value = r,
                onValueChange = { viewModel.updateSciInputs(n, it) },
                label = { Text("مقدار r") },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { playClickSound(); viewModel.calculateNPr() },
                modifier = Modifier.weight(1f)
            ) { Text("جایگشت (nPr)") }
            Button(
                onClick = { playClickSound(); viewModel.calculateNCr() },
                modifier = Modifier.weight(1f)
            ) { Text("ترکیب (nCr)") }
        }

        Divider()

        // GCD and LCM
        Text("بزرگترین مقسوم علیه مشترک و ک.م.م (GCD & LCM):", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = aStr,
                onValueChange = { aStr = it },
                label = { Text("عدد اول") },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
            OutlinedTextField(
                value = bStr,
                onValueChange = { bStr = it },
                label = { Text("عدد دوم") },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
        }
        Button(
            onClick = { playClickSound(); viewModel.calculateGcdLcm(aStr, bStr) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("محاسبه مقادیر مشترک") }

        Divider()

        // Prime Checking
        Text("بررسی اول بودن عدد طبیعی:", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(
            value = primeNumStr,
            onValueChange = { primeNumStr = it },
            label = { Text("عدد مورد ارزیابی") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )
        Button(
            onClick = { playClickSound(); viewModel.checkPrime(primeNumStr) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("ارزیابی مقسوم‌علیه اولیه") }

        if (result.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth().animateContentSize(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Text(
                    result, 
                    modifier = Modifier.padding(16.dp).fillMaxWidth(), 
                    fontWeight = FontWeight.Bold, 
                    fontSize = 14.sp, 
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun EquationSolverSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val a by viewModel.coeffA.collectAsStateWithLifecycle()
    val b by viewModel.coeffB.collectAsStateWithLifecycle()
    val c by viewModel.coeffC.collectAsStateWithLifecycle()
    val sol by viewModel.solverResult.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("حل معادله درجه اول و دوم Ax² + Bx + C = 0", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = a,
                onValueChange = { viewModel.updateCoeffs(it, b, c) },
                label = { Text("ضریب A") },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
            OutlinedTextField(
                value = b,
                onValueChange = { viewModel.updateCoeffs(a, it, c) },
                label = { Text("ضریب B") },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
            OutlinedTextField(
                value = c,
                onValueChange = { viewModel.updateCoeffs(a, b, it) },
                label = { Text("ضریب C") },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
        }

        Button(
            onClick = { playClickSound(); viewModel.solveEquation() },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("محاسبه ریشه‌ها")
        }

        Card(
            modifier = Modifier.fillMaxWidth().weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = sol.ifEmpty { "پاسخی هنوز محاسبه نشده است" },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun NumbersToWordsSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val input by viewModel.wordInput.collectAsStateWithLifecycle()
    val words by viewModel.wordResult.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("تبدیل عدد به حروف فاری", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        
        OutlinedTextField(
            value = input,
            onValueChange = { viewModel.updateWordInput(it) },
            label = { Text("عدد مورد نظر را وارد کنید") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clickable {
                    playClickSound()
                    clipboard.setText(AnnotatedString(words))
                    Toast.makeText(context, "حروف کپی شد: $words", Toast.LENGTH_SHORT).show()
                },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(words, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("برای کپی عبارت کلیک کنید", fontSize = 11.sp, color = Color.Gray)
                }
            }
        }
    }
}

@Composable
fun RandomGeneratorSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val min by viewModel.randMin.collectAsStateWithLifecycle()
    val max by viewModel.randMax.collectAsStateWithLifecycle()
    val result by viewModel.randResult.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("تولید عدد تصادفی", fontWeight = FontWeight.Bold, fontSize = 14.sp)

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedTextField(
                value = min,
                onValueChange = { viewModel.setRandRange(it, max) },
                label = { Text("حداقل (Min)") },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
            OutlinedTextField(
                value = max,
                onValueChange = { viewModel.setRandRange(min, it) },
                label = { Text("حداکثر (Max)") },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
        }

        Button(
            onClick = { playClickSound(); viewModel.generateRandom() },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("تولید عدد")
        }

        Card(
            modifier = Modifier.fillMaxWidth().weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = result.ifEmpty { "عدد تصادفی" },
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun ChronoSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    var timerMode by remember { mutableStateOf(0) } // 0: Stopwatch, 1: Timer

    val swTime by viewModel.stopwatchTimeMs.collectAsStateWithLifecycle()
    val swRunning by viewModel.isStopwatchRunning.collectAsStateWithLifecycle()

    val trRemain by viewModel.timerRemainingSec.collectAsStateWithLifecycle()
    val trRunning by viewModel.isTimerRunning.collectAsStateWithLifecycle()

    // Formatter helpers
    fun formatMs(ms: Long): String {
        val totalSecs = ms / 1000
        val minutes = totalSecs / 60
        val remainingSecs = totalSecs % 60
        val cents = (ms % 1000) / 10
        return String.format("%02d:%02d.%02d", minutes, remainingSecs, cents)
    }

    fun formatSec(sec: Long): String {
        val minutes = sec / 60
        val remainingSecs = sec % 60
        return String.format("%02d:%02d", minutes, remainingSecs)
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TabRow(selectedTabIndex = timerMode, containerColor = Color.Transparent) {
            Tab(selected = timerMode == 0, onClick = { playClickSound(); timerMode = 0 }) {
                Text("کرونومتر", modifier = Modifier.padding(10.dp), fontWeight = FontWeight.Bold)
            }
            Tab(selected = timerMode == 1, onClick = { playClickSound(); timerMode = 1 }) {
                Text("تایمر معکوس", modifier = Modifier.padding(10.dp), fontWeight = FontWeight.Bold)
            }
        }

        if (timerMode == 0) {
            // Stopwatch Graphical Card
            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(formatMs(swTime), fontSize = 48.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Button(
                            onClick = {
                                playClickSound()
                                if (swRunning) viewModel.pauseStopwatch() else viewModel.startStopwatch()
                            }
                        ) {
                            Text(if (swRunning) "توقف" else "شروع")
                        }
                        Button(
                            onClick = {
                                playClickSound()
                                viewModel.resetStopwatch()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("ریست")
                        }
                    }
                }
            }
        } else {
            // Timer Interface
            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(formatSec(trRemain), fontSize = 48.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
                    
                    Spacer(modifier = Modifier.height(16.dp))

                    // Duration selector chips
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30L, 60L, 120L, 300L).forEach { secs ->
                            val label = when (secs) {
                                30L -> "۳۰ ثانیه"
                                60L -> "۱ دقیقه"
                                120L -> "۲ دقیقه"
                                300L -> "۵ دقیقه"
                                else -> ""
                            }
                            AssistChip(
                                onClick = { playClickSound(); viewModel.setTimerDuration(secs) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Button(
                            onClick = {
                                playClickSound()
                                if (trRunning) viewModel.pauseTimer() else viewModel.startTimer()
                            }
                        ) {
                            Text(if (trRunning) "توقف" else "شروع")
                        }
                        Button(
                            onClick = {
                                playClickSound()
                                viewModel.resetTimer()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("ریست")
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 5. SETTINGS TAB (Preferences, Gamification, and Security)
// ==========================================
@Composable
fun SettingsTab(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val isSoundEnabled by viewModel.isSoundEnabled.collectAsStateWithLifecycle()
    val activeColor by viewModel.themeColor.collectAsStateWithLifecycle()

    // Gamification state
    val userXp by viewModel.userXp.collectAsStateWithLifecycle()
    val userLevel by viewModel.userLevel.collectAsStateWithLifecycle()
    val unlockedBadges by viewModel.unlockedBadges.collectAsStateWithLifecycle()

    // PIN stats
    val isLockActive by viewModel.isHistoryLocked.collectAsStateWithLifecycle()
    val hasPinSet by viewModel.hasHistoryPinSet.collectAsStateWithLifecycle()

    // Cloud backup state
    val cloudStatus by viewModel.cloudSyncStatus.collectAsStateWithLifecycle()
    val cloudSyncing by viewModel.isCloudSyncing.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var inputPinVal by remember { mutableStateOf("") }
    var pinSetupOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("پروفایل کاربری و دستاوردها 🏆", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
        
        // Profile Level Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Lv $userLevel", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        val titles = listOf("نوآموز ریاضی 📐", "محاسب برنز ⚔️", "قهرمان نقره‌ای 🥈", "کاشف معماها 👑", "استاد برتر هوش ریاضی 🧠")
                        val currentTitle = titles.getOrElse(userLevel - 1) { "فیلسوف ریاضی 🌌" }
                        Text(currentTitle, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        
                        val needed = userLevel * 100
                        Text("$userXp / $needed XP", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
                
                // Progress Bar
                val progress = userXp.toFloat() / (userLevel * 100).toFloat()
                LinearProgressIndicator(
                    progress = progress.coerceIn(0f, 1f),
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary
                )

                // Badges row
                Text("نشان‌های کسب شده:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                val allBadges = mapOf(
                    "first_calc" to "اولین قدم 🚀",
                    "ai_power" to "دانشمند هوشمند 🧠",
                    "formula_scan" to "بینش عددی 📷",
                    "math_champ" to "باهوش ریاضی 🏆",
                    "level_2" to "فارق‌التحصیل ۲ 🎓"
                )

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allBadges.forEach { (key, title) ->
                        val earned = unlockedBadges.contains(key) || (key == "level_2" && userLevel >= 2)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (earned) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.3f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(title, color = if (earned) Color.White else Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Divider()

        Text("تنظیمات امنیتی و پشتیبان‌گیری", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)

        // PIN lock setting card
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("قفـل تاریخچه محاسبات 🔐", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("نیاز به رمز عبور پیش از گشودن تاریخچه", fontSize = 10.sp, color = Color.Gray)
                    }
                    Switch(
                        checked = isLockActive,
                        enabled = hasPinSet,
                        onCheckedChange = {
                            playClickSound()
                            viewModel.toggleHistoryLock(it)
                        }
                    )
                }

                if (hasPinSet) {
                    Text("رمز ۴ رقمی از قبل تنظیم شده است ✅", fontSize = 11.sp, color = Color.Green, fontWeight = FontWeight.Bold)
                } else {
                    Text("هنوز رمز عبوری تنظیم نکرده‌اید ❌", fontSize = 11.sp, color = Color.Red)
                }

                Button(
                    onClick = { playClickSound(); pinSetupOpen = !pinSetupOpen },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text(if (hasPinSet) "تغییر رمز تاریخچه" else "تنظیم اول رمز عبور")
                }

                if (pinSetupOpen) {
                    OutlinedTextField(
                        value = inputPinVal,
                        onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) inputPinVal = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        label = { Text("رمز عبور جدید ۴ رقمی") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            playClickSound()
                            if (inputPinVal.length == 4) {
                                viewModel.setHistoryPin(inputPinVal)
                                viewModel.toggleHistoryLock(true)
                                Toast.makeText(context, "رمز عبور با موفقیت تنظیم شد!", Toast.LENGTH_SHORT).show()
                                inputPinVal = ""
                                pinSetupOpen = false
                            } else {
                                Toast.makeText(context, "رمز عبور باید ۴ رقم باشد!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = inputPinVal.length == 4,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ثبت و فعالسازی رمز")
                    }
                }
            }
        }

        // Cloud sync sync sync
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("فضای پشتیبان‌گیری ابری ☁️", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(cloudStatus, fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                
                Button(
                    onClick = { playClickSound(); viewModel.syncWithCloud() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !cloudSyncing
                ) {
                    if (cloudSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("همگام‌سازی و پشتیبان‌گیری روی سرور")
                    }
                }
            }
        }

        Divider()

        // Toggle Dark Mode switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("حالت تیره (Dark Mode)", fontWeight = FontWeight.Bold)
                Text("تغییر بین ظاهر تیره و روشن", fontSize = 11.sp, color = Color.Gray)
            }
            Switch(
                checked = isDarkMode,
                onCheckedChange = {
                    playClickSound()
                    viewModel.toggleDarkMode()
                }
            )
        }

        // Sound option switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("صدای فشردن دکمه‌ها", fontWeight = FontWeight.Bold)
                Text("پخش افکت صوتی کلیک با فشردن دکمه‌ها", fontSize = 11.sp, color = Color.Gray)
            }
            Switch(
                checked = isSoundEnabled,
                onCheckedChange = {
                    playClickSound()
                    viewModel.toggleSoundEnabled()
                }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Change Theme selections
        Text("تغییر رنگ و تم برنامه", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("تم رنگی دلخواه را انتخاب کنید:", fontSize = 12.sp)
                
                // Colors Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AppThemeColor.values().forEach { col ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable {
                                    playClickSound()
                                    viewModel.setThemeColor(col)
                                }
                                .padding(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(col.primary)
                                    .border(
                                        width = if (activeColor == col) 4.dp else 0.dp,
                                        color = if (isDarkMode) Color.White else Color.Black,
                                        shape = CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(col.displayName, fontSize = 11.sp, fontWeight = if (activeColor == col) FontWeight.ExtraBold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// HISTORY PRINTING AND SHARING HELPERS
// ==========================================
fun printHistoryWeb(context: android.content.Context, history: List<com.example.data.database.HistoryEntity>, isEnglish: Boolean) {
    val webView = android.webkit.WebView(context)
    val htmlBuilder = java.lang.StringBuilder()
    htmlBuilder.append("<html><head><style>")
    htmlBuilder.append("body { font-family: sans-serif; padding: 25px; direction: ${if (isEnglish) "ltr" else "rtl"}; background-color: #fafafa; color: #333; }")
    htmlBuilder.append("h1 { color: #673AB7; text-align: center; font-size: 24px; margin-bottom: 5px; }")
    htmlBuilder.append(".subtitle { text-align: center; font-size: 14px; color: #666; margin-bottom: 30px; }")
    htmlBuilder.append("table { width: 100%; border-collapse: collapse; box-shadow: 0 2px 5px rgba(0,0,0,0.05); background: white; }")
    htmlBuilder.append("th, td { border: 1px solid #e0e0e0; padding: 14px 16px; text-align: ${if (isEnglish) "left" else "right"}; }")
    htmlBuilder.append("th { background-color: #673AB7; color: white; font-weight: bold; }")
    htmlBuilder.append("tr:nth-child(even) { background-color: #f9f9f9; }")
    htmlBuilder.append(".expr { font-family: monospace; font-size: 15px; color: #555; }")
    htmlBuilder.append(".res { font-size: 16px; color: #2e7d32; font-weight: bold; }")
    htmlBuilder.append(".footer { text-align: center; font-size: 11px; margin-top: 40px; color: #999; border-top: 1px solid #eee; padding-top: 15px; }")
    htmlBuilder.append("</style></head><body>")

    htmlBuilder.append("<h1>${if (isEnglish) "Bilingual Calculator Report" else "کارنامه چاپی محاسبات هوشمند"}</h1>")
    htmlBuilder.append("<div class='subtitle'>${if (isEnglish) "Generated on Android device standard layout" else "صادر شده به صورت خودکار توسط نرم‌افزار"}</div>")
    
    htmlBuilder.append("<table><tr><th style='width: 10%;'>${if (isEnglish) "No." else "ردیف"}</th><th style='width: 55%;'>${if (isEnglish) "Mathematical Expression" else "شرح فرمول محاسباتی"}</th><th style='width: 35%;'>${if (isEnglish) "Result" else "نتیجه نهایی"}</th></tr>")
    
    history.forEachIndexed { i, item ->
        htmlBuilder.append("<tr><td>${i + 1}</td><td class='expr'>${item.expression}</td><td class='res'>${item.result}</td></tr>")
    }
    
    htmlBuilder.append("</table>")
    htmlBuilder.append("<div class='footer'>${if (isEnglish) "Thank you for using our Smart Android Calculator application." else "با تشکر از انتخاب ماشین‌حساب هوشمند پیشرفته اندروید."}</div>")
    htmlBuilder.append("</body></html>")
    
    webView.webViewClient = object : android.webkit.WebViewClient() {
        override fun onPageFinished(view: android.webkit.WebView?, url: String?) {
            val printManager = context.getSystemService(android.content.Context.PRINT_SERVICE) as android.print.PrintManager
            val jobName = "${if (isEnglish) "Calculator_History" else "Karname_Mohasebat"}_Report"
            @Suppress("DEPRECATION")
            val printAdapter = webView.createPrintDocumentAdapter()
            printManager.print(jobName, printAdapter, android.print.PrintAttributes.Builder().build())
        }
    }
    webView.loadDataWithBaseURL(null, htmlBuilder.toString(), "text/html", "UTF-8", null)
}

fun shareHistoryAsTxt(context: android.content.Context, history: List<com.example.data.database.HistoryEntity>, isEnglish: Boolean) {
    val textBuilder = java.lang.StringBuilder()
    textBuilder.append(if (isEnglish) "=== SMART CALCULATOR HISTORY ===\n\n" else "=== تاریخچه محاسبات ماشین‌حساب پیشرفته ===\n\n")
    history.forEachIndexed { i, item ->
        textBuilder.append("${i + 1}) ${item.expression} = ${item.result}\n")
    }
    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_TEXT, textBuilder.toString())
        putExtra(android.content.Intent.EXTRA_SUBJECT, if (isEnglish) "Calculation Logs" else "گزارش محاسبات")
    }
    context.startActivity(android.content.Intent.createChooser(intent, if (isEnglish) "Share Logs" else "اشتراک‌گذاری گزارش"))
}

// ==========================================
// SUB-TOOLS COMPOSABLES
// ==========================================

@Composable
fun AgeCalculatorSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val isEnglish by viewModel.isEnglish.collectAsStateWithLifecycle()
    var yearInput by remember { mutableStateOf("1995") }
    var monthInput by remember { mutableStateOf("6") }
    var dayInput by remember { mutableStateOf("15") }
    var isSolar by remember { mutableStateOf(false) }

    var resultText by remember { mutableStateOf("") }
    var detailText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isEnglish) "Select birth details:" else "مشخصات تولد خود را وارد کنید:",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // Calendar Type Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { playClickSound(); isSolar = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isSolar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (!isSolar) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isEnglish) "Gregorian" else "میلادی")
                    }
                    Button(
                        onClick = { playClickSound(); isSolar = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSolar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isSolar) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isEnglish) "Solar Hijri" else "شمسی")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = yearInput,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) yearInput = it },
                        label = { Text(if (isEnglish) "Year" else "سال") },
                        modifier = Modifier.weight(1.2f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = monthInput,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) monthInput = it },
                        label = { Text(if (isEnglish) "Month" else "ماه") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = dayInput,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) dayInput = it },
                        label = { Text(if (isEnglish) "Day" else "روز") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }

                Button(
                    onClick = {
                        playClickSound()
                        val y = yearInput.toIntOrNull() ?: 1995
                        val m = monthInput.toIntOrNull() ?: 1
                        val d = dayInput.toIntOrNull() ?: 1

                        if (isSolar) {
                            val curYear = 1405
                            val curMonth = 3
                            val curDay = 19
                            var ageY = curYear - y
                            var ageM = curMonth - m
                            var ageD = curDay - d

                            if (ageD < 0) {
                                ageM -= 1
                                ageD += 30
                            }
                            if (ageM < 0) {
                                ageY -= 1
                                ageM += 12
                            }
                            if (ageY < 0) {
                                resultText = if (isEnglish) "Invalid Birth Date!" else "تاریخ تولد نامعتبر است!"
                                detailText = ""
                            } else {
                                resultText = if (isEnglish) {
                                    "Your Age: $ageY Years, $ageM Months, $ageD Days"
                                } else {
                                    "سن شما: $ageY سال و $ageM ماه و $ageD روز"
                                }
                                val totalDays = ageY * 365 + ageM * 30 + ageD
                                detailText = if (isEnglish) {
                                    "Total days lived: $totalDays days\nEstimated total hours: ${totalDays * 24L} hours\nZodiac sign: Leo 🦁"
                                } else {
                                    "مجموع روزهای زندگی: $totalDays روز\nمجموع ساعت‌های تقریبی: ${totalDays * 24L} ساعت\nبرج فلکی متولد شده: اسد (شیر) 🦁"
                                }
                            }
                        } else {
                            val curY = 2026
                            val curM = 6
                            val curD = 9

                            var ageY = curY - y
                            var ageM = curM - m
                            var ageD = curD - d

                            if (ageD < 0) {
                                ageM -= 1
                                ageD += 30
                            }
                            if (ageM < 0) {
                                ageY -= 1
                                ageM += 12
                            }

                            if (ageY < 0) {
                                resultText = if (isEnglish) "Invalid Birth Date!" else "تاریخ تولد نامعتبر است!"
                                detailText = ""
                            } else {
                                resultText = if (isEnglish) {
                                    "Your Age: $ageY Years, $ageM Months, $ageD Days"
                                } else {
                                    "سن شما: $ageY سال و $ageM ماه و $ageD روز"
                                }
                                val totalDays = ageY * 365 + ageM * 30 + ageD
                                detailText = if (isEnglish) {
                                    "Total days lived: $totalDays days\nTotal hours: ${totalDays * 24L} hours\nAstrological sign: Gemini ♊"
                                } else {
                                    "مجموع روزهای زندگی: $totalDays روز\nمجموع ساعت‌های تقریبی: ${totalDays * 24L} ساعت\nنشان صورت فلکی متولد شده: جوزا (دوپیکر) ♊"
                                }
                            }
                        }
                        viewModel.awardXp(15)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEnglish) "Calculate Age 📅" else "محاسبه سن 📅")
                }
            }
        }

        if (resultText.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                    Text(text = resultText, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    if (detailText.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = detailText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                    }
                }
            }
        }
    }
}

@Composable
fun DateIntervalSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val isEnglish by viewModel.isEnglish.collectAsStateWithLifecycle()
    var startYear by remember { mutableStateOf("2026") }
    var startMonth by remember { mutableStateOf("1") }
    var startDay by remember { mutableStateOf("1") }

    var endYear by remember { mutableStateOf("2026") }
    var endMonth by remember { mutableStateOf("12") }
    var endDay by remember { mutableStateOf("30") }

    var intervalResult by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isEnglish) "Calculate date intervals:" else "محاسبه فاصله بین دو تاریخ:",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(if (isEnglish) "Start Date:" else "تاریخ شروع:", fontSize = 11.sp, color = Color.Gray)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startYear,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) startYear = it },
                        label = { Text(if (isEnglish) "Year" else "سال") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = startMonth,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) startMonth = it },
                        label = { Text(if (isEnglish) "Month" else "ماه") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = startDay,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) startDay = it },
                        label = { Text(if (isEnglish) "Day" else "روز") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }

                Text(if (isEnglish) "End Date:" else "تاریخ پایان:", fontSize = 11.sp, color = Color.Gray)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = endYear,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) endYear = it },
                        label = { Text(if (isEnglish) "Year" else "سال") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = endMonth,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) endMonth = it },
                        label = { Text(if (isEnglish) "Month" else "ماه") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = endDay,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) endDay = it },
                        label = { Text(if (isEnglish) "Day" else "روز") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }

                Button(
                    onClick = {
                        playClickSound()
                        val sy = startYear.toIntOrNull() ?: 2026
                        val sm = startMonth.toIntOrNull() ?: 1
                        val sd = startDay.toIntOrNull() ?: 1

                        val ey = endYear.toIntOrNull() ?: 2026
                        val em = endMonth.toIntOrNull() ?: 12
                        val ed = endDay.toIntOrNull() ?: 30

                        val startTotalDays = sy * 365 + sm * 30 + sd
                        val endTotalDays = ey * 365 + em * 30 + ed
                        val diffDays = java.lang.Math.abs(endTotalDays - startTotalDays)

                        val diffY = diffDays / 365
                        val diffM = (diffDays % 365) / 30
                        val diffD = (diffDays % 365) % 30

                        intervalResult = if (isEnglish) {
                            "Difference:\n• $diffDays total days\n• About $diffY Year(s), $diffM Month(s), $diffD Day(s)\n• Approx ${(diffDays / 7)} Week(s) & ${diffDays % 7} Day(s)"
                        } else {
                            "اختلاف دو تاریخ:\n• $diffDays روز کل\n• معادل $diffY سال، $diffM ماه، و $diffD روز\n• حدود ${(diffDays / 7)} هفته و ${diffDays % 7} روز"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEnglish) "Calculate Distance 📆" else "محاسبه فاصله زمانی 📆")
                }
            }
        }

        if (intervalResult.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                    Text(text = intervalResult, fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
}

@Composable
fun MotionVelocitySection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val isEnglish by viewModel.isEnglish.collectAsStateWithLifecycle()
    var speed by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("") }
    var distance by remember { mutableStateOf("") }
    var explanationText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isEnglish) "Speed, time & distance solver:" else "سرعت، مسافت و زمان:",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isEnglish) "Fill exactly 2 fields to calculate the 3rd key value." else "دو مقدار را وارد کرده تا مقدار سوم محاسباتی به صورت خودکار به دست آید.",
                    fontSize = 11.sp,
                    color = Color.Gray
                )

                OutlinedTextField(
                    value = speed,
                    onValueChange = { speed = it },
                    label = { Text(if (isEnglish) "Speed (V) - km/h" else "سرعت (V) - کیلومتر در ساعت") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it },
                    label = { Text(if (isEnglish) "Time (T) - Hours" else "زمان (T) - ساعت") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = distance,
                    onValueChange = { distance = it },
                    label = { Text(if (isEnglish) "Distance (D) - km" else "مسافت (D) - کیلومتر") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        playClickSound()
                        val v = speed.toDoubleOrNull()
                        val t = duration.toDoubleOrNull()
                        val d = distance.toDoubleOrNull()

                        when {
                            v != null && t != null -> {
                                val resultDist = v * t
                                distance = String.format("%.2f", resultDist)
                                explanationText = if (isEnglish) {
                                    "Formula: Distance = Speed × Time\n• Distance = $v km/h × $t hours = $distance km"
                                } else {
                                    "فرمول: مسافت = سرعت × زمان\n• مسافت = $v × $t = $distance کیلومتر"
                                }
                            }
                            d != null && t != null -> {
                                if (t > 0) {
                                    val resultSpeed = d / t
                                    speed = String.format("%.2f", resultSpeed)
                                    explanationText = if (isEnglish) {
                                        "Formula: Speed = Distance ÷ Time\n• Speed = $d km ÷ $t hours = $speed km/h"
                                    } else {
                                        "فرمول: سرعت = مسافت ÷ زمان\n• سرعت = $d ÷ $t = $speed کیلومتر بر ساعت"
                                    }
                                } else {
                                    explanationText = if (isEnglish) "Time must be greater than zero!" else "زمان باید بیشتر از صفر باشد!"
                                }
                            }
                            d != null && v != null -> {
                                if (v > 0) {
                                    val resultTime = d / v
                                    duration = String.format("%.2f", resultTime)
                                    explanationText = if (isEnglish) {
                                        "Formula: Time = Distance ÷ Speed\n• Time = $d km ÷ $v km/h = $duration hours"
                                    } else {
                                        "فرمول: زمان = مسافت ÷ سرعت\n• زمان = $d ÷ $v = $duration ساعت"
                                    }
                                } else {
                                    explanationText = if (isEnglish) "Speed must be greater than zero!" else "سرعت باید بیشتر از صفر باشد!"
                                }
                            }
                            else -> {
                                explanationText = if (isEnglish) "Error: Enter exactly 2 parameters!" else "بروز تداخل: لطفا دقیقا دو فیلد از سه فیلد بالا را پر کنید"
                             }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEnglish) "Solve Motion Formula" else "محاسبه فیزیک حرکت ⏱️")
                }
            }
        }

        if (explanationText.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                    Text(text = explanationText, fontSize = 12.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
}

@Composable
fun PeriodicTableSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val isEnglish by viewModel.isEnglish.collectAsStateWithLifecycle()
    val elements = listOf(
        Triple("H", "Hydrogen", "هیدروژن"),
        Triple("He", "Helium", "هلیوم"),
        Triple("Li", "Lithium", "لیتیوم"),
        Triple("Be", "Beryllium", "بریلیوم"),
        Triple("B", "Boron", "بور"),
        Triple("C", "Carbon", "کربن"),
        Triple("N", "Nitrogen", "نیتروژن"),
        Triple("O", "Oxygen", "اکسیژن"),
        Triple("F", "Fluorine", "فلوئور"),
        Triple("Ne", "Neon", "نئون"),
        Triple("Na", "Sodium", "سدیم"),
        Triple("Mg", "Magnesium", "منیزیم"),
        Triple("Al", "Aluminum", "آلومینیوم"),
        Triple("Si", "Silicon", "سیلیسیم"),
        Triple("P", "Phosphorus", "فسفر"),
        Triple("S", "Sulfur", "گوگرد"),
        Triple("Cl", "Chlorine", "کلر"),
        Triple("Ar", "Argon", "آرگون"),
        Triple("K", "Potassium", "پتاسیم"),
        Triple("Ca", "Calcium", "کلسیم"),
        Triple("Fe", "Iron", "آهن"),
        Triple("Cu", "Copper", "مس"),
        Triple("Au", "Gold", "طلا"),
        Triple("Pt", "Platinum", "پلاتین"),
        Triple("U", "Uranium", "اورانیوم")
    )
    val detailsMap = mapOf(
        "H" to Triple(1, "1.008", if (isEnglish) "Gas, most abundant in space." else "سبک‌ترین عنصر جهان، بخش اعظمی از خورشید و کهکشان"),
        "He" to Triple(2, "4.0026", if (isEnglish) "Noble gas, non-reactive, balloon gas." else "دومین عنصر سبک، بی‌اثر در واکنش، استفاده در غواصی"),
        "Li" to Triple(3, "6.94", if (isEnglish) "Alkali metal, used in high capacity batteries." else "فلز قلیایی سبک، پرکاربرد در باتری‌های شارژ مجدد موبایل"),
        "Be" to Triple(4, "9.0122", if (isEnglish) "Alkaline earth metal, used in spacecraft minerals." else "فلز مستحکم و سبک، کاربرد در شیشه‌های اشعه ایکس"),
        "B" to Triple(5, "10.81", if (isEnglish) "Metalloid, used in borosilicate glassware." else "عنصر شیشه‌ساز، به کارگیری در ساخت عینک‌های آزمایشگاهی"),
        "C" to Triple(6, "12.011", if (isEnglish) "Non-metal, base of organic life & diamonds." else "پایه حیات زیستی زمین، عنصر زغال سنگ، الماس و گرافیت مداد"),
        "N" to Triple(7, "14.007", if (isEnglish) "Gas, forms 78% of Earth's modern atmosphere." else "گاز تشکیل‌دهنده ۷۸ درصد جو زمین، به شکل مایع ضدعفونی می‌کند"),
        "O" to Triple(8, "15.999", if (isEnglish) "Oxidizer, supporting animal respiration." else "عنصر اکسیژن، حامی تنفس آبزیان و پستانداران برای انرژی جسمی"),
        "F" to Triple(9, "18.998", if (isEnglish) "Toxic Halogen, active component of toothpaste." else "فعال‌ترین نافلز واکنش‌پذیر، از اجزای باکتری‌زدای خمیر دندان"),
        "Ne" to Triple(10, "20.180", if (isEnglish) "Illuminating gas, glow lamps inside urban signs." else "گاز کم‌یاب، تولیدکننده نورهای نارنجی دکوراتیو شهری"),
        "Na" to Triple(11, "22.990", if (isEnglish) "Highly reactive soft metal, table salt basis." else "فلز نرم قلیایی، به شدت واکنش‌پذیر با آب، عنصر نمک خوراکی"),
        "Mg" to Triple(12, "24.305", if (isEnglish) "Light structural alloy, sparks white fireworks." else "سبک‌ترین فلز مهندسی، مشتعل دوز رنگ متمایل به سفید شدید"),
        "Al" to Triple(13, "26.982", if (isEnglish) "Lightweight rustproof metal, cans and foil." else "فلز پرکاربرد سبک ضدزنگ، استفاده در قوطی نوشابه و هواپیماسازی"),
        "Si" to Triple(14, "28.085", if (isEnglish) "Semiconductor, foundation of technology chips." else "عنصر نیمه‌هادی کلیدی، پایه و مغز متفکر تراشه‌های سیلیکون"),
        "P" to Triple(15, "30.974", if (isEnglish) "Glow-in-dark mineral, match head starter." else "مهم در سوخت و ساز انرژی بدن، پایه گوگرد سر چوب کبریت سرخ"),
        "S" to Triple(16, "32.06", if (isEnglish) "Yellow mineral, key to sulfurous acid fuel." else "عنصر زردرنگ بدبو، استخراج شده در مخازن آتش‌نشانی طبیعی"),
        "Cl" to Triple(17, "35.45", if (isEnglish) "Heavy green gas, pool cleaner purification." else "نافلز گندزدای آب ضدعفونی استخر و لوله آب ساختمانی"),
        "Ar" to Triple(18, "39.948", if (isEnglish) "Arrested gas inside transparent light bulbs." else "گاز نجیب سوم، حفاظت کننده رشته‌های داغ چراغ‌های قدیمی"),
        "K" to Triple(19, "39.098", if (isEnglish) "Alkali metal, heart muscle trigger in bananas." else "عنصر فوق واکنش‌پذیر، تنظیم ضربان قلب حیاتی در موز"),
        "Ca" to Triple(20, "40.078", if (isEnglish) "Skeletal building block, basis of dairy milk." else "ترکیب قدرتمند کلسیم سازنده استخوان شیر پستانداران و سنگ گچ"),
        "Fe" to Triple(21, "55.845", if (isEnglish) "Magnetic heavy metal, structural steel frame." else "عنصر اصلی گدازه‌های زمین، پایه فولاد مهندسی عمران آهنی"),
        "Cu" to Triple(22, "63.546", if (isEnglish) "Superior electrical conductor wire alloy." else "هادی بی‌نظیر ارزان مس، پایه تمام سیم‌کشی‌های برق خانه و موبایل"),
        "Au" to Triple(79, "196.97", if (isEnglish) "Noble highly ductile precious rust-free metal." else "فلز گرانبهای باستانی طلا، رسانای خاص و گارانتی متمایز ضدزنگ"),
        "Pt" to Triple(78, "195.08", if (isEnglish) "Precious white catalyst metal, jewelry alloy." else "عنصر سفید لوکس پلاتین، مهد مقاومت‌های استثنایی خوردگی شیمیایی"),
        "U" to Triple(92, "238.03", if (isEnglish) "Radioactive heavy metal powering atomic fission." else "سنگین‌ترین فلز طبیعی هسته‌ای اورانیوم، مولد چرخه برق اتمی")
    )

    var currentSelectedCode by remember { mutableStateOf("H") }
    val selData = detailsMap[currentSelectedCode] ?: Triple(1, "1.0", "H")
    val selectedElementInfo = elements.firstOrNull { it.first == currentSelectedCode } ?: Triple("H", "Hydrogen", "هیدروژن")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                Text(
                    text = "${selectedElementInfo.first} - ${if (isEnglish) selectedElementInfo.second else selectedElementInfo.third}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = if (isEnglish) "Atomic Number: ${selData.first}" else "عدد اتمی: ${selData.first}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(text = if (isEnglish) "Atomic Weight: ${selData.second}" else "جرم اتمی: ${selData.second}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = selData.third,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
        }

        Text(
            text = if (isEnglish) "Chemical Periodic Elements Grid:" else "شبکه عناصر شیمیایی تناوبی:",
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(elements.size) { index ->
                val item = elements[index]
                val isSelected = item.first == currentSelectedCode
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(55.dp)
                        .clickable {
                            playClickSound()
                            currentSelectedCode = item.first
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = item.first,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AsciiUnicodeSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val isEnglish by viewModel.isEnglish.collectAsStateWithLifecycle()
    var inputText by remember { mutableStateOf("Math") }
    var inputCode by remember { mutableStateOf("65") }
    var codeToCharResult by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isEnglish) "Text to ASCII / Unicode Converter:" else "تبدیل متن به کد کاراکتر (ASCII / Unicode):",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = { Text(if (isEnglish) "Enter text" else "متن دلخواه را وارد کنید") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (inputText.isNotEmpty()) {
                    Text(
                        text = if (isEnglish) "Mapped codes:" else "ترجمه نویسه‌ها به کدهای متناظر:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    inputText.forEach { char ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "‘$char’", fontWeight = FontWeight.Bold)
                            Text(text = "Dec: ${char.code}")
                            Text(text = "Hex: 0x${Integer.toHexString(char.code).uppercase()}")
                        }
                    }
                }
            }
        }

        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isEnglish) "Code to Character Decoder:" else "رمزگشایی کد به کاراکتر عددی:",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = inputCode,
                    onValueChange = { if (it.all { ch -> ch.isDigit() }) inputCode = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text(if (isEnglish) "Decimal code (e.g. 65)" else "کد ده‌دهی نویسه (مانند ۶۵)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        playClickSound()
                        val code = inputCode.toIntOrNull()
                        codeToCharResult = if (code != null) {
                            try {
                                val ch = code.toChar()
                                if (isEnglish) "Character: '$ch'" else "کاراکتر متناظر: ‘$ch’"
                            } catch (e: Exception) {
                                if (isEnglish) "Err: Out of limit!" else "خطا: خارج از محدوده"
                            }
                        } else {
                            if (isEnglish) "Invalid code input!" else "کد عددی نامعتبر است!"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEnglish) "Decode Character" else "تبدیل و نمایش نویسه 📡")
                }

                if (codeToCharResult.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = codeToCharResult, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
    }
}

@Composable
fun PasswordMakerSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val isEnglish by viewModel.isEnglish.collectAsStateWithLifecycle()
    var length by remember { mutableStateOf(12f) }
    var useUpper by remember { mutableStateOf(true) }
    var useLower by remember { mutableStateOf(true) }
    var useNumber by remember { mutableStateOf(true) }
    var useSymbol by remember { mutableStateOf(true) }

    var generatedPassword by remember { mutableStateOf("") }
    var strengthText by remember { mutableStateOf("") }
    var strengthColor by remember { mutableStateOf(Color.Gray) }

    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isEnglish) "Secure Password Customizations:" else "محدودیت‌های رمز عبور تصادفی:",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(if (isEnglish) "Length: ${length.toInt()}" else "طول پسورد: ${length.toInt()} حرف")
                Slider(
                    value = length,
                    onValueChange = { length = it },
                    valueRange = 6f..32f,
                    steps = 26
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isEnglish) "Capital Letters (A-Z)" else "شامل حروف بزرگ (A-Z)")
                    Switch(checked = useUpper, onCheckedChange = { useUpper = it })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isEnglish) "Small Letters (a-z)" else "شامل حروف کوچک (a-z)")
                    Switch(checked = useLower, onCheckedChange = { useLower = it })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isEnglish) "Digits (0-9)" else "شامل ارقام عددی (0-9)")
                    Switch(checked = useNumber, onCheckedChange = { useNumber = it })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isEnglish) "Special Symbols (!@#$)" else "شامل نشانه‌های خاص (!@#$)")
                    Switch(checked = useSymbol, onCheckedChange = { useSymbol = it })
                }

                Button(
                    onClick = {
                        playClickSound()
                        val chars = java.lang.StringBuilder()
                        if (useUpper) chars.append("ABCDEFGHIJKLMNOPQRSTUVWXYZ")
                        if (useLower) chars.append("abcdefghijklmnopqrstuvwxyz")
                        if (useNumber) chars.append("0123456789")
                        if (useSymbol) chars.append("!@#$%^&*()_+-=[]{}|;:,.<>?")

                        if (chars.isEmpty()) {
                            generatedPassword = ""
                            strengthText = if (isEnglish) "Please select options!" else "حداقل یک گزینه را تیک بزنید!"
                            strengthColor = Color.Red
                        } else {
                            val r = java.util.Random()
                            val pw = java.lang.StringBuilder()
                            val len = length.toInt()
                            for (i in 0 until len) {
                                pw.append(chars[r.nextInt(chars.length)])
                            }
                            generatedPassword = pw.toString()

                            var activeTypes = 0
                            if (useUpper) activeTypes++
                            if (useLower) activeTypes++
                            if (useNumber) activeTypes++
                            if (useSymbol) activeTypes++

                            when {
                                len < 8 || activeTypes <= 1 -> {
                                    strengthText = if (isEnglish) "Weak Speed-Crack 🔴" else "بسیار سست و سـرکوب‌شدنی 🔴"
                                    strengthColor = Color.Red
                                }
                                len < 12 || activeTypes <= 2 -> {
                                    strengthText = if (isEnglish) "Moderate Security 🟡" else "امنیت میان‌رده 🟡"
                                    strengthColor = Color(0xFFFF9800)
                                }
                                else -> {
                                    strengthText = if (isEnglish) "Highly Protected 🟢" else "مستحکم در برابر فاش شدن 🟢"
                                    strengthColor = Color(0xFF4CAF50)
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEnglish) "Generate Random Password" else "تولید کلمـه عبور تصادفی")
                }
            }
        }

        if (generatedPassword.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = if (isEnglish) "Your Secure Password:" else "رمز تولید شـده امن شما:", fontSize = 11.sp, color = Color.Gray)
                    Text(
                        text = generatedPassword,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = strengthText, color = strengthColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)

                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            playClickSound()
                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(generatedPassword))
                            android.widget.Toast.makeText(context, if (isEnglish) "Copied to clipboard!" else "رمز عبور با موفقیت کپی گردید", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(if (isEnglish) "Copy Password Key" else "کپی برداری رمز عبور")
                    }
                }
            }
        }
    }
}

@Composable
fun DiceCoinSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val isEnglish by viewModel.isEnglish.collectAsStateWithLifecycle()
    var diceCount by remember { mutableStateOf(1) }
    var diceResults by remember { mutableStateOf(listOf(1)) }
    var isRolling by remember { mutableStateOf(false) }

    var coinResult by remember { mutableStateOf("") }
    var coinHistory by remember { mutableStateOf(listOf<String>()) }
    var isFlipping by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isEnglish) "Dice Simulator 🎲" else "شبیه‌ساز تاس 🎲",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isEnglish) "Number of dice:" else "تعداد تاس ها:")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3).forEach { count ->
                            Card(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable { playClickSound(); diceCount = count },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (diceCount == count) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(text = count.toString(), fontWeight = FontWeight.Bold, color = if (diceCount == count) Color.White else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        scope.launch {
                            isRolling = true
                            playClickSound()
                            val r = java.util.Random()
                            for (step in 1..6) {
                                diceResults = List(diceCount) { r.nextInt(6) + 1 }
                                kotlinx.coroutines.delay(80)
                            }
                            isRolling = false
                            viewModel.awardXp(5)
                        }
                    },
                    enabled = !isRolling,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isRolling) (if (isEnglish) "Rolling..." else "درحال چرخش...") else (if (isEnglish) "Roll Dice" else "پرتاب کردن تاس 🎲"))
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    diceResults.forEach { face ->
                        val textFace = when (face) {
                            1 -> "⚀"
                            2 -> "⚁"
                            3 -> "⚂"
                            4 -> "⚃"
                            5 -> "⚄"
                            else -> "⚅"
                        }
                        Text(
                            text = textFace,
                            fontSize = 62.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }

        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isEnglish) "Coin Flip Simulator 🪙" else "شبیه‌ساز پرتـاب سکه 🪙",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Button(
                    onClick = {
                        scope.launch {
                            isFlipping = true
                            playClickSound()
                            val r = java.util.Random()
                            for (step in 1..6) {
                                coinResult = if (r.nextBoolean()) "Heads" else "Tails"
                                kotlinx.coroutines.delay(80)
                            }
                            isFlipping = false
                            val localRes = if (coinResult == "Heads") (if (isEnglish) "Heads (🦁)" else "شیر (🦁)") else (if (isEnglish) "Tails (🎗️)" else "خط (🎗️)")
                            coinHistory = (listOf(localRes) + coinHistory).take(6)
                            viewModel.awardXp(5)
                        }
                    },
                    enabled = !isFlipping,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isFlipping) (if (isEnglish) "Flipping..." else "چرخش سکه...") else (if (isEnglish) "Flip Coin" else "پرتاب کردن سکه 🪙"))
                }

                if (coinResult.isNotEmpty()) {
                    val displayStr = if (coinResult == "Heads") (if (isEnglish) "HEADS 🦁" else "شیر 🦁") else (if (isEnglish) "TAILS 🎗️" else "خط 🎗️")
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = displayStr, fontWeight = FontWeight.Black, fontSize = 24.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }

                if (coinHistory.isNotEmpty()) {
                    Text(if (isEnglish) "History (Last 6 flips):" else "سوابق اخیر شیر و خط:", fontSize = 11.sp, color = Color.Gray)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        coinHistory.forEach { entry ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(entry, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConstructionSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val isEnglish by viewModel.isEnglish.collectAsStateWithLifecycle()
    var wallLength by remember { mutableStateOf("10") }
    var wallHeight by remember { mutableStateOf("3") }
    var resultBricks by remember { mutableStateOf("") }

    var slabLength by remember { mutableStateOf("5") }
    var slabWidth by remember { mutableStateOf("4") }
    var slabThickness by remember { mutableStateOf("0.15") }
    var resultConcrete by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isEnglish) "Brick Wall Estimation 🧱" else "برآورد آجر چینی دیوار 🧱",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = wallLength,
                    onValueChange = { wallLength = it },
                    label = { Text(if (isEnglish) "Wall Length (meters)" else "طول کل دیوار (متر)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = wallHeight,
                    onValueChange = { wallHeight = it },
                    label = { Text(if (isEnglish) "Wall Height (meters)" else "ارتفاع دیوار (متر)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        playClickSound()
                        val l = wallLength.toDoubleOrNull() ?: 10.0
                        val h = wallHeight.toDoubleOrNull() ?: 3.0
                        val rawArea = l * h
                        val brickCount = (rawArea * 85).toInt()
                        resultBricks = if (isEnglish) {
                            "Calculated wall area: $rawArea sq. meters\n• Estimated standard bricks: ~$brickCount brick(s)\n• Recommended mortar volume: ~${(rawArea * 0.02)} m³"
                        } else {
                            "مساحت تقریبی دیوار: $rawArea متر مربع\n• تعداد آجر استاندارد مورد نیاز: ~ $brickCount قالب\n• ملات لازم حدودی: ~ ${(rawArea * 0.02)} متر مکعب"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEnglish) "Estimate Bricks" else "تخمین تعداد آجر 🧱")
                }

                if (resultBricks.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(12.dp)
                    ) {
                        Text(text = resultBricks, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }

        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isEnglish) "Concrete Slab Volume Calculator 🏗️" else "محاسبه بتن‌ریزی سـازه 🏗️",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = slabLength,
                    onValueChange = { slabLength = it },
                    label = { Text(if (isEnglish) "Slab Length (meters)" else "طول بتن ریزی (متر)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = slabWidth,
                    onValueChange = { slabWidth = it },
                    label = { Text(if (isEnglish) "Slab Width (meters)" else "عرض بتن ریزی (متر)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = slabThickness,
                    onValueChange = { slabThickness = it },
                    label = { Text(if (isEnglish) "Thickness / Depth (meters)" else "ضخامت لایه بتن (متر)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        playClickSound()
                        val l = slabLength.toDoubleOrNull() ?: 5.0
                        val w = slabWidth.toDoubleOrNull() ?: 4.0
                        val t = slabThickness.toDoubleOrNull() ?: 0.15
                        val vol = l * w * t
                        val cementBags = (vol * 7).toInt()
                        resultConcrete = if (isEnglish) {
                            "Total volume needed: ${String.format("%.2f", vol)} cu. meters\n• Estimate Cement: $cementBags bag(s) (50kg)\n• Estimate Sand: ${String.format("%.2f", vol * 0.45)} m³\n• Estimate Gravel: ${String.format("%.2f", vol * 0.8)} m³"
                        } else {
                            "حجم کل بتن لازم: ${String.format("%.2f", vol)} متر مکعب\n• کیسه سیمان تقریبی (۵۰ ک‌گ): $cementBags کیسه\n• ماسه حدودی: ${String.format("%.2f", vol * 0.45)} متر مکعب\n• شن فرآوری شده: ${String.format("%.2f", vol * 0.8)} متر مکعب"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEnglish) "Estimate Concrete Materials" else "محاسبه بتن و تخمین سیمان")
                }

                if (resultConcrete.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(12.dp)
                    ) {
                        Text(text = resultConcrete, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
    }
}

@Composable
fun ElectricityCostSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val isEnglish by viewModel.isEnglish.collectAsStateWithLifecycle()
    var wattage by remember { mutableStateOf("1500") }
    var dailyHours by remember { mutableStateOf("4") }
    var pricePerKwh by remember { mutableStateOf("500") }

    var resultCost by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isEnglish) "Appliance Electricity Cost Estimator ⚡" else "سنجش مصرف برق لوازم خانگی ⚡",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = wattage,
                    onValueChange = { wattage = it },
                    label = { Text(if (isEnglish) "Power Rating (Watts)" else "توان وسیله برقی (وات)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = dailyHours,
                    onValueChange = { dailyHours = it },
                    label = { Text(if (isEnglish) "Hours used per day" else "زمان تقریبی استفاده روزانه (ساعت)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = pricePerKwh,
                    onValueChange = { pricePerKwh = it },
                    label = { Text(if (isEnglish) "Cost per kWh" else "تعرفه هر کیلووات ساعت") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        playClickSound()
                        val w = wattage.toDoubleOrNull() ?: 0.0
                        val h = dailyHours.toDoubleOrNull() ?: 0.0
                        val rate = pricePerKwh.toDoubleOrNull() ?: 0.0

                        val dailyKwh = (w * h) / 1000.0
                        val dailyCost = dailyKwh * rate
                        val monthlyCost = dailyCost * 30
                        val yearlyCost = dailyCost * 365
                        val dailyCarbon = dailyKwh * 0.4
                        
                        resultCost = if (isEnglish) {
                            "Analysis Outcomes:\n" +
                            "• Daily Consumption: ${String.format("%.2f", dailyKwh)} kWh\n" +
                            "• Daily Cost: ${String.format("%.1f", dailyCost)} units\n" +
                            "• Monthly Estimate: ${String.format("%.1f", monthlyCost)} units\n" +
                            "• Yearly Estimate: ${String.format("%.1f", yearlyCost)} units\n" +
                            "• Daily CO2 Carbon: ${String.format("%.2f", dailyCarbon)} kg"
                        } else {
                            "خروجی ارزیابی فاکتور:\n" +
                            "• مصرف برق کل در روز: ${String.format("%.2f", dailyKwh)} کیلووات ساعت\n" +
                            "• هزینه حدودی روزانه: ${String.format("%.1f", dailyCost)} واحد پول\n" +
                            "• هزینه ماهانه (۳۰ روز): ${String.format("%.1f", monthlyCost)} واحد پول\n" +
                            "• هزینه کارکرد سالانه: ${String.format("%.1f", yearlyCost)} واحد پول\n" +
                            "• تولید روزانه دی‌اکسید کربن: ${String.format("%.2f", dailyCarbon)} کیلوگرم"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEnglish) "Calculate Power Cost" else "برآورد مصرف برق و هزینه ⚡")
                }

                if (resultCost.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(12.dp)
                    ) {
                        Text(text = resultCost, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
    }
}

@Composable
fun CarFuelSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val isEnglish by viewModel.isEnglish.collectAsStateWithLifecycle()
    var distanceTraveled by remember { mutableStateOf("350") }
    var fuelConsumed by remember { mutableStateOf("28") }
    var fuelPricePerLiter by remember { mutableStateOf("3000") }

    var resultFuel by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isEnglish) "Car Fuel Efficiency Tracker 🚗" else "محاسبه هزینه و مصرف سوخت خودرو 🚗",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = distanceTraveled,
                    onValueChange = { distanceTraveled = it },
                    label = { Text(if (isEnglish) "Distance Traveled (km)" else "مسافت پیموده شده (کیلومتر)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = fuelConsumed,
                    onValueChange = { fuelConsumed = it },
                    label = { Text(if (isEnglish) "Fuel Consumed (Liters)" else "بنزین سوخته شده (لیتر)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = fuelPricePerLiter,
                    onValueChange = { fuelPricePerLiter = it },
                    label = { Text(if (isEnglish) "Price per Liter" else "قیمت هر لیتر بنزین") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        playClickSound()
                        val d = distanceTraveled.toDoubleOrNull() ?: 0.0
                        val f = fuelConsumed.toDoubleOrNull() ?: 0.0
                        val price = fuelPricePerLiter.toDoubleOrNull() ?: 0.0

                        if (d > 0) {
                            val litersPer100 = (f / d) * 100.0
                            val costPerKm = (f * price) / d
                            val totalTripCost = f * price
                            val kmPerLiter = d / f

                            resultFuel = if (isEnglish) {
                                "Fuel Analysis Result:\n" +
                                "• Average Consumption: ${String.format("%.2f", litersPer100)} L/100km\n" +
                                "• Fuel Economy: ${String.format("%.2f", kmPerLiter)} km/L\n" +
                                "• Cost per km: ${String.format("%.1f", costPerKm)} units\n" +
                                "• Total Fuel Price paid: ${String.format("%.1f", totalTripCost)} units"
                            } else {
                                "فاکتور مصرف بنزین خودرو:\n" +
                                "• میانگین مصرف بنزین: ${String.format("%.2f", litersPer100)} لیتر در هر صد مایل\n" +
                                "• بازده مسافت: ${String.format("%.2f", kmPerLiter)} کیلومتر به ازای هر لیتر\n" +
                                "• متوسط سوخت سوزانده شده در هر کیلومتر: ${String.format("%.1f", costPerKm)} واحد\n" +
                                "• هزینه کل سوخت مسیر پیموده شده: ${String.format("%.1f", totalTripCost)} واحد"
                            }
                        } else {
                            resultFuel = if (isEnglish) "Please enter distance!" else "لطفا مسافت معتبر پیموده شده را برحسب کیلومتر وارد نمایید"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEnglish) "Analyze Fuel Efficiency" else "محاسبه مصرف بنزین و هزینه مسیر 🚗")
                }

                if (resultFuel.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(12.dp)
                    ) {
                        Text(text = resultFuel, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
    }
}

@Composable
fun SudokuSolverSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val isEnglish by viewModel.isEnglish.collectAsStateWithLifecycle()
    val board = remember { mutableStateListOf<MutableList<String>>() }
    if (board.isEmpty()) {
        for (i in 0 until 9) {
            board.add(mutableStateListOf("", "", "", "", "", "", "", "", ""))
        }
    }

    var solverMessage by remember { mutableStateOf("") }

    fun isValid(grid: Array<IntArray>, row: Int, col: Int, num: Int): Boolean {
        for (x in 0..8) {
            if (grid[row][x] == num || grid[x][col] == num) return false
        }
        val startRow = row - row % 3
        val startCol = col - col % 3
        for (i in 0..2) {
            for (j in 0..2) {
                if (grid[i + startRow][j + startCol] == num) return false
            }
        }
        return true
    }

    fun solveSudokuBacktrack(grid: Array<IntArray>): Boolean {
        var row = -1
        var col = -1
        var isEmpty = true
        for (i in 0..8) {
            for (j in 0..8) {
                if (grid[i][j] == 0) {
                    row = i
                    col = j
                    isEmpty = false
                    break
                }
            }
            if (!isEmpty) break
        }
        if (isEmpty) return true

        for (num in 1..9) {
            if (isValid(grid, row, col, num)) {
                grid[row][col] = num
                if (solveSudokuBacktrack(grid)) return true
                grid[row][col] = 0
            }
        }
        return false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    playClickSound()
                    for (i in 0..8) {
                        for (j in 0..8) {
                            board[i][j] = ""
                        }
                    }
                    solverMessage = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)
            ) {
                Text(if (isEnglish) "Reset" else "ریست خانه ها", fontSize = 11.sp)
            }

            Button(
                onClick = {
                    playClickSound()
                    val sample = arrayOf(
                        arrayOf("5", "3", "", "", "7", "", "", "", ""),
                        arrayOf("6", "", "", "1", "9", "5", "", "", ""),
                        arrayOf("", "9", "8", "", "", "", "", "6", ""),
                        arrayOf("8", "", "", "", "6", "", "", "", "3"),
                        arrayOf("4", "", "", "8", "", "3", "", "", "1"),
                        arrayOf("7", "", "", "", "2", "", "", "", "6"),
                        arrayOf("", "6", "", "", "", "", "2", "8", ""),
                        arrayOf("", "", "", "4", "1", "9", "", "", "5"),
                        arrayOf("", "", "", "", "8", "", "", "7", "9")
                    )
                    for (i in 0..8) {
                        for (j in 0..8) {
                            board[i][j] = sample[i][j]
                        }
                    }
                    solverMessage = if (isEnglish) "Tricky sample loaded!" else "مورد آزمایشی لود گردید"
                }
            ) {
                Text(if (isEnglish) "Load Sample Board" else "مورد آزمایشی", fontSize = 11.sp)
            }
        }

        Card(
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column {
                for (r in 0..8) {
                    Row {
                        for (c in 0..8) {
                            val v = board[r][c]
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .border(
                                        width = 0.5.dp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                                    )
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.foundation.text.BasicTextField(
                                    value = v,
                                    onValueChange = { input ->
                                        if (input.isEmpty() || (input.length == 1 && input[0] in '1'..'9')) {
                                            board[r][c] = input
                                        }
                                    },
                                    textStyle = androidx.compose.ui.text.TextStyle(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        color = MaterialTheme.colorScheme.primary
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                playClickSound()
                val grid = Array(9) { IntArray(9) }
                for (i in 0..8) {
                    for (j in 0..8) {
                        grid[i][j] = board[i][j].toIntOrNull() ?: 0
                    }
                }

                var isInitiallyValid = true
                for (i in 0..8) {
                    for (j in 0..8) {
                        val originalNum = grid[i][j]
                        if (originalNum != 0) {
                            grid[i][j] = 0
                            if (!isValid(grid, i, j, originalNum)) {
                                isInitiallyValid = false
                            }
                            grid[i][j] = originalNum
                        }
                    }
                }

                if (!isInitiallyValid) {
                    solverMessage = if (isEnglish) "Conflict found in placed numbers!" else "تداخل در ورودی ها وجود دارد!"
                } else if (solveSudokuBacktrack(grid)) {
                    for (i in 0..8) {
                        for (j in 0..8) {
                            board[i][j] = grid[i][j].toString()
                        }
                    }
                    solverMessage = if (isEnglish) "Success! backtracked solver in 10ms" else "با موفقیت حل گردید 🎉"
                    viewModel.awardXp(35)
                } else {
                    solverMessage = if (isEnglish) "Sudoku configuration not solvable!" else "این ترکیب حل شدنی نیست!"
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isEnglish) "Solve Sudoku" else "حل خودکار سودوکو 🧠")
        }

        if (solverMessage.isNotEmpty()) {
            Text(text = solverMessage, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun TicTacToeSection(viewModel: CalculatorViewModel, playClickSound: () -> Unit) {
    val isEnglish by viewModel.isEnglish.collectAsStateWithLifecycle()
    var playAgainstAi by remember { mutableStateOf(true) }
    val board = remember { mutableStateListOf("", "", "", "", "", "", "", "", "") }
    var turn by remember { mutableStateOf("X") }
    var winner by remember { mutableStateOf("") }
    var winXPoints by remember { mutableStateOf(0) }
    var winOPoints by remember { mutableStateOf(0) }
    var draws by remember { mutableStateOf(0) }

    fun checkWin(): String {
        val lines = listOf(
            listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
            listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
            listOf(0, 4, 8), listOf(2, 4, 6)
        )
        for (line in lines) {
            if (board[line[0]].isNotEmpty() && board[line[0]] == board[line[1]] && board[line[0]] == board[line[2]]) {
                return board[line[0]]
            }
        }
        if (board.none { it.isEmpty() }) return "Draw"
        return ""
    }

    fun makeAiMove() {
        if (winner.isNotEmpty()) return
        val lines = listOf(
            listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
            listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
            listOf(0, 4, 8), listOf(2, 4, 6)
        )
        for (line in lines) {
            val vals = line.map { board[it] }
            if (vals.count { it == "O" } == 2 && vals.count { it == "" } == 1) {
                val indexToMove = line[vals.indexOf("")]
                board[indexToMove] = "O"
                return
            }
        }
         for (line in lines) {
            val vals = line.map { board[it] }
            if (vals.count { it == "X" } == 2 && vals.count { it == "" } == 1) {
                val indexToMove = line[vals.indexOf("")]
                board[indexToMove] = "O"
                return
            }
        }
        if (board[4].isEmpty()) {
            board[4] = "O"
            return
        }
        val emptyIndices = board.indices.filter { board[it].isEmpty() }
        if (emptyIndices.isNotEmpty()) {
            val chosen = emptyIndices[java.util.Random().nextInt(emptyIndices.size)]
            board[chosen] = "O"
        }
    }

    fun resetMatch() {
        for (i in board.indices) { board[i] = "" }
        winner = ""
        turn = "X"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { playClickSound(); playAgainstAi = true; resetMatch() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (playAgainstAi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (playAgainstAi) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isEnglish) "Robot AI 🤖" else "ربات هوش مصنوعی 🤖", fontSize = 11.sp)
            }
            Button(
                onClick = { playClickSound(); playAgainstAi = false; resetMatch() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (!playAgainstAi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (!playAgainstAi) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isEnglish) "vs Friend 👥" else "دو نفره با دوستان 👥", fontSize = 11.sp)
            }
        }

        Card {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (isEnglish) "Player X" else "بازیکن ضربدر", fontSize = 11.sp, color = Color.Gray)
                    Text("$winXPoints", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (isEnglish) "Draws" else "تساوی‌ها", fontSize = 11.sp, color = Color.Gray)
                    Text("$draws", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (playAgainstAi) (if (isEnglish) "AI Robot (O)" else "ربات دایره") else (if (isEnglish) "Player O" else "دایره (دوست)"),
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    Text("$winOPoints", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }

        val gameStatus = when {
            winner == "X" -> if (isEnglish) "Result: X Wins! 🎉" else "نتیجه: ضربدر برنده شد! 🎉"
            winner == "O" -> if (isEnglish) "Result: O Wins! 🎉" else "نتیجه: دایره برنده شد! 🎉"
            winner == "Draw" -> if (isEnglish) "Result: Tie! 🤝" else "نتیجه: مســاوی شد! 🤝"
            else -> if (isEnglish) "Turn: $turn" else "نوبت پرتاب: $turn"
        }
        Text(text = gameStatus, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)

        Card(
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column {
                for (r in 0..2) {
                    Row {
                        for (c in 0..2) {
                            val cellIndex = r * 3 + c
                            val cellVal = board[cellIndex]
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f))
                                    .clickable {
                                        if (cellVal.isEmpty() && winner.isEmpty()) {
                                            playClickSound()
                                            board[cellIndex] = turn
                                            val currentRes = checkWin()
                                            if (currentRes.isNotEmpty()) {
                                                winner = currentRes
                                                if (currentRes == "X") winXPoints++
                                                if (currentRes == "O") winOPoints++
                                                if (currentRes == "Draw") draws++
                                            } else {
                                                if (playAgainstAi) {
                                                    turn = "O"
                                                    makeAiMove()
                                                    val postAiRes = checkWin()
                                                    if (postAiRes.isNotEmpty()) {
                                                        winner = postAiRes
                                                        if (postAiRes == "O") winOPoints++
                                                        if (postAiRes == "Draw") draws++
                                                    } else {
                                                        turn = "X"
                                                    }
                                                } else {
                                                    turn = if (turn == "X") "O" else "X"
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cellVal,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (cellVal == "X") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Button(onClick = { playClickSound(); resetMatch() }) {
                Text(if (isEnglish) "Reset Match" else "شروع مجدد دست")
            }

            Button(
                onClick = {
                    playClickSound()
                    resetMatch()
                    winXPoints = 0
                    winOPoints = 0
                    draws = 0
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)
            ) {
                Text(if (isEnglish) "Clear Scores" else "حذف کل امتیازها")
            }
        }
    }
}
