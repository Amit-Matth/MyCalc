package com.example.mycalc

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mycalc.data.HistoryDataStore
import com.example.mycalc.data.HistoryItem
import com.example.mycalc.data.VaultDataStore
import com.example.mycalc.data.VaultStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.mariuszgromada.math.mxparser.Expression

data class CalculatorState(
    val expression: String = "",
    val result: String = ""
)

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val themeDataStore = ThemeDataStore(application)
    private val historyDataStore = HistoryDataStore(application)
    private val vaultDataStore = VaultDataStore(application)
    private val vaultStorage = VaultStorage(application)
    private var memory = 0.0

    private val _navigateToVault = MutableStateFlow(false)
    val navigateToVault = _navigateToVault.asStateFlow()

    val isDarkTheme = themeDataStore.isDarkTheme.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = false
    )

    val secretCode = vaultDataStore.getSecretCode().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = null
    )

    val onboardingCompleted = vaultDataStore.isOnboardingCompleted().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = false
    )

    fun onThemeChange(isDark: Boolean) {
        viewModelScope.launch {
            themeDataStore.setTheme(isDark)
        }
    }

    var state by mutableStateOf(CalculatorState())
        private set

    val history = historyDataStore.getHistory().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = emptyList()
    )

    private fun calculateRealtime() {
        val expressionString = state.expression.replace("×", "*").replace("÷", "/").replace("√", "sqrt")
        if (expressionString.isBlank()) {
            state = state.copy(result = "")
            return
        }

        // Check if expression contains any operator
        val hasOperator = expressionString.any { it in setOf('+', '-', '*', '/', '%', '^', '!') } || expressionString.contains("sqrt") || expressionString.contains("sin") || expressionString.contains("cos") || expressionString.contains("tan") || expressionString.contains("log") || expressionString.contains("ln")
        
        if (!hasOperator) {
            state = state.copy(result = "")
            return
        }

        val result = Expression(expressionString).calculate()
        if (!result.isNaN()) {
            state = state.copy(result = result.toString())
        } else {
             state = state.copy(result = "")
        }
    }
    
    fun setFromHistory(item: HistoryItem) {
        state = state.copy(expression = item.expression, result = item.result)
    }
    
    fun saveSecretCode(code: String) {
        viewModelScope.launch {
            vaultDataStore.saveSecretCode(code)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            vaultDataStore.setOnboardingCompleted()
        }
    }

    fun addFileToVault(category: String, uri: Uri) {
        viewModelScope.launch {
            secretCode.value?.let { 
                vaultStorage.addFile(category, uri, it)
            }
        }
    }

    fun getFilesInVault(category: String) = vaultStorage.getFiles(category)

    fun getDecryptedFile(path: String): ByteArray? {
        return secretCode.value?.let { vaultStorage.getFile(path, it) }
    }

    fun onAction(button: String) {
        var currentExpression = state.expression
        when (button) {
            "AC" -> state = CalculatorState()
            "=" -> {
                 viewModelScope.launch {
                    if (secretCode.value != null && currentExpression == secretCode.value) {
                        _navigateToVault.value = true
                    } else {
                        val expressionString = currentExpression.replace("×", "*").replace("÷", "/").replace("√", "sqrt")
                        val result = Expression(expressionString).calculate()
                        if (!result.isNaN()) {
                            val newHistoryItem = HistoryItem(expression = currentExpression, result = result.toString())
                            val currentHistory = history.value.toMutableList()
                            currentHistory.add(0, newHistoryItem)
                            historyDataStore.saveHistory(currentHistory)
                            state = state.copy(expression = "", result = result.toString())
                        } else {
                            state = state.copy(result = "Error")
                        }
                    }
                }
            }
            "+/-" -> {
                if(currentExpression.isNotBlank()){
                     if (currentExpression.startsWith("-")) {
                        state = state.copy(expression = currentExpression.removePrefix("-"))
                    } else {
                        state = state.copy(expression = "-$currentExpression")
                    }
                }
            }
            "%" -> {
                 if(currentExpression.isNotBlank()){
                    val result = Expression(currentExpression).calculate()
                    if (!result.isNaN()) {
                        state = state.copy(expression = (result / 100.0).toString())
                    }
                 }
            }
            "√" -> {
                state = state.copy(expression = "$currentExpression√(")
            }
            "x²" -> {
                state = state.copy(expression = "$currentExpression^2")
            }
            "xʸ" -> {
                state = state.copy(expression = "$currentExpression^")
            }
            "sin" -> {
                state = state.copy(expression = currentExpression + "sin(")
            }
            "cos" -> {
                state = state.copy(expression = currentExpression + "cos(")
            }
            "tan" -> {
                state = state.copy(expression = currentExpression + "tan(")
            }
            "log" -> {
                state = state.copy(expression = currentExpression + "log10(")
            }
            "ln" -> {
                state = state.copy(expression = currentExpression + "ln(")
            }
            "1/x" -> {
                state = state.copy(expression = "1/($currentExpression)")
            }
            "!" -> {
                state = state.copy(expression = "$currentExpression!")
            }
            "π" -> {
                state = state.copy(expression = currentExpression + "pi")
            }
            "e" -> {
                state = state.copy(expression = currentExpression + "e")
            }
            "mod" -> {
                state = state.copy(expression = "$currentExpression%")
            }
            "abs" -> {
                state = state.copy(expression = "abs($currentExpression)")
            }
            "⌫" -> {
                if (currentExpression.isNotBlank()) {
                    state = state.copy(expression = currentExpression.dropLast(1))
                }
                if(state.result.isNotBlank()){
                    state = state.copy(result = "")
                }
            }
            "MC" -> {
                memory = 0.0
            }
            "M+" -> {
                val result = Expression(currentExpression).calculate()
                if (!result.isNaN()) {
                    memory += result
                }
            }
            "M-" -> {
                val result = Expression(currentExpression).calculate()
                if (!result.isNaN()) {
                    memory -= result
                }
            }
            "MR" -> {
                state = state.copy(expression = currentExpression + memory.toString())
            }
            else -> {
                if (canAppend(button)) {
                    state = state.copy(expression = currentExpression + button)
                }
            }
        }
        if (button != "=") {
            calculateRealtime()
        }
    }

    private fun canAppend(button: String): Boolean {
        val currentExpression = state.expression
        if (isOperator(button) && currentExpression.isNotEmpty() && isOperator(currentExpression.last().toString())) {
            return false
        }
        if (button == ")" && currentExpression.count { it == '(' } <= currentExpression.count { it == ')' }) {
            return false
        }
        return true
    }

    private fun isOperator(button: String): Boolean {
        return button in setOf("+", "-", "×", "÷", "%")
    }
}