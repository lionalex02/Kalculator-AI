package com.example.kalculatorai

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.kalculatorai.databinding.ActivityMainBinding
import net.objecthunter.exp4j.ExpressionBuilder
import java.text.DecimalFormat
import java.lang.ArithmeticException
import java.lang.IllegalArgumentException

class MainActivity : AppCompatActivity() {
    lateinit var binding: ActivityMainBinding
    var alreadyEqualed = false
    private lateinit var vibrator: Vibrator

    private var activeHistoryView: TextView? = null
    private var lastResultForHistory: String? = null
    private val historySet = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        setupListeners()
    }

    private fun setupListeners() {
        val numberButtons = listOf(binding.buttonNum0, binding.buttonNum1, binding.buttonNum2, binding.buttonNum3, binding.buttonNum4, binding.buttonNum5, binding.buttonNum6, binding.buttonNum7, binding.buttonNum8, binding.buttonNum9)
        numberButtons.forEach { button ->
            button.setOnClickListener { onDigitClick(button.text.toString()) }
        }

        binding.buttonAC.setOnClickListener {
            vibrateOnClick()
            alreadyEqualed()
        }
        binding.buttonDel.setOnClickListener {
            vibrateOnClick()
            handlePostCalculationAction(clearInput = false)
            val length = binding.result.text.length
            if (length > 0) {
                binding.result.text = binding.result.text.subSequence(0, length - 1)
            }
        }
        binding.buttonPlus.setOnClickListener { vibrateOnClick(); singsCheckIsExist("+") }
        binding.buttonMinus.setOnClickListener { vibrateOnClick(); singsCheckIsExist("-") }
        binding.buttonMult.setOnClickListener { vibrateOnClick(); singsCheckIsExist("X") }
        binding.buttonDiv.setOnClickListener { vibrateOnClick(); singsCheckIsExist("/") }
        binding.buttonZAPIATAYA.setOnClickListener {
            vibrateOnClick()
            handlePostCalculationAction(clearInput = true)
            val currentText = binding.result.text.toString()
            val lastOperatorIndex = currentText.lastIndexOfAny(charArrayOf('+', '-', 'X', '/'))
            val lastNumber = if (lastOperatorIndex == -1) currentText else currentText.substring(lastOperatorIndex + 1)
            if (lastNumber.isNotEmpty() && !lastNumber.contains(',')) {
                binding.result.append(",")
            }
        }
        binding.buttonEqual.setOnClickListener {
            vibrateOnClick()
            val expression = binding.result.text.toString()
            if (expression.isNotEmpty() && (expression.last().isDigit() || expression.last() == '%')) {
                val result = calculateResult(expression)
                if (!result.contains("Ошибка")) {
                    val historyKey = "$expression=$result"
                    if (historySet.add(historyKey)) {
                        archiveLastResult()
                        addNewExpressionToHistory(expression, result)
                    }
                }
                binding.result.text = result
                alreadyEqualed = true
            }
        }
        binding.buttonProccent.setOnClickListener {
            vibrateOnClick()
            val currentText = binding.result.text.toString()
            if (currentText.isEmpty()) return@setOnClickListener

            val lastOpIndex = currentText.lastIndexOfAny(charArrayOf('+', '-', 'X', '/'))
            val lastOperand = if (lastOpIndex == -1) currentText else currentText.substring(lastOpIndex + 1)

            if (lastOperand.isEmpty() || lastOperand.contains('%')) return@setOnClickListener

            binding.result.append("%")
        }
        binding.buttonAI.setOnClickListener { vibrateOnClick() }
    }

    private fun onDigitClick(digit: String) {
        vibrateOnClick()
        handlePostCalculationAction(clearInput = true)
        binding.result.append(digit)
    }

    private fun vibrateOnClick() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(50)
        }
    }

    private fun addNewExpressionToHistory(expression: String, result: String) {
        val historyView = TextView(this).apply {
            text = expression
            textSize = 40f
            setTextColor(Color.BLACK)
            gravity = Gravity.END
            setPadding(0, 8, 24, 8)
        }
        binding.historyLayout.addView(historyView)
        scrollToBottom()
        activeHistoryView = historyView
        lastResultForHistory = result
    }

    private fun archiveLastResult() {
        activeHistoryView?.let { view ->
            val expression = view.text.toString()
            val fullEntry = "$expression\n=${lastResultForHistory ?: ""}"
            view.text = fullEntry
            view.textSize = 34f
            view.setTextColor(Color.GRAY)
        }
        activeHistoryView = null
        lastResultForHistory = null
    }

    private fun handlePostCalculationAction(clearInput: Boolean) {
        if (alreadyEqualed) {
            archiveLastResult()
            if (clearInput) binding.result.text = ""
            alreadyEqualed = false
        }
    }

    private fun scrollToBottom() {
        binding.VerticalScrollView.post {
            binding.VerticalScrollView.fullScroll(android.view.View.FOCUS_DOWN)
        }
    }

    private fun singsCheckIsExist(sings: String) {
        handlePostCalculationAction(clearInput = false)
        val currentText = binding.result.text.toString()

        if (currentText.isEmpty()) {
            if (sings == "-") {
                binding.result.append(sings)

            }
            return
        }
        val lastChar = currentText.last()

        if (lastChar.isDigit() || lastChar == '%') {
            binding.result.append(sings)
        } else if ( listOf('+', '-', 'X', '/').contains(lastChar) && currentText.length > 1) {
                binding.result.text = currentText.dropLast(1) + sings

        }
    }

    private fun alreadyEqualed() {
        binding.result.text = ""
        alreadyEqualed = false
        activeHistoryView = null
        lastResultForHistory = null
        historySet.clear()
        binding.historyLayout.removeAllViews()
    }

    private fun preprocessPercent(expression: String): String {
        var s = expression
        val regex = Regex("(\\d+[.,]?\\d*)%")
        var match = regex.find(s)
        while (match != null) {
            val numStr = match.groupValues[1]
            val start = match.range.first
            var opIndex = -1
            for (i in start - 1 downTo 0) {
                val ch = s[i]
                if (ch == '+' || ch == '-' || ch == 'X' || ch == '/') {
                    opIndex = i
                    break
                }
            }
            val operator = if (opIndex == -1) null else s[opIndex]
            val leftExpr = if (opIndex == -1) "" else s.substring(0, opIndex)
            val n = try { numStr.replace(',', '.').toDouble() } catch (e: Exception) { 0.0 }
            val replacementValue = try {
                if (operator == null) {
                    n / 100.0
                } else if (operator == '+' || operator == '-') {
                    val base = if (leftExpr.isBlank()) 0.0
                    else ExpressionBuilder(leftExpr.replace('X', '*').replace(',', '.')).build().evaluate()
                    base * n / 100.0
                } else {
                    n / 100.0
                }
            } catch (e: Exception) {
                n / 100.0
            }
            val formatted = formatDoubleForExpr(replacementValue)
            s = s.replaceRange(match.range, formatted)
            match = regex.find(s)
        }
        return s
    }

    private fun calculateResult(expressionString: String): String {
        val afterPercent = try { preprocessPercent(expressionString) } catch (e: Exception) { expressionString }
        val prepared = afterPercent.replace('X', '*').replace(',', '.')
        return try {
            val expression = ExpressionBuilder(prepared).build()
            val result = expression.evaluate()
            if (result == result.toLong().toDouble()) {
                result.toLong().toString()
            } else {
                val df = DecimalFormat("#.####################")
                df.format(result).replace('.', ',')
            }
        } catch (e: Exception) {
            "Ошибка"
        }
    }

    private fun formatDoubleForExpr(value: Double): String {
        val df = DecimalFormat("#.####################")
        val s = df.format(value).replace(',', '.')
        return if (s == "-0") "0" else s
    }
}