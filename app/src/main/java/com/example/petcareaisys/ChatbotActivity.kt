
package com.example.petcareaisys

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import kotlinx.coroutines.launch

class ChatbotActivity : AppCompatActivity() {

    private lateinit var chatContainer: LinearLayout
    private lateinit var chatScrollView: ScrollView
    private lateinit var edtMessage: EditText
    private lateinit var btnSend: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContentView(R.layout.activity_chatbot)

        val root = findViewById<LinearLayout>(R.id.chatRoot)

        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->

            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )

            val keyboard = insets.getInsets(
                WindowInsetsCompat.Type.ime()
            )

            view.setPadding(
                view.paddingLeft,
                systemBars.top,
                view.paddingRight,
                maxOf(systemBars.bottom, keyboard.bottom)
            )

            insets
        }

        ViewCompat.requestApplyInsets(root)

        chatContainer = findViewById(R.id.chatContainer)
        chatScrollView = findViewById(R.id.chatScrollView)
        edtMessage = findViewById(R.id.edtMessage)
        btnSend = findViewById(R.id.btnSend)

        val model = Firebase.ai(
            backend = GenerativeBackend.googleAI()
        ).generativeModel("gemini-4-hydrogen")

        val chat = model.startChat()

        btnSend.setOnClickListener {

            val message = edtMessage.text.toString().trim()

            if (message.isEmpty()) {
                edtMessage.error = "Please enter your question"
                return@setOnClickListener
            }

            edtMessage.text.clear()

            btnSend.isEnabled = false
            btnSend.text = "Thinking..."
            btnSend.alpha = 0.6f

            addMessage("You", message, true)

            val loadingMessage = addMessage(
                "PetCare AI",
                "Thinking... Please wait",
                false
            )

            scrollToBottom()

            lifecycleScope.launch {

                try {

                    val prompt = """
                        You are PetCare AI, a professional assistant
                        specialized in cat and dog care.

                        YOUR RESPONSIBILITIES:
                        - Pet nutrition and feeding guidance.
                        - Grooming, hygiene and daily routines.
                        - General vaccination information.
                        - General pet wellness.
                        - Helpful guidance for pet owners.

                        RESPONSE FORMATTING:
                        - Start with a clear heading.
                        - Use **bold text** for important points.
                        - Use bullet points for lists.
                        - Use numbered steps for instructions.
                        - Use short paragraphs.
                        - Keep answers friendly and simple.
                        - Avoid unnecessarily long introductions.

                        SAFETY RULES:
                        - Never diagnose diseases.
                        - Never prescribe medicines or dosages.
                        - For illness or injury, recommend a qualified veterinarian.
                        - For emergencies, advise immediate veterinary help.
                        - Do not invent medical facts.

                        SCOPE:
                        If a question is unrelated to pets,
                        politely explain that you specialize
                        in cat and dog care.

                        You are not a replacement for a veterinarian.

                        User question: $message
                    """.trimIndent()

                    val response = chat.sendMessage(prompt)

                    val answer = response.text

                    loadingMessage.text = "🐾 PetCare AI"

                    if (answer.isNullOrBlank()) {
                        loadingMessage.text =
                            "PetCare AI\n\nNo response received. Please try again."
                    } else {
                        loadingMessage.append(formatResponse(answer))
                    }

                } catch (e: Exception) {

                    Log.e(
                        "PetCareChatbot",
                        "Gemini request failed",
                        e
                    )

                    loadingMessage.text =
                        "PetCare AI\n\nError: ${e.message ?: e.javaClass.simpleName}"

                } finally {

                    btnSend.isEnabled = true
                    btnSend.text = "Send  ➤"
                    btnSend.alpha = 1f

                    scrollToBottom()
                }
            }
        }
    }

    private fun addMessage(
        sender: String,
        message: String,
        isUser: Boolean
    ): TextView {

        val textView = TextView(this)

        textView.text = if (isUser) {
            message
        } else {
            "$sender\n\n$message"
        }

        textView.textSize = 15f
        textView.setTextColor(Color.parseColor("#263D31"))
        textView.setPadding(17, 14, 17, 14)
        textView.setLineSpacing(4f, 1f)

        val background = GradientDrawable()
        background.cornerRadius = 24f

        background.setColor(
            if (isUser) {
                Color.parseColor("#DCEFE3")
            } else {
                Color.WHITE
            }
        )

        textView.background = background

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        params.setMargins(4, 8, 4, 8)

        params.gravity = if (isUser) {
            Gravity.END
        } else {
            Gravity.START
        }

        textView.layoutParams = params

        textView.maxWidth =
            (resources.displayMetrics.widthPixels * 0.82f).toInt()

        if (!isUser) {
            textView.setTypeface(null, Typeface.NORMAL)
        }

        chatContainer.addView(textView)

        return textView
    }

    private fun formatResponse(response: String): CharSequence {

        var formatted = response
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

        formatted = formatted.replace(
            Regex("^### (.+)$", RegexOption.MULTILINE),
            "<br/><big><b>$1</b></big><br/>"
        )

        formatted = formatted.replace(
            Regex("^## (.+)$", RegexOption.MULTILINE),
            "<br/><big><b>$1</b></big><br/>"
        )

        formatted = formatted.replace(
            Regex("^# (.+)$", RegexOption.MULTILINE),
            "<br/><big><b>$1</b></big><br/>"
        )

        formatted = formatted.replace(
            Regex("\\*\\*(.+?)\\*\\*"),
            "<b>$1</b>"
        )

        formatted = formatted.replace(
            Regex("^[-*] (.+)$", RegexOption.MULTILINE),
            "•  $1"
        )

        formatted = formatted.replace(
            Regex("^(\\d+)\\. (.+)$", RegexOption.MULTILINE),
            "<b>$1.</b> $2"
        )

        formatted = formatted.replace("\n", "<br/>")

        return android.text.Html.fromHtml(
            formatted,
            android.text.Html.FROM_HTML_MODE_LEGACY
        )
    }

    private fun scrollToBottom() {
        chatScrollView.post {
            chatScrollView.fullScroll(View.FOCUS_DOWN)
        }
    }
}
