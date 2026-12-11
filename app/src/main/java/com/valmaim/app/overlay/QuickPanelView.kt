package com.valmaim.app.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import com.valmaim.app.ValMAimApp
import com.valmaim.app.data.AimSettings
import com.valmaim.app.data.Preset

@SuppressLint("ViewConstructor")
class QuickPanelView(context: Context) : LinearLayout(context) {

    var onClose: () -> Unit = {}
    var onOpenAll: () -> Unit = {}

    private val store = ValMAimApp.store
    private val values = LinkedHashMap<String, Pair<TextView, Int>>()
    private val chips = ArrayList<TextView>()

    init {
        orientation = VERTICAL
        setPadding(dp(12), dp(10), dp(12), dp(12))
        background = card()
        build()
        refresh()
    }

    private fun build() {
        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(label("QUICK", ACCENT).apply {
            textSize = 10f
            letterSpacing = 0.08f
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        })
        val close = label("\u00D7", TEXT).apply {
            textSize = 18f
            setPadding(dp(8), 0, 0, 0)
        }
        close.setOnClickListener { onClose() }
        header.addView(close)
        addView(header)

        addView(spacer(6))

        val presetRow = LinearLayout(context).apply { orientation = HORIZONTAL }
        Preset.entries.forEach { preset ->
            val chip = label(preset.label.take(3).uppercase(), MUTED).apply {
                textSize = 9f
                gravity = Gravity.CENTER
                setPadding(0, dp(5), 0, dp(5))
                layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    store.applyPreset(preset)
                    refresh()
                }
            }
            chips += chip
            presetRow.addView(chip)
        }
        addView(presetRow)

        addView(spacer(8))

        stepper("Strength", 2, 0.02f, 0.2f, 1.2f, { it.strength }, { s, v -> s.copy(strength = v) })
        stepper("Smoothing", 2, 0.02f, 0f, 0.9f, { it.smoothing }, { s, v -> s.copy(smoothing = v) })
        stepper("Reach", 0, 5f, 80f, 300f, { it.reach }, { s, v -> s.copy(reach = v) })
        stepper("Settle", 1, 0.5f, 0f, 12f, { it.settleDistance }, { s, v -> s.copy(settleDistance = v) })

        addView(spacer(8))

        val all = label("ALL SETTINGS", TEXT).apply {
            textSize = 10f
            letterSpacing = 0.08f
            gravity = Gravity.CENTER
            setPadding(0, dp(9), 0, dp(9))
            background = GradientDrawable().apply {
                setColor(RAISED)
                cornerRadius = dp(2).toFloat()
                setStroke(dp(1), OUTLINE)
            }
            setOnClickListener { onOpenAll() }
        }
        addView(all)
    }

    private fun stepper(
        name: String,
        decimals: Int,
        step: Float,
        min: Float,
        max: Float,
        read: (AimSettings) -> Float,
        write: (AimSettings, Float) -> AimSettings
    ) {
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(3), 0, dp(3))
        }
        row.addView(label(name.uppercase(), MUTED).apply {
            textSize = 9f
            letterSpacing = 0.08f
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        })

        val minus = stepButton("\u2212")
        val value = label("", ACCENT).apply {
            textSize = 12f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            width = dp(44)
        }
        val plus = stepButton("+")

        minus.setOnClickListener {
            val next = (read(store.state.value) - step).coerceIn(min, max)
            store.update { s -> write(s, next) }
            refresh()
        }
        plus.setOnClickListener {
            val next = (read(store.state.value) + step).coerceIn(min, max)
            store.update { s -> write(s, next) }
            refresh()
        }

        row.addView(minus)
        row.addView(value)
        row.addView(plus)
        addView(row)
        values[name] = value to decimals
    }

    private fun stepButton(text: String): TextView = label(text, TEXT).apply {
        textSize = 14f
        gravity = Gravity.CENTER
        width = dp(28)
        height = dp(26)
        background = GradientDrawable().apply {
            setColor(RAISED)
            cornerRadius = dp(2).toFloat()
        }
    }

    private fun refresh() {
        val s = store.state.value
        values["Strength"]?.let { (v, d) -> v.text = "%.${d}f".format(s.strength) }
        values["Smoothing"]?.let { (v, d) -> v.text = "%.${d}f".format(s.smoothing) }
        values["Reach"]?.let { (v, _) -> v.text = s.reach.toInt().toString() }
        values["Settle"]?.let { (v, d) -> v.text = "%.${d}f".format(s.settleDistance) }

        chips.forEachIndexed { index, chip ->
            val active = Preset.entries[index] == s.preset
            chip.setTextColor(if (active) Color.parseColor("#0F1923") else MUTED)
            chip.background = GradientDrawable().apply {
                setColor(if (active) ACCENT else Color.TRANSPARENT)
                cornerRadius = dp(2).toFloat()
                setStroke(dp(1), if (active) ACCENT else OUTLINE)
            }
        }
    }

    private fun label(text: String, color: Int): TextView = TextView(context).apply {
        this.text = text
        setTextColor(color)
        textSize = 11f
    }

    private fun spacer(height: Int): LinearLayout =
        LinearLayout(context).apply { layoutParams = LayoutParams(1, dp(height)) }

    private fun card(): GradientDrawable = GradientDrawable().apply {
        setColor(Color.parseColor("#F21A242E"))
        cornerRadius = dp(4).toFloat()
        setStroke(dp(1), OUTLINE)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val ACCENT = Color.parseColor("#FF4655")
        val TEXT = Color.parseColor("#ECE8E1")
        val MUTED = Color.parseColor("#7B8794")
        val OUTLINE = Color.parseColor("#2C3A47")
        val RAISED = Color.parseColor("#22303C")
    }
}
