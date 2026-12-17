package com.example.petcareaisys

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class PetPersonalityQuizActivity : AppCompatActivity() {

    private data class QuizQuestion(
        val question: String,
        val options: List<String>,
        val categories: List<String>
    )

    private val questions = listOf(
        QuizQuestion(
            "Your pet finds a new box. What does it do?",
            listOf(
                "Jumps inside",
                "Inspects it",
                "Ignores it",
                "Plays with it"
            ),
            listOf("PLAYFUL", "CURIOUS", "ROYAL", "SOCIAL")
        ),

        QuizQuestion(
            "A new toy appears. Your pet...",
            listOf(
                "Plays immediately",
                "Studies it first",
                "Waits for you",
                "Takes it to rest"
            ),
            listOf("PLAYFUL", "CURIOUS", "SOCIAL", "CALM")
        ),

        QuizQuestion(
            "How does your pet react to guests?",
            listOf(
                "Greets everyone",
                "Watches quietly",
                "Keeps its distance",
                "Seeks attention"
            ),
            listOf("SOCIAL", "CURIOUS", "CALM", "ROYAL")
        ),

        QuizQuestion(
            "What does your pet enjoy on a sunny day?",
            listOf(
                "Outdoor play",
                "Exploring outside",
                "A peaceful nap",
                "Time with you"
            ),
            listOf("PLAYFUL", "CURIOUS", "CALM", "SOCIAL")
        ),

        QuizQuestion(
            "Your pet hears an unusual sound. It...",
            listOf(
                "Investigates it",
                "Looks at you",
                "Stays relaxed",
                "Runs to explore"
            ),
            listOf("CURIOUS", "SOCIAL", "CALM", "PLAYFUL")
        ),

        QuizQuestion(
            "Your pet enters a new place. It...",
            listOf(
                "Explores freely",
                "Looks around first",
                "Finds a quiet spot",
                "Stays near you"
            ),
            listOf("PLAYFUL", "CURIOUS", "CALM", "SOCIAL")
        ),

        QuizQuestion(
            "What makes your pet happiest?",
            listOf(
                "A fun adventure",
                "Something new",
                "Playtime with you",
                "A peaceful moment"
            ),
            listOf("PLAYFUL", "CURIOUS", "SOCIAL", "CALM")
        )
    )

    private val scores = mutableMapOf(
        "PLAYFUL" to 0,
        "CURIOUS" to 0,
        "SOCIAL" to 0,
        "CALM" to 0,
        "ROYAL" to 0
    )

    private var currentQuestion = 0
    private var selectedOption = -1

    private lateinit var questionText: TextView
    private lateinit var questionCount: TextView
    private lateinit var progress: ProgressBar
    private lateinit var nextButton: Button

    private lateinit var optionCards: List<LinearLayout>
    private lateinit var optionTexts: List<TextView>

    private val normalColors = listOf(
        "#E4F4EC",
        "#FCE8ED",
        "#EEE8FC",
        "#FFF0DF"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pet_personality_quiz)

        questionText = findViewById(R.id.txtQuizQuestion)
        questionCount = findViewById(R.id.txtQuestionCount)
        progress = findViewById(R.id.quizProgress)
        nextButton = findViewById(R.id.btnNextQuestion)

        optionCards = listOf(
            findViewById(R.id.optionA),
            findViewById(R.id.optionB),
            findViewById(R.id.optionC),
            findViewById(R.id.optionD)
        )

        optionTexts = listOf(
            findViewById(R.id.txtOptionA),
            findViewById(R.id.txtOptionB),
            findViewById(R.id.txtOptionC),
            findViewById(R.id.txtOptionD)
        )

        findViewById<TextView>(R.id.btnQuizBack).setOnClickListener {
            finish()
        }

        optionCards.forEachIndexed { index, card ->
            card.setOnClickListener {
                selectOption(index)
            }
        }

        nextButton.setOnClickListener {

            if (selectedOption == -1) {
                Toast.makeText(
                    this,
                    "Please select an answer first.",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            saveAnswer()

            if (currentQuestion < questions.size - 1) {
                currentQuestion++
                showQuestion()
            } else {
                showResult()
            }
        }

        showQuestion()
    }

    private fun showQuestion() {

        val question = questions[currentQuestion]

        selectedOption = -1

        questionText.text = question.question

        questionCount.text =
            "${currentQuestion + 1} / ${questions.size}"

        progress.max = questions.size
        progress.progress = currentQuestion + 1

        optionTexts.forEachIndexed { index, textView ->
            textView.text = question.options[index]
        }

        optionCards.forEachIndexed { index, card ->
            card.setBackgroundColor(
                Color.parseColor(normalColors[index])
            )
        }

        nextButton.text =
            if (currentQuestion == questions.size - 1) {
                "View Result"
            } else {
                "Next Question"
            }
    }

    private fun selectOption(index: Int) {

        selectedOption = index

        optionCards.forEachIndexed { cardIndex, card ->

            val color = if (cardIndex == index) {
                "#C4E8D0"
            } else {
                normalColors[cardIndex]
            }

            card.setBackgroundColor(Color.parseColor(color))
        }
    }

    private fun saveAnswer() {

        val category = questions[currentQuestion]
            .categories[selectedOption]

        scores[category] = (scores[category] ?: 0) + 1
    }

    private fun showResult() {

        val winningCategory = scores.maxByOrNull {
            it.value
        }?.key ?: "PLAYFUL"

        val result = when (winningCategory) {

            "PLAYFUL" -> Triple(
                "PL",
                "The Playful Explorer",
                "Your pet enjoys games, toys and active play. New activities make every day interesting."
            )

            "CURIOUS" -> Triple(
                "CU",
                "The Curious Detective",
                "Your pet enjoys exploring and investigating new things. It likes to discover its surroundings."
            )

            "SOCIAL" -> Triple(
                "SO",
                "The Social Companion",
                "Your pet enjoys company and attention. Spending time with familiar people makes it happy."
            )

            "CALM" -> Triple(
                "CA",
                "The Calm Companion",
                "Your pet prefers comfort and peaceful moments. It enjoys a relaxed environment."
            )

            else -> Triple(
                "RO",
                "The Royal Boss",
                "Your pet has a confident personality and knows what it likes. It enjoys attention and comfort."
            )
        }

        val traits = when (winningCategory) {

            "PLAYFUL" -> listOf(
                "Playful",
                "Energetic",
                "Adventurous"
            )

            "CURIOUS" -> listOf(
                "Curious",
                "Observant",
                "Explorer"
            )

            "SOCIAL" -> listOf(
                "Friendly",
                "Affectionate",
                "Social"
            )

            "CALM" -> listOf(
                "Peaceful",
                "Gentle",
                "Relaxed"
            )

            else -> listOf(
                "Confident",
                "Independent",
                "Expressive"
            )
        }

        val quote = when (winningCategory) {

            "PLAYFUL" ->
                "“A little play makes every day better.”"

            "CURIOUS" ->
                "“Every day brings something new to discover.”"

            "SOCIAL" ->
                "“Happiness grows through companionship.”"

            "CALM" ->
                "“Peace and comfort make a happy day.”"

            else ->
                "“Confidence is part of every personality.”"
        }

        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL

            setPadding(
                dp(22),
                dp(22),
                dp(22),
                dp(22)
            )

            background = roundedBackground("#F7F6F0", 26)
        }

        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            addView(mainLayout)
        }

        mainLayout.addView(
            makeText(
                "QUIZ COMPLETED",
                14f,
                "#39765A",
                true,
                Gravity.CENTER
            )
        )

        val personalityCircle = TextView(this).apply {

            text = result.first
            textSize = 34f
            setTextColor(Color.parseColor("#24543D"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER

            background = roundedBackground("#E4F4EC", 100)

            layoutParams = LinearLayout.LayoutParams(
                dp(115),
                dp(115)
            ).apply {
                gravity = Gravity.CENTER
                topMargin = dp(20)
                bottomMargin = dp(18)
            }
        }

        mainLayout.addView(personalityCircle)

        mainLayout.addView(
            makeText(
                "YOUR PET'S PERSONALITY",
                12f,
                "#718074",
                true,
                Gravity.CENTER
            )
        )

        mainLayout.addView(
            makeText(
                result.second,
                25f,
                "#24543D",
                true,
                Gravity.CENTER
            ).apply {
                setPadding(
                    0,
                    dp(10),
                    0,
                    dp(14)
                )
            }
        )

        val divider = View(this).apply {

            setBackgroundColor(
                Color.parseColor("#DCE8DD")
            )

            layoutParams = LinearLayout.LayoutParams(
                dp(80),
                dp(3)
            ).apply {
                gravity = Gravity.CENTER
                bottomMargin = dp(16)
            }
        }

        mainLayout.addView(divider)

        mainLayout.addView(
            makeText(
                result.third,
                15f,
                "#45564A",
                false,
                Gravity.CENTER
            ).apply {
                setPadding(
                    dp(4),
                    0,
                    dp(4),
                    dp(18)
                )

                setLineSpacing(
                    dp(3).toFloat(),
                    1f
                )
            }
        )

        mainLayout.addView(
            makeText(
                "PERSONALITY TRAITS",
                13f,
                "#39765A",
                true,
                Gravity.CENTER
            ).apply {
                setPadding(
                    0,
                    dp(8),
                    0,
                    dp(12)
                )
            }
        )

        val traitsLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        traits.forEach { trait ->

            val badge = TextView(this).apply {

                text = trait
                textSize = 11f

                setTextColor(
                    Color.parseColor("#24543D")
                )

                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER

                setPadding(
                    dp(7),
                    dp(10),
                    dp(7),
                    dp(10)
                )

                background = roundedBackground(
                    "#E4F4EC",
                    18
                )

                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply {
                    setMargins(
                        dp(3),
                        0,
                        dp(3),
                        0
                    )
                }
            }

            traitsLayout.addView(badge)
        }

        mainLayout.addView(traitsLayout)

        val quoteCard = TextView(this).apply {

            text = quote
            textSize = 14f

            setTextColor(
                Color.parseColor("#765637")
            )

            typeface = Typeface.create(
                "sans-serif",
                Typeface.ITALIC
            )

            gravity = Gravity.CENTER

            setPadding(
                dp(14),
                dp(16),
                dp(14),
                dp(16)
            )

            background = roundedBackground(
                "#FFF0DF",
                18
            )

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(20)
                bottomMargin = dp(14)
            }
        }

        mainLayout.addView(quoteCard)

        mainLayout.addView(
            makeText(
                "This quiz is for fun and is not a professional behaviour assessment.",
                11f,
                "#89928A",
                false,
                Gravity.CENTER
            ).apply {
                setPadding(
                    dp(5),
                    dp(4),
                    dp(5),
                    dp(12)
                )
            }
        )

        val restartButton = Button(this).apply {

            text = "Retake Quiz"
            textSize = 14f
            isAllCaps = false
            setTextColor(Color.WHITE)

            backgroundTintList =
                android.content.res.ColorStateList.valueOf(
                    Color.parseColor("#39765A")
                )

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
            ).apply {
                topMargin = dp(16)
            }
        }

        mainLayout.addView(restartButton)

        val finishButton = Button(this).apply {

            text = "Finish"
            textSize = 14f
            isAllCaps = false

            setTextColor(
                Color.parseColor("#24543D")
            )

            backgroundTintList =
                android.content.res.ColorStateList.valueOf(
                    Color.parseColor("#E4F4EC")
                )

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(50)
            ).apply {
                topMargin = dp(8)
            }
        }

        mainLayout.addView(finishButton)

        val dialog = AlertDialog.Builder(this)
            .setView(scrollView)
            .setCancelable(false)
            .create()

        restartButton.setOnClickListener {
            dialog.dismiss()
            restartQuiz()
        }

        finishButton.setOnClickListener {
            dialog.dismiss()
            finish()
        }

        dialog.show()

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )

        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94).toInt(),
            (resources.displayMetrics.heightPixels * 0.88).toInt()
        )
    }

    private fun makeText(
        value: String,
        size: Float,
        color: String,
        bold: Boolean,
        gravityValue: Int
    ): TextView {

        return TextView(this).apply {

            text = value
            textSize = size

            setTextColor(
                Color.parseColor(color)
            )

            gravity = gravityValue

            if (bold) {
                typeface = Typeface.DEFAULT_BOLD
            }

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
    }

    private fun roundedBackground(
        color: String,
        radius: Int
    ): GradientDrawable {

        return GradientDrawable().apply {

            setColor(
                Color.parseColor(color)
            )

            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun dp(value: Int): Int {
        return (
                value * resources.displayMetrics.density
                ).toInt()
    }

    private fun restartQuiz() {

        currentQuestion = 0
        selectedOption = -1

        scores.keys.forEach {
            scores[it] = 0
        }

        showQuestion()
    }
}