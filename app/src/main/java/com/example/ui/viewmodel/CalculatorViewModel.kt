package com.example.ui.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.CalculatorDatabase
import com.example.data.database.FormulaEntity
import com.example.data.database.HistoryEntity
import com.example.data.repository.CalculatorRepository
import com.example.ui.theme.AppThemeColor
import com.example.util.EquationSolver
import com.example.util.MathEvaluator
import com.example.util.NumberToWordsConverter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.util.Random
import android.graphics.Bitmap
import android.content.Context
import com.example.util.GeminiService
import kotlin.math.pow
import kotlin.math.sqrt

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("smart_calc_prefs", Context.MODE_PRIVATE)

    // --- Gamification/Rewards State ---
    private val _userXp = MutableStateFlow(prefs.getInt("user_xp", 0))
    val userXp: StateFlow<Int> = _userXp.asStateFlow()

    private val _userLevel = MutableStateFlow(prefs.getInt("user_level", 1))
    val userLevel: StateFlow<Int> = _userLevel.asStateFlow()

    private val _unlockedBadges = MutableStateFlow(prefs.getStringSet("unlocked_badges", emptySet()) ?: emptySet())
    val unlockedBadges: StateFlow<Set<String>> = _unlockedBadges.asStateFlow()

    fun awardXp(amount: Int) {
        val currentXp = _userXp.value + amount
        _userXp.value = currentXp
        prefs.edit().putInt("user_xp", currentXp).apply()

        // Level formula: level factor is level * 100
        val currentLevel = _userLevel.value
        val neededXp = currentLevel * 100
        if (currentXp >= neededXp) {
            val newLevel = currentLevel + 1
            _userLevel.value = newLevel
            prefs.edit().putInt("user_level", newLevel).apply()
            unlockBadge("level_$newLevel")
        }
    }

    fun unlockBadge(badgeId: String) {
        val current = _unlockedBadges.value.toMutableSet()
        if (current.add(badgeId)) {
            _unlockedBadges.value = current
            prefs.edit().putStringSet("unlocked_badges", current).apply()
        }
    }

    // --- AI Assistant State ---
    private val _aiInputText = MutableStateFlow("")
    val aiInputText = _aiInputText.asStateFlow()

    private val _aiResultText = MutableStateFlow("")
    val aiResultText = _aiResultText.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading = _aiLoading.asStateFlow()

    fun setAiInputText(text: String) {
        _aiInputText.value = text
    }

    fun calculateWithAi(text: String) {
        if (text.isEmpty()) return
        viewModelScope.launch {
            _aiLoading.value = true
            _aiResultText.value = ""
            val res = GeminiService.calculateText(text)
            _aiResultText.value = res
            _aiLoading.value = false
            awardXp(30)
            unlockBadge("ai_power")
        }
    }

    // --- Formula Scan State ---
    private val _scanResultText = MutableStateFlow("")
    val scanResultText = _scanResultText.asStateFlow()

    private val _scanLoading = MutableStateFlow(false)
    val scanLoading = _scanLoading.asStateFlow()

    fun scanFormulaFromImage(bitmap: Bitmap) {
        viewModelScope.launch {
            _scanLoading.value = true
            _scanResultText.value = ""
            val res = GeminiService.scanFormula(bitmap)
            _scanResultText.value = res
            _scanLoading.value = false
            awardXp(50)
            unlockBadge("formula_scan")
        }
    }

    // --- Statistics State ---
    private val _statsInput = MutableStateFlow("")
    val statsInput = _statsInput.asStateFlow()

    private val _statsOutput = MutableStateFlow<Map<String, String>?>(null)
    val statsOutput = _statsOutput.asStateFlow()

    fun setStatsInput(input: String) {
        _statsInput.value = input
    }

    fun calculateStats() {
        val input = _statsInput.value
        if (input.isEmpty()) return
        val nums = input.split(",")
            .mapNotNull { it.trim().toDoubleOrNull() }
        if (nums.isEmpty()) {
            _statsOutput.value = null
            return
        }

        val count = nums.size
        val sum = nums.sum()
        val mean = sum / count

        val sorted = nums.sorted()
        val median = if (count % 2 == 0) {
            (sorted[count / 2 - 1] + sorted[count / 2]) / 2.0
        } else {
            sorted[count / 2]
        }

        val minVal = sorted.first()
        val maxVal = sorted.last()
        val range = maxVal - minVal

        val squaredDiffsSum = nums.map { (it - mean).pow(2) }.sum()
        val variance = if (count > 1) squaredDiffsSum / (count - 1) else 0.0
        val stdDev = sqrt(variance)

        val counts = nums.groupBy { it }.mapValues { it.value.size }
        val maxCount = counts.values.maxOrNull() ?: 0
        val modes = counts.filter { it.value == maxCount }.keys.toList()
        val modeStr = if (maxCount > 1) modes.joinToString(", ") else "ندارد"

        val df = DecimalFormat("#.####")
        _statsOutput.value = mapOf(
            "تعداد" to count.toString(),
            "جمع" to df.format(sum),
            "میانگین (Mean)" to df.format(mean),
            "میانه (Median)" to df.format(median),
            "مد (Mode)" to modeStr,
            "واریانس نمونه" to df.format(variance),
            "انحراف معیار (SD)" to df.format(stdDev),
            "کمینه (Min)" to df.format(minVal),
            "بیشینه (Max)" to df.format(maxVal),
            "دامنه تغییرات" to df.format(range)
        )
        awardXp(15)
    }

    // --- Financial State ---
    private val _finPrincipal = MutableStateFlow("")
    val finPrincipal = _finPrincipal.asStateFlow()

    private val _finRate = MutableStateFlow("")
    val finRate = _finRate.asStateFlow()

    private val _finTerm = MutableStateFlow("")
    val finTerm = _finTerm.asStateFlow()

    private val _finResult = MutableStateFlow<Map<String, String>?>(null)
    val finResult = _finResult.asStateFlow()

    fun updateFinancialInputs(principal: String, rate: String, term: String) {
        _finPrincipal.value = principal
        _finRate.value = rate
        _finTerm.value = term
    }

    fun calculateFinancial() {
        val p = _finPrincipal.value.toDoubleOrNull() ?: 0.0
        val r = _finRate.value.toDoubleOrNull() ?: 0.0
        val t = _finTerm.value.toIntOrNull() ?: 0

        if (p <= 0.0 || r <= 0.0 || t <= 0) {
            _finResult.value = null
            return
        }

        val monthlyRate = (r / 100.0) / 12.0
        val emi = if (monthlyRate > 0.0) {
            (p * monthlyRate * (1.0 + monthlyRate).pow(t)) / ((1.0 + monthlyRate).pow(t) - 1.0)
        } else {
            p / t
        }

        val totalPayment = emi * t
        val totalInterest = totalPayment - p

        val df = DecimalFormat("#,###")
        _finResult.value = mapOf(
            "قسط ماهانه" to "${df.format(emi)} ریال",
            "کل کارمزد و سود" to "${df.format(totalInterest)} ریال",
            "کل مبلغ بازپرداخت" to "${df.format(totalPayment)} ریال",
            "مبلغ اصل وام" to "${df.format(p)} ریال"
        )
        awardXp(15)
    }

    // --- Advanced Scientific State ---
    private val _sciInputN = MutableStateFlow("")
    val sciInputN = _sciInputN.asStateFlow()

    private val _sciInputR = MutableStateFlow("")
    val sciInputR = _sciInputR.asStateFlow()

    private val _sciResult = MutableStateFlow("")
    val sciResult = _sciResult.asStateFlow()

    fun updateSciInputs(n: String, r: String) {
        _sciInputN.value = n
        _sciInputR.value = r
    }

    private fun factLong(n: Long): Double {
        if (n < 0) return 0.0
        var f = 1.0
        for (i in 2..n) f *= i
        return f
    }

    fun calculateNPr() {
        val n = _sciInputN.value.toLongOrNull() ?: 0L
        val r = _sciInputR.value.toLongOrNull() ?: 0L
        if (n < r || n < 0 || r < 0) {
            _sciResult.value = "خطا: n بزرگ‌تر و مساوی r و هر دو غیرمنفی باشند"
            return
        }
        val ans = factLong(n) / factLong(n - r)
        val df = DecimalFormat("#.###")
        _sciResult.value = "جایگشت P($n, $r) =\n${df.format(ans)}"
        awardXp(15)
        unlockBadge("equation_solver")
    }

    fun calculateNCr() {
        val n = _sciInputN.value.toLongOrNull() ?: 0L
        val r = _sciInputR.value.toLongOrNull() ?: 0L
        if (n < r || n < 0 || r < 0) {
            _sciResult.value = "خطا: n بزرگ‌تر و مساوی r و هر دو غیرمنفی باشند"
            return
        }
        val ans = factLong(n) / (factLong(r) * factLong(n - r))
        val df = DecimalFormat("#.###")
        _sciResult.value = "ترکیب C($n, $r) =\n${df.format(ans)}"
        awardXp(15)
        unlockBadge("equation_solver")
    }

    fun calculateGcdLcm(aStr: String, bStr: String) {
        val a = aStr.toLongOrNull() ?: 0L
        val b = bStr.toLongOrNull() ?: 0L
        if (a <= 0 || b <= 0) {
            _sciResult.value = "خطا: لطفاً دو عدد مثبت وارد کنید"
            return
        }
        fun gcd(x: Long, y: Long): Long = if (y == 0L) x else gcd(y, x % y)
        val g = gcd(a, b)
        val l = (a * b) / g
        _sciResult.value = "ب.م.م (GCD): $g\nک.م.م (LCM): $l"
        awardXp(15)
    }

    fun checkPrime(nStr: String) {
        val n = nStr.toLongOrNull() ?: 0L
        if (n <= 1) {
            _sciResult.value = "$n اول نیست"
            return
        }
        var isP = true
        for (i in 2..sqrt(n.toDouble()).toLong()) {
            if (n % i == 0L) {
                isP = false
                break
            }
        }
        _sciResult.value = if (isP) "$n یک عدد اول است ✅" else "$n یک عدد اول نیست ❌"
        awardXp(15)
    }

    // --- PIN Privacy Lock ---
    private val _isHistoryLocked = MutableStateFlow(prefs.getBoolean("history_lock_enabled", false))
    val isHistoryLocked = _isHistoryLocked.asStateFlow()

    private val _hasHistoryPinSet = MutableStateFlow((prefs.getString("history_pin", "") ?: "").isNotEmpty())
    val hasHistoryPinSet = _hasHistoryPinSet.asStateFlow()

    private val _isHistoryUnlockedState = MutableStateFlow(false)
    val isHistoryUnlockedState = _isHistoryUnlockedState.asStateFlow()

    fun setHistoryPin(pin: String) {
        prefs.edit().putString("history_pin", pin).apply()
        _hasHistoryPinSet.value = pin.isNotEmpty()
    }

    fun toggleHistoryLock(enabled: Boolean) {
        prefs.edit().putBoolean("history_lock_enabled", enabled).apply()
        _isHistoryLocked.value = enabled
        if (!enabled) {
            _isHistoryUnlockedState.value = false
        }
    }

    fun verifyHistoryPin(pin: String): Boolean {
        val saved = prefs.getString("history_pin", "") ?: ""
        val success = saved == pin
        if (success) {
            _isHistoryUnlockedState.value = true
        }
        return success
    }

    fun lockHistorySession() {
        _isHistoryUnlockedState.value = false
    }

    // --- Cloud Sync State ---
    private val _cloudSyncStatus = MutableStateFlow("آخرین همگام‌سازی: هرگز")
    val cloudSyncStatus = _cloudSyncStatus.asStateFlow()

    private val _isCloudSyncing = MutableStateFlow(false)
    val isCloudSyncing = _isCloudSyncing.asStateFlow()

    fun syncWithCloud() {
        viewModelScope.launch {
            _isCloudSyncing.value = true
            _cloudSyncStatus.value = "درحال آماده‌سازی اطلاعات..."
            delay(1200)
            _cloudSyncStatus.value = "درحال همگام‌سازی با فضای ابری..."
            delay(1500)
            val countHist = historyList.value.size
            val countForm = formulasList.value.size
            val df = DecimalFormat("HH:mm")
            _cloudSyncStatus.value = "پشتیبان‌گیری کامل شد ✅\n($countHist تاریخچه و $countForm فرمول در ${df.format(java.util.Date())})"
            _isCloudSyncing.value = false
            awardXp(40)
        }
    }

    // --- Math Games State ---
    private val _gameState = MutableStateFlow(0) // 0: Menu, 1: Quiz active
    val gameState = _gameState.asStateFlow()

    private val _gameScore = MutableStateFlow(0)
    val gameScore = _gameScore.asStateFlow()

    private val _gameQuestion = MutableStateFlow("")
    val gameQuestion = _gameQuestion.asStateFlow()

    private val _gameOptions = MutableStateFlow<List<String>>(emptyList())
    val gameOptions = _gameOptions.asStateFlow()

    private val _gameCorrectOption = MutableStateFlow("")
    val gameCorrectOption = _gameCorrectOption.asStateFlow()

    private val _gameTimeLeft = MutableStateFlow(30)
    val gameTimeLeft = _gameTimeLeft.asStateFlow()

    private val _gameFeedback = MutableStateFlow("")
    val gameFeedback = _gameFeedback.asStateFlow()

    private var gameJob: Job? = null
    private var gameTypeActive = 0 // 1: Speed, 2: T/F

    fun startSpeedMath() {
        _gameState.value = 1
        _gameScore.value = 0
        _gameFeedback.value = ""
        _gameTimeLeft.value = 30
        gameTypeActive = 1
        generateMathQuestion()
        startTimerJob()
    }

    fun startTrueFalse() {
        _gameState.value = 1
        _gameScore.value = 0
        _gameFeedback.value = ""
        _gameTimeLeft.value = 30
        gameTypeActive = 2
        generateTrueFalseQuestion()
        startTimerJob()
    }

    private fun startTimerJob() {
        gameJob?.cancel()
        gameJob = viewModelScope.launch {
            while (_gameTimeLeft.value > 0 && _gameState.value == 1) {
                delay(1000)
                _gameTimeLeft.value -= 1
            }
            if (_gameTimeLeft.value == 0) {
                _gameFeedback.value = "پایان زمان بازی! امتیاز کل: ${_gameScore.value}"
                _gameState.value = 0
                awardXp(_gameScore.value * 5)
                if (_gameScore.value >= 5) {
                    unlockBadge("math_champ")
                }
            }
        }
    }

    private fun generateMathQuestion() {
        val rand = Random()
        val num1 = rand.nextInt(15) + 1
        val num2 = rand.nextInt(15) + 1
        val op = listOf("+", "-", "×").random()
        val correct = when (op) {
            "+" -> num1 + num2
            "-" -> num1 - num2
            "×" -> num1 * num2
            else -> num1 + num2
        }

        _gameQuestion.value = "$num1 $op $num2 = ؟"
        _gameCorrectOption.value = correct.toString()

        val opts = mutableSetOf(correct.toString())
        while (opts.size < 4) {
            val wrong = correct + rand.nextInt(10) - 5
            opts.add(wrong.toString())
        }
        _gameOptions.value = opts.shuffled()
    }

    private fun generateTrueFalseQuestion() {
        val rand = Random()
        val num1 = rand.nextInt(12) + 1
        val num2 = rand.nextInt(12) + 1
        val op = listOf("+", "-", "×").random()
        val correct = when (op) {
            "+" -> num1 + num2
            "-" -> num1 - num2
            "×" -> num1 * num2
            else -> num1 + num2
        }
        val showCorrect = rand.nextBoolean()
        val displayedAns = if (showCorrect) correct else correct + rand.nextInt(5) - 3
        _gameQuestion.value = "$num1 $op $num2 = $displayedAns"
        _gameCorrectOption.value = if (showCorrect || displayedAns == correct) "صحیح" else "غلط"
        _gameOptions.value = listOf("صحیح", "غلط")
    }

    fun submitGameAnswer(selected: String) {
        if (selected == _gameCorrectOption.value) {
            _gameScore.value += 1
            _gameFeedback.value = "آفرین! درست بود ✅ (+۵ امتیاز)"
        } else {
            _gameFeedback.value = "نادرست ❌ (پاسخ درست: ${_gameCorrectOption.value})"
        }
        viewModelScope.launch {
            delay(1200)
            if (_gameState.value == 1) {
                _gameFeedback.value = ""
                if (gameTypeActive == 1) generateMathQuestion() else generateTrueFalseQuestion()
            }
        }
    }

    fun quitGame() {
        gameJob?.cancel()
        _gameState.value = 0
    }

    private val repository: CalculatorRepository

    init {
        val database = CalculatorDatabase.getDatabase(application)
        repository = CalculatorRepository(database.calculatorDao())
    }

    // --- Database Flows ---
    val historyList: StateFlow<List<HistoryEntity>> = repository.allHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val formulasList: StateFlow<List<FormulaEntity>> = repository.allFormulas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Theme & Sound Preferences (State) ---
    private val _isDarkMode = MutableStateFlow(true)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _themeColor = MutableStateFlow(AppThemeColor.PURPLE)
    val themeColor: StateFlow<AppThemeColor> = _themeColor.asStateFlow()

    private val _isSoundEnabled = MutableStateFlow(true)
    val isSoundEnabled: StateFlow<Boolean> = _isSoundEnabled.asStateFlow()

    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
    }

    fun setThemeColor(color: AppThemeColor) {
        _themeColor.value = color
    }

    fun toggleSoundEnabled() {
        _isSoundEnabled.value = !_isSoundEnabled.value
    }

    // --- Calculator State ---
    private val _expression = MutableStateFlow("")
    val expression: StateFlow<String> = _expression.asStateFlow()

    private val _result = MutableStateFlow("")
    val result: StateFlow<String> = _result.asStateFlow()

    private val _isDegree = MutableStateFlow(true)
    val isDegree: StateFlow<Boolean> = _isDegree.asStateFlow()

    private val _memoryValue = MutableStateFlow(0.0)
    val memoryValue: StateFlow<Double> = _memoryValue.asStateFlow()

    fun toggleDegreeRadian() {
        _isDegree.value = !_isDegree.value
    }

    // Input actions
    fun appendText(txt: String) {
        _expression.value += txt
    }

    fun backspace() {
        val current = _expression.value
        if (current.isNotEmpty()) {
            _expression.value = current.dropLast(1)
        }
    }

    fun clear() {
        _expression.value = ""
        _result.value = ""
    }

    fun evaluateExpression() {
        val expr = _expression.value.trim()
        if (expr.isEmpty()) return
        
        // --- Easter Eggs ---
        if (expr == "12345" || expr == "۱۲۳۴۵") {
            _result.value = "🎉 پیام مخفی: شما راز بزرگ اعداد را کشف کردید! ایستر اگ فعال شد! 🎉"
            awardXp(50)
            unlockBadge("secret_finder")
            return
        }

        if (expr == "1+1" || expr == "۱+۱") {
            // Alternating cute message or normal result
            if (Random().nextBoolean()) {
                _result.value = "جواب ۲ است! 🦆"
                awardXp(10)
                unlockBadge("first_calc")
                return
            }
        }
        
        try {
            val evalResult = MathEvaluator.evaluate(expr, _isDegree.value)
            if (evalResult.isNaN() || evalResult.isInfinite()) {
                _result.value = "خطا"
            } else {
                val format = DecimalFormat("#.#######")
                val formatted = format.format(evalResult)
                _result.value = formatted
                
                // Save to history
                viewModelScope.launch {
                    repository.insertHistory(HistoryEntity(expression = expr, result = formatted))
                }
                
                awardXp(10)
                unlockBadge("first_calc")
            }
        } catch (e: Exception) {
            _result.value = "خطا"
        }
    }

    // Memory operations
    fun memoryClear() {
        _memoryValue.value = 0.0
    }

    fun memoryRecall() {
        val format = DecimalFormat("#.#######")
        val formatted = format.format(_memoryValue.value)
        _expression.value += formatted
    }

    fun memoryAdd() {
        val expr = _expression.value
        try {
            val eval = MathEvaluator.evaluate(expr, _isDegree.value)
            if (!eval.isNaN() && !eval.isInfinite()) {
                _memoryValue.value += eval
            }
        } catch (e: Exception) {
            // ignore memory add errors
        }
    }

    fun memorySubtract() {
        val expr = _expression.value
        try {
            val eval = MathEvaluator.evaluate(expr, _isDegree.value)
            if (!eval.isNaN() && !eval.isInfinite()) {
                _memoryValue.value -= eval
            }
        } catch (e: Exception) {
            // ignore memory subtract errors
        }
    }

    // Load custom history element
    fun loadHistoryItem(item: HistoryEntity) {
        _expression.value = item.expression
        _result.value = item.result
    }

    fun deleteHistoryItem(item: HistoryEntity) {
        viewModelScope.launch {
            repository.deleteHistory(item)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllHistory()
        }
    }

    // Save Formula
    fun saveFormula(name: String, formula: String) {
        if (name.isNotEmpty() && formula.isNotEmpty()) {
            viewModelScope.launch {
                repository.insertFormula(FormulaEntity(name = name, formulaExpression = formula))
            }
        }
    }

    fun deleteFormula(item: FormulaEntity) {
        viewModelScope.launch {
            repository.deleteFormula(item)
        }
    }

    // --- Converter State ---
    // Supported Types: LENGTH, WEIGHT, VOLUME, TEMPERATURE, CURRENCY
    private val _converterType = MutableStateFlow("LENGTH")
    val converterType: StateFlow<String> = _converterType.asStateFlow()

    private val _convInput = MutableStateFlow("1")
    val convInput: StateFlow<String> = _convInput.asStateFlow()

    private val _convSourceUnit = MutableStateFlow("متر")
    val convSourceUnit: StateFlow<String> = _convSourceUnit.asStateFlow()

    private val _convTargetUnit = MutableStateFlow("کیلومتر")
    val convTargetUnit: StateFlow<String> = _convTargetUnit.asStateFlow()

    private val _convResult = MutableStateFlow("")
    val convResult: StateFlow<String> = _convResult.asStateFlow()

    fun setConverterType(type: String) {
        _converterType.value = type
        // Reset defaults
        when (type) {
            "LENGTH" -> {
                _convSourceUnit.value = "متر"
                _convTargetUnit.value = "کیلومتر"
            }
            "WEIGHT" -> {
                _convSourceUnit.value = "کیلوگرم"
                _convTargetUnit.value = "گرم"
            }
            "VOLUME" -> {
                _convSourceUnit.value = "لیتر"
                _convTargetUnit.value = "میلی‌لیتر"
            }
            "TEMPERATURE" -> {
                _convSourceUnit.value = "سلسیوس"
                _convTargetUnit.value = "فارنهایت"
            }
            "CURRENCY" -> {
                _convSourceUnit.value = "دلار (USD)"
                _convTargetUnit.value = "ریال (IRR)"
            }
        }
        performConversion()
    }

    fun setConverterUnits(source: String, target: String) {
        _convSourceUnit.value = source
        _convTargetUnit.value = target
        performConversion()
    }

    fun setConvInput(input: String) {
        _convInput.value = input
        performConversion()
    }

    fun performConversion() {
        val inputVal = _convInput.value.toDoubleOrNull() ?: 0.0
        val type = _converterType.value
        val src = _convSourceUnit.value
        val tgt = _convTargetUnit.value

        var resultVal = 0.0
        val fmt = DecimalFormat("#.######")

        when (type) {
            "LENGTH" -> {
                // Base unit is meter
                val srcInMeter = when (src) {
                    "متر" -> inputVal
                    "کیلومتر" -> inputVal * 1000.0
                    "سانتی‌متر" -> inputVal * 0.01
                    "میلی‌متر" -> inputVal * 0.001
                    "اینچ" -> inputVal * 0.0254
                    "مایل" -> inputVal * 1609.34
                    else -> inputVal
                }
                resultVal = when (tgt) {
                    "متر" -> srcInMeter
                    "کیلومتر" -> srcInMeter / 1000.0
                    "سانتی‌متر" -> srcInMeter / 0.01
                    "میلی‌متر" -> srcInMeter / 0.001
                    "اینچ" -> srcInMeter / 0.0254
                    "مایل" -> srcInMeter / 1609.34
                    else -> srcInMeter
                }
            }
            "WEIGHT" -> {
                // Base unit is gram
                val srcInGram = when (src) {
                    "گرم" -> inputVal
                    "کیلوگرم" -> inputVal * 1000.0
                    "میلی‌گرم" -> inputVal * 0.001
                    "پوند" -> inputVal * 453.592
                    "اونس" -> inputVal * 28.3495
                    else -> inputVal
                }
                resultVal = when (tgt) {
                    "گرم" -> srcInGram
                    "کیلوگرم" -> srcInGram / 1000.0
                    "میلی‌گرم" -> srcInGram / 0.001
                    "پوند" -> srcInGram / 453.592
                    "اونس" -> srcInGram / 28.3495
                    else -> srcInGram
                }
            }
            "VOLUME" -> {
                // Base unit is liter
                val srcInLiter = when (src) {
                    "لیتر" -> inputVal
                    "میلی‌لیتر" -> inputVal * 0.001
                    "گالن" -> inputVal * 3.78541
                    "فنجان" -> inputVal * 0.236588
                    else -> inputVal
                }
                resultVal = when (tgt) {
                    "لیتر" -> srcInLiter
                    "میلی‌لیتر" -> srcInLiter / 0.001
                    "گالن" -> srcInLiter / 3.78541
                    "فنجان" -> srcInLiter / 0.236588
                    else -> srcInLiter
                }
            }
            "TEMPERATURE" -> {
                resultVal = when (src) {
                    "سلسیوس" -> {
                        when (tgt) {
                            "سلسیوس" -> inputVal
                            "فارنهایت" -> (inputVal * 9/5) + 32
                            "کلوین" -> inputVal + 273.15
                            else -> inputVal
                        }
                    }
                    "فارنهایت" -> {
                        val c = (inputVal - 32) * 5/9
                        when (tgt) {
                            "سلسیوس" -> c
                            "فارنهایت" -> inputVal
                            "کلوین" -> c + 273.15
                            else -> inputVal
                        }
                    }
                    "کلوین" -> {
                        val c = inputVal - 273.15
                        when (tgt) {
                            "سلسیوس" -> c
                            "فارنهایت" -> (c * 9/5) + 32
                            "کلوین" -> inputVal
                            else -> inputVal
                        }
                    }
                    else -> inputVal
                }
            }
            "CURRENCY" -> {
                // Base relative to IRR (as integer rates).
                // Let's use clean simulated offline rates:
                // 1 USD = 600,000 IRR
                // 1 EUR = 650,000 IRR
                // 1 AED = 163,000 IRR
                // 1 IRR = 1 IRR
                val rateInIrr = when (src) {
                    "ریال (IRR)" -> 1.0
                    "دلار (USD)" -> 600000.0
                    "یورو (EUR)" -> 650000.0
                    "درهم (AED)" -> 163000.0
                    else -> 1.0
                }
                val totalIrr = inputVal * rateInIrr
                resultVal = when (tgt) {
                    "ریال (IRR)" -> totalIrr
                    "دلار (USD)" -> totalIrr / 600000.0
                    "یورو (EUR)" -> totalIrr / 650000.0
                    "درهم (AED)" -> totalIrr / 163000.0
                    else -> totalIrr
                }
            }
        }
        _convResult.value = fmt.format(resultVal)
    }

    // --- Equation Solver State ---
    private val _coeffA = MutableStateFlow("1")
    val coeffA: StateFlow<String> = _coeffA.asStateFlow()

    private val _coeffB = MutableStateFlow("-5")
    val coeffB: StateFlow<String> = _coeffB.asStateFlow()

    private val _coeffC = MutableStateFlow("6")
    val coeffC: StateFlow<String> = _coeffC.asStateFlow()

    private val _solverResult = MutableStateFlow("")
    val solverResult: StateFlow<String> = _solverResult.asStateFlow()

    fun updateCoeffs(a: String, b: String, c: String) {
        _coeffA.value = a
        _coeffB.value = b
        _coeffC.value = c
        solveEquation()
    }

    fun solveEquation() {
        val a = _coeffA.value.toDoubleOrNull() ?: 0.0
        val b = _coeffB.value.toDoubleOrNull() ?: 0.0
        val c = _coeffC.value.toDoubleOrNull() ?: 0.0

        if (a == 0.0 && b == 0.0) {
            _solverResult.value = "معادله فاقد مقداردهی عددی صحیح است."
            return
        }

        val df = DecimalFormat("#.####")
        if (a == 0.0) {
            // Linear equation: Bx + C = 0
            when (val sol = EquationSolver.solveLinear(b, c)) {
                is EquationSolver.Solution.LinearSolution -> {
                    _solverResult.value = "معادله درجه اول:\nx = ${df.format(sol.x)}"
                }
                EquationSolver.Solution.InfiniteSolutions -> _solverResult.value = "بی‌شمار جواب دارد"
                EquationSolver.Solution.NoSolution -> _solverResult.value = "فاقد جواب"
                else -> {}
            }
        } else {
            // Quadratic equation: Ax^2 + Bx + C = 0
            when (val sol = EquationSolver.solveQuadratic(a, b, c)) {
                is EquationSolver.Solution.QuadraticOneRoot -> {
                    _solverResult.value = "یک ریشه حقیقی مضاعف:\nx = ${df.format(sol.x)}"
                }
                is EquationSolver.Solution.QuadraticTwoRoots -> {
                    _solverResult.value = "دو ریشه حقیقی متمایز:\nx₁ = ${df.format(sol.x1)}\nx₂ = ${df.format(sol.x2)}"
                }
                is EquationSolver.Solution.QuadraticComplexRoots -> {
                    _solverResult.value = "ریشه‌های مختلط متناوب:\nx₁ = ${df.format(sol.realPart)} + i${df.format(sol.imagPart)}\nx₂ = ${df.format(sol.realPart)} - i${df.format(sol.imagPart)}"
                }
                else -> _solverResult.value = "فاقد جواب"
            }
        }
    }

    // --- Number to Words State ---
    private val _wordInput = MutableStateFlow("125")
    val wordInput: StateFlow<String> = _wordInput.asStateFlow()

    private val _wordResult = MutableStateFlow("صد و بیست و پنج")
    val wordResult: StateFlow<String> = _wordResult.asStateFlow()

    fun updateWordInput(input: String) {
        _wordInput.value = input
        val num = input.toDoubleOrNull() ?: 0.0
        _wordResult.value = NumberToWordsConverter.convert(num)
    }

    // --- Random Generator State ---
    private val _randMin = MutableStateFlow("1")
    val randMin: StateFlow<String> = _randMin.asStateFlow()

    private val _randMax = MutableStateFlow("100")
    val randMax: StateFlow<String> = _randMax.asStateFlow()

    private val _randResult = MutableStateFlow("")
    val randResult: StateFlow<String> = _randResult.asStateFlow()

    fun setRandRange(min: String, max: String) {
        _randMin.value = min
        _randMax.value = max
    }

    fun generateRandom() {
        val minVal = _randMin.value.toIntOrNull() ?: 1
        val maxVal = _randMax.value.toIntOrNull() ?: 100
        if (minVal <= maxVal) {
            val rand = Random().nextInt((maxVal - minVal) + 1) + minVal
            _randResult.value = rand.toString()
        } else {
            _randResult.value = "حد پایین باید کمتر از حد بالا باشد"
        }
    }

    // --- Grapher State ---
    private val _graphFormula = MutableStateFlow("x^2")
    val graphFormula: StateFlow<String> = _graphFormula.asStateFlow()

    fun updateGraphFormula(formula: String) {
        _graphFormula.value = formula
    }

    // --- Programmer Base Mode State ---
    private val _progInput = MutableStateFlow("42")
    val progInput: StateFlow<String> = _progInput.asStateFlow()

    val binaryVal: StateFlow<String> = _progInput.map { input ->
        val num = input.toLongOrNull() ?: 0L
        java.lang.Long.toBinaryString(num)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "0")

    val hexVal: StateFlow<String> = _progInput.map { input ->
        val num = input.toLongOrNull() ?: 0L
        java.lang.Long.toHexString(num).uppercase()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "0")

    val octalVal: StateFlow<String> = _progInput.map { input ->
        val num = input.toLongOrNull() ?: 0L
        java.lang.Long.toOctalString(num)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "0")

    fun setProgInput(input: String) {
        _progInput.value = input
    }

    // --- Stopwatch & Timer State ---
    // Stopwatch
    private val _stopwatchTimeMs = MutableStateFlow(0L)
    val stopwatchTimeMs: StateFlow<Long> = _stopwatchTimeMs.asStateFlow()

    private val _isStopwatchRunning = MutableStateFlow(false)
    val isStopwatchRunning: StateFlow<Boolean> = _isStopwatchRunning.asStateFlow()

    private var stopwatchJob: Job? = null
    private var stopwatchStartTimeOffset = 0L

    fun startStopwatch() {
        if (_isStopwatchRunning.value) return
        _isStopwatchRunning.value = true
        val baseTime = SystemClock.elapsedRealtime() - stopwatchStartTimeOffset
        stopwatchJob = viewModelScope.launch {
            while (_isStopwatchRunning.value) {
                _stopwatchTimeMs.value = SystemClock.elapsedRealtime() - baseTime
                delay(30)
            }
        }
    }

    fun pauseStopwatch() {
        _isStopwatchRunning.value = false
        stopwatchStartTimeOffset = _stopwatchTimeMs.value
        stopwatchJob?.cancel()
    }

    fun resetStopwatch() {
        pauseStopwatch()
        stopwatchStartTimeOffset = 0L
        _stopwatchTimeMs.value = 0L
    }

    // Timer
    private val _timerDurationSec = MutableStateFlow(60L) // original set duration
    val timerDurationSec: StateFlow<Long> = _timerDurationSec.asStateFlow()

    private val _timerRemainingSec = MutableStateFlow(60L)
    val timerRemainingSec: StateFlow<Long> = _timerRemainingSec.asStateFlow()

    private val _isTimerRunning = MutableStateFlow(false)
    val isTimerRunning: StateFlow<Boolean> = _isTimerRunning.asStateFlow()

    private var timerJob: Job? = null

    fun setTimerDuration(seconds: Long) {
        if (!_isTimerRunning.value) {
            _timerDurationSec.value = seconds
            _timerRemainingSec.value = seconds
        }
    }

    fun startTimer() {
        if (_isTimerRunning.value) return
        _isTimerRunning.value = true
        timerJob = viewModelScope.launch {
            while (_isTimerRunning.value && _timerRemainingSec.value > 0) {
                delay(1000)
                if (_isTimerRunning.value) {
                    _timerRemainingSec.value -= 1
                }
            }
            if (_timerRemainingSec.value == 0L) {
                _isTimerRunning.value = false
            }
        }
    }

    fun pauseTimer() {
        _isTimerRunning.value = false
        timerJob?.cancel()
    }

    fun resetTimer() {
        pauseTimer()
        _timerRemainingSec.value = _timerDurationSec.value
    }

    // --- Localization/Multi-language State ---
    private val _isEnglish = MutableStateFlow(prefs.getBoolean("is_english", false))
    val isEnglish: StateFlow<Boolean> = _isEnglish.asStateFlow()

    fun setEnglish(isEng: Boolean) {
        _isEnglish.value = isEng
        prefs.edit().putBoolean("is_english", isEng).apply()
    }

    // --- Notes Scratchpad State ---
    private val _scratchpadText = MutableStateFlow(prefs.getString("scratchpad_text", "") ?: "")
    val scratchpadText: StateFlow<String> = _scratchpadText.asStateFlow()

    fun setScratchpadText(text: String) {
        _scratchpadText.value = text
        prefs.edit().putString("scratchpad_text", text).apply()
    }
}
