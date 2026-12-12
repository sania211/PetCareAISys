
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
            "Your pet discovers a new box in the living room. What happens?",
            listOf(
                "Jumps straight inside!",
                "Inspects it carefully!",
                "Ignores it like royalty!",
                "Turns it into a game!"
            ),
            listOf("PLAYFUL", "CURIOUS", "ROYAL", "SOCIAL")
        ),

        QuizQuestion(
            "A new toy appears. What does your pet do?",
            listOf(
                "Plays with it immediately",
                "Studies it first",
                "Waits for you to play",
                "Takes it to a comfy spot"
            ),
            listOf("PLAYFUL", "CURIOUS", "SOCIAL", "CALM")
        ),

        QuizQuestion(
            "Guests arrive at your home. How does your pet react?",
            listOf(
                "Greets everyone happily",
                "Observes from a distance",
                "Hides for a little while",
                "Demands everyone's attention"
            ),
            listOf("SOCIAL", "CURIOUS", "CALM", "ROYAL")
        ),

        QuizQuestion(
            "It's a sunny afternoon. What would your pet choose?",
            listOf(
                "Play outside",
                "Explore the garden",
                "Nap in a sunny spot",
                "Spend time with you"
            ),
            listOf("PLAYFUL", "CURIOUS", "CALM", "SOCIAL")
        ),

        QuizQuestion(
            "Your pet hears an unusual sound. What happens?",
            listOf(
                "Investigates the sound",
                "Looks at you first",
                "Ignores it and relaxes",
                "Runs to see what's happening"
            ),
            listOf("CURIOUS", "SOCIAL", "CALM", "PLAYFUL")
        ),

        QuizQuestion(
            "Your pet discovers a new place. What's the move?",
            listOf(
                "Explores every corner",
                "Peeks around carefully",
                "Finds a comfy place",
                "Invites you to join"
            ),
            listOf("PLAYFUL", "CURIOUS", "CALM", "SOCIAL")
        ),

        QuizQuestion(
            "It's time for a little celebration. What makes your pet happiest?",
            listOf(
                "A fun adventure",
                "A new toy to investigate",
                "A favourite play session",
                "A peaceful cuddle"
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
                    "Please select an answer first!",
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
                "See My Pet's Personality"
            } else {
                "Next Question  ➜"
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

    // BEAUTIFUL PERSONALITY RESULT

    private fun showResult() {

        val winningCategory = scores.maxByOrNull {
            it.value
        }?.key ?: "PLAYFUL"

        val result = when (winningCategory) {

            "PLAYFUL" -> Triple(
                "🐶🎾",
                "The Playful Explorer",
                "Your pet is a little bundle of energy and happiness! " +
                        "Every toy is an adventure, every box is a playground, " +
                        "and every day is a chance for a new game."
            )

            "CURIOUS" -> Triple(
                "🦊🔍",
                "The Curious Detective",
                "Nothing escapes those curious eyes! Your pet loves " +
                        "discovering new things, investigating sounds, " +
                        "and exploring the little mysteries of everyday life."
            )

            "SOCIAL" -> Triple(
                "🐱💚",
                "The Social Superstar",
                "Your pet's favourite place is wherever the people are! " +
                        "Full of affection and companionship, your pet " +
                        "makes every ordinary moment feel special."
            )

            "CALM" -> Triple(
                "🐼☁️",
                "The Cuddle Champion",
                "Peace, comfort and cosy moments are your pet's speciality! " +
                        "Your little companion knows how to enjoy the quiet " +
                        "side of life and make relaxation an art."
            )

            else -> Triple(
                "🦁👑",
                "The Royal Boss",
                "Your pet knows exactly what it wants! With a royal attitude " +
                        "and a big personality, your companion deserves " +
                        "the best seat, the best treats and lots of love."
            )
        }

        val traits = when (winningCategory) {

            "PLAYFUL" -> listOf(
                "🎾 Playful",
                "⚡ Energetic",
                "🌈 Adventurous"
            )

            "CURIOUS" -> listOf(
                "🔍 Curious",
                "🧠 Smart",
                "🌍 Explorer"
            )

            "SOCIAL" -> listOf(
                "💚 Friendly",
                "🐾 Loving",
                "🤝 Social"
            )

            "CALM" -> listOf(
                "☁️ Peaceful",
                "🌸 Gentle",
                "😴 Relaxed"
            )

            else -> listOf(
                "👑 Confident",
                "✨ Special",
                "💎 Royal"
            )
        }

        val quote = when (winningCategory) {

            "PLAYFUL" ->
                "“Life is better with a little playtime!”"

            "CURIOUS" ->
                "“Every little thing has a story to discover!”"

            "SOCIAL" ->
                "“Happiness is spending time together!”"

            "CALM" ->
                "“Keep calm, stay cosy and enjoy life!”"

            else ->
                "“I don't follow the rules. I make them!”"
        }

        // Main result layout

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

        // Quiz completed heading

        mainLayout.addView(
            makeText(
                "🎉  QUIZ COMPLETED  🎉",
                13f,
                "#39765A",
                true,
                Gravity.CENTER
            )
        )

        // Personality emoji circle

        val emojiCircle = TextView(this).apply {

            text = result.first

            textSize = 42f

            gravity = Gravity.CENTER

            background = roundedBackground("#E4F4EC", 100)

            layoutParams = LinearLayout.LayoutParams(
                dp(135),
                dp(135)
            ).apply {

                gravity = Gravity.CENTER

                topMargin = dp(20)

                bottomMargin = dp(18)
            }
        }

        mainLayout.addView(emojiCircle)

        // Small decorative heading

        mainLayout.addView(
            makeText(
                "✨ YOUR PET IS ONE OF A KIND ✨",
                11f,
                "#B58B63",
                true,
                Gravity.CENTER
            )
        )

        // Personality heading

        mainLayout.addView(
            makeText(
                "YOUR PET'S PERSONALITY IS...",
                12f,
                "#718074",
                true,
                Gravity.CENTER
            )
        )

        // Personality name

        mainLayout.addView(
            makeText(
                result.second,
                27f,
                "#24543D",
                true,
                Gravity.CENTER
            ).apply {

                setPadding(
                    0,
                    dp(10),
                    0,
                    dp(12)
                )
            }
        )

        // Divider

        val divider = View(this).apply {

            setBackgroundColor(
                Color.parseColor("#DCE8DD")
            )

            layoutParams = LinearLayout.LayoutParams(
                dp(90),
                dp(3)
            ).apply {

                gravity = Gravity.CENTER

                bottomMargin = dp(16)
            }
        }

        mainLayout.addView(divider)

        // Personality description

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
                    dp(4).toFloat(),
                    1f
                )
            }
        )

        // Personality traits heading

        mainLayout.addView(
            makeText(
                "✨ PERSONALITY TRAITS ✨",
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

        // Personality traits badges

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
                    dp(9),
                    dp(10),
                    dp(9),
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

        // Quote card

        val quoteCard = TextView(this).apply {

            text = quote

            textSize = 15f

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
                dp(18),
                dp(14),
                dp(18)
            )

            background = roundedBackground(
                "#FFF0DF",
                18
            )

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {

                topMargin = dp(22)

                bottomMargin = dp(14)
            }
        }

        mainLayout.addView(quoteCard)

        // Closing message

        mainLayout.addView(
            makeText(
                "Your pet is one of a kind! Keep discovering, " +
                        "loving and making beautiful memories together. 🐾",
                13f,
                "#657168",
                false,
                Gravity.CENTER
            ).apply {

                setPadding(
                    dp(5),
                    dp(4),
                    dp(5),
                    dp(16)
                )
            }
        )

        // Disclaimer

        mainLayout.addView(
            makeText(
                "Note: This is a fun personality quiz, not a " +
                        "professional behaviour assessment.",
                10f,
                "#89928A",
                false,
                Gravity.CENTER
            )
        )

        // Retake button

        val restartButton = Button(this).apply {

            text = "🔄  Retake Quiz"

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

                topMargin = dp(20)
            }
        }

        mainLayout.addView(restartButton)

        // Finish button

        val finishButton = Button(this).apply {

            text = "Finish  ✓"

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

        // Result dialog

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

    // TextView helper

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

    // Rounded background helper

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

    // DP helper

    private fun dp(value: Int): Int {

        return (
                value * resources.displayMetrics.density
                ).toInt()
    }

    // Restart quiz

    private fun restartQuiz() {

        currentQuestion = 0

        selectedOption = -1

        scores.keys.forEach {
            scores[it] = 0
        }

        showQuestion()
    }
}
