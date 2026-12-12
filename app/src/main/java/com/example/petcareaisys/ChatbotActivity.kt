
package com.example.petcareaisys

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Html
import android.util.Log
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ChatbotActivity : AppCompatActivity() {

    private lateinit var chatContainer: LinearLayout
    private lateinit var chatScrollView: ScrollView
    private lateinit var edtMessage: EditText
    private lateinit var btnSend: Button

    private lateinit var btnMenu: Button
    private lateinit var btnNewChat: Button
    private lateinit var btnHeaderNewChat: Button

    private lateinit var sidebarPanel: LinearLayout
    private lateinit var pinnedChatContainer: LinearLayout
    private lateinit var recentChatContainer: LinearLayout

    private lateinit var model: GenerativeModel
    private var chat: Chat? = null

    private val auth by lazy {
        FirebaseAuth.getInstance()
    }

    private val firestore by lazy {
        FirebaseFirestore.getInstance()
    }

    private var currentSessionId: String? = null
    private var isLoading = false

    private data class ChatMessage(
        val role: String,
        val text: String
    )

    private fun sessionsCollection() =
        firestore.collection("users")
            .document(auth.currentUser?.uid ?: "")
            .collection("chatSessions")

    // ==========================================
    // ON CREATE
    // ==========================================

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

        // Main views
        chatContainer = findViewById(R.id.chatContainer)
        chatScrollView = findViewById(R.id.chatScrollView)
        edtMessage = findViewById(R.id.edtMessage)
        btnSend = findViewById(R.id.btnSend)

        // Sidebar views
        btnMenu = findViewById(R.id.btnMenu)
        btnNewChat = findViewById(R.id.btnNewChat)
        btnHeaderNewChat = findViewById(R.id.btnHeaderNewChat)

        sidebarPanel = findViewById(R.id.sidebarPanel)
        pinnedChatContainer =
            findViewById(R.id.pinnedChatContainer)

        recentChatContainer =
            findViewById(R.id.recentChatContainer)

        if (auth.currentUser == null) {

            Toast.makeText(
                this,
                "Please login to use PawPal AI.",
                Toast.LENGTH_LONG
            ).show()

            finish()
            return
        }

        // Firebase Gemini model
        model = Firebase.ai(
            backend = GenerativeBackend.googleAI()
        ).generativeModel("gemini-4-hydrogen")

        chat = model.startChat()

        // Send message
        btnSend.setOnClickListener {
            sendMessage()
        }

        // Sidebar new chat
        btnNewChat.setOnClickListener {
            startNewChat()
            sidebarPanel.visibility = View.GONE
        }

        // Header new chat
        btnHeaderNewChat.setOnClickListener {
            startNewChat()
            sidebarPanel.visibility = View.GONE
        }

        // Open / close sidebar
        btnMenu.setOnClickListener {

            sidebarPanel.visibility =
                if (sidebarPanel.visibility == View.VISIBLE) {
                    View.GONE
                } else {
                    View.VISIBLE
                }

            if (sidebarPanel.visibility == View.VISIBLE) {
                refreshSidebar()
            }
        }

        refreshSidebar()
    }

    // ==========================================
    // SEND MESSAGE
    // ==========================================

    private fun sendMessage() {

        if (isLoading) return

        val message = edtMessage.text.toString().trim()

        if (message.isEmpty()) {
            edtMessage.error = "Please enter your question"
            return
        }

        edtMessage.text.clear()

        isLoading = true

        btnSend.isEnabled = false
        btnSend.text = "Thinking..."
        btnSend.alpha = 0.6f

        addMessage("You", message, true)

        val loadingMessage = addMessage(
            "🐾 PawPal AI",
            "Thinking... Please wait 💭",
            false
        )

        scrollToBottom()

        lifecycleScope.launch {

            try {

                val sessionId = ensureSession(message)

                saveMessage(
                    sessionId,
                    "user",
                    message
                )

                // Friendly PawPal AI prompt with emojis
                val prompt = """
                    You are PawPal AI, a friendly, professional and helpful
                    assistant specialized in cat and dog care.

                    YOUR PERSONALITY:
                    - Be warm, friendly, caring and approachable.
                    - Talk naturally like a helpful pet-care companion.
                    - Make conversations enjoyable and engaging.
                    - Use a little fun and light humor when appropriate.
                    - Never sound robotic or overly formal.

                    YOUR RESPONSIBILITIES:
                    - Pet nutrition and feeding guidance.
                    - Grooming, hygiene and daily routines.
                    - General vaccination information.
                    - General pet wellness.
                    - Helpful guidance for pet owners.

                    EMOJI STYLE:
                    - Use relevant emojis naturally throughout your answers.
                    - Use 🐶 for dog-related topics.
                    - Use 🐱 for cat-related topics.
                    - Use 🐾, ❤️ and 🏡 for general pet-care topics.
                    - Use 🥗, 🍗 and 🥕 for food and nutrition.
                    - Use 🛁 and 🧼 for grooming and hygiene.
                    - Use 💉 for vaccination information.
                    - Use 💧 for hydration.
                    - Use ⚠️ for important warnings.
                    - Use 💡 for helpful tips.
                    - Use ✅ for useful recommendations.
                    - Use 🎉 or 🌟 occasionally for positive moments.
                    - Do not add emojis to every sentence.
                    - Avoid excessive or distracting emojis.
                    - Choose emojis that match the actual topic.

                    RESPONSE FORMATTING:
                    - Start with a friendly heading with a relevant emoji.
                    - Use **bold text** for important points.
                    - Use bullet points for lists.
                    - Use numbered steps for instructions.
                    - Use short and readable paragraphs.
                    - Highlight important tips with 💡.
                    - Highlight safety warnings with ⚠️.
                    - Keep answers clear, simple and easy to understand.
                    - Avoid unnecessarily long introductions.
                    - End naturally with a friendly sentence when appropriate.

                    EXAMPLE RESPONSE STYLE:

                    🐱 **Healthy Food for Cats**

                    Here are some suitable food options:

                    - 🍗 Properly cooked chicken.
                    - 🥣 Complete and balanced cat food.
                    - 💧 Always provide fresh drinking water.

                    💡 **Helpful Tip:**
                    Introduce new foods gradually and avoid foods
                    that may be harmful to cats.

                    ❤️ Keep your little friend healthy and happy!

                    SAFETY RULES:
                    - Never diagnose diseases.
                    - Never prescribe medicines or dosages.
                    - For illness or injury, recommend a qualified veterinarian.
                    - For emergencies, advise immediate veterinary help.
                    - Do not invent medical facts.
                    - Make it clear that general information is not
                      a substitute for professional veterinary care.

                    SCOPE:
                    If a question is unrelated to pets,
                    politely explain that you specialize
                    in cat and dog care.

                    You are not a replacement for a veterinarian.

                    User question: $message
                """.trimIndent()

                val response = chat!!.sendMessage(prompt)
                val answer = response.text

                if (answer.isNullOrBlank()) {

                    loadingMessage.text =
                        "🐾 PawPal AI\n\nNo response received. Please try again."

                } else {

                    loadingMessage.text = "🐾 PawPal AI\n\n"
                    loadingMessage.append(formatResponse(answer))

                    saveMessage(
                        sessionId,
                        "model",
                        answer
                    )
                }

            } catch (e: Exception) {

                Log.e(
                    "PetCareChatbot",
                    "Chat request failed",
                    e
                )

                loadingMessage.text =
                    "🐾 PawPal AI\n\nSomething went wrong. Please check your connection and try again. ⚠️"

                Toast.makeText(
                    this@ChatbotActivity,
                    "Unable to complete your request. Please try again.",
                    Toast.LENGTH_LONG
                ).show()

            } finally {

                isLoading = false

                btnSend.isEnabled = true
                btnSend.text = "Send  ➤"
                btnSend.alpha = 1f

                scrollToBottom()
                refreshSidebar()
            }
        }
    }

    // ==========================================
    // CREATE CHAT SESSION
    // ==========================================

    private suspend fun ensureSession(
        firstMessage: String
    ): String {

        val existingId = currentSessionId

        if (existingId != null) {
            return existingId
        }

        val document = sessionsCollection().document()

        val title = firstMessage
            .replace("\n", " ")
            .take(45)

        withContext(Dispatchers.IO) {

            Tasks.await(
                document.set(
                    mapOf(
                        "title" to title,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                        "isPinned" to false,
                        "messages" to emptyList<Map<String, Any>>()
                    )
                )
            )
        }

        currentSessionId = document.id

        refreshSidebar()

        return document.id
    }

    // ==========================================
    // SAVE MESSAGE
    // ==========================================

    private suspend fun saveMessage(
        sessionId: String,
        role: String,
        message: String
    ) {

        val messageData = mapOf(
            "role" to role,
            "text" to message,
            "createdAt" to System.currentTimeMillis()
        )

        withContext(Dispatchers.IO) {

            Tasks.await(
                sessionsCollection()
                    .document(sessionId)
                    .update(
                        mapOf(
                            "messages" to FieldValue.arrayUnion(messageData),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
            )
        }

        refreshSidebar()
    }

    // ==========================================
    // NEW CHAT
    // ==========================================

    private fun startNewChat() {

        if (isLoading) {

            Toast.makeText(
                this,
                "Please wait for the current response.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        currentSessionId = null
        chat = model.startChat()

        chatContainer.removeAllViews()

        showWelcomeMessage()

        edtMessage.setText("")

        Toast.makeText(
            this,
            "New chat started!",
            Toast.LENGTH_SHORT
        ).show()
    }

    // ==========================================
    // WELCOME MESSAGE
    // ==========================================

    private fun showWelcomeMessage() {

        val welcome = TextView(this)

        welcome.text =
            "Hello! 👋\n\nI'm PawPal AI, your pet care assistant. 🐾 I can help with cat and dog nutrition, grooming, vaccination information and everyday care.\n\nWhat would you like to know about your pet today? 🐶🐱"

        welcome.textSize = 15f
        welcome.setTextColor(Color.parseColor("#263D31"))
        welcome.setPadding(17, 17, 17, 17)
        welcome.setLineSpacing(4f, 1f)

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        params.setMargins(4, 8, 4, 12)

        welcome.layoutParams = params

        val background = GradientDrawable()
        background.cornerRadius = 24f
        background.setColor(Color.WHITE)

        welcome.background = background

        chatContainer.addView(welcome)
    }

    // ==========================================
    // REFRESH SIDEBAR
    // ==========================================

    private fun refreshSidebar() {

        if (!::pinnedChatContainer.isInitialized) return
        if (auth.currentUser == null) return

        lifecycleScope.launch {

            try {

                val snapshot = withContext(Dispatchers.IO) {

                    Tasks.await(
                        sessionsCollection()
                            .orderBy(
                                "updatedAt",
                                Query.Direction.DESCENDING
                            )
                            .get()
                    )
                }

                pinnedChatContainer.removeAllViews()
                recentChatContainer.removeAllViews()

                for (document in snapshot.documents) {

                    val title = document.getString("title")
                        ?: "New Conversation"

                    val pinned =
                        document.getBoolean("isPinned") ?: false

                    val row = TextView(this@ChatbotActivity)

                    row.text = if (pinned) {
                        "📌  $title"
                    } else {
                        "💬  $title"
                    }

                    row.textSize = 14f
                    row.setTextColor(Color.parseColor("#263D31"))
                    row.setPadding(14, 13, 14, 13)

                    val background = GradientDrawable()
                    background.setColor(Color.parseColor("#F7F6F0"))
                    background.cornerRadius = 14f

                    row.background = background

                    val params = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )

                    params.setMargins(3, 3, 3, 3)
                    row.layoutParams = params

                    // Open conversation
                    row.setOnClickListener {

                        loadConversation(document.id)

                        sidebarPanel.visibility = View.GONE
                    }

                    // Long press options
                    row.setOnLongClickListener {

                        showConversationOptions(
                            document.id,
                            title,
                            pinned
                        )

                        true
                    }

                    if (pinned) {
                        pinnedChatContainer.addView(row)
                    } else {
                        recentChatContainer.addView(row)
                    }
                }

            } catch (e: Exception) {

                Log.e(
                    "PetCareChatbot",
                    "Sidebar refresh failed",
                    e
                )

                Toast.makeText(
                    this@ChatbotActivity,
                    "Unable to load chat history.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // ==========================================
    // CHAT OPTIONS
    // ==========================================

    private fun showConversationOptions(
        sessionId: String,
        title: String,
        isPinned: Boolean
    ) {

        val options = arrayOf(
            "Rename",
            if (isPinned) "Unpin" else "Pin",
            "Delete"
        )

        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(options) { _, which ->

                when (which) {

                    0 -> renameConversation(
                        sessionId,
                        title
                    )

                    1 -> togglePin(
                        sessionId,
                        !isPinned
                    )

                    2 -> deleteConversation(sessionId)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ==========================================
    // RENAME CHAT
    // ==========================================

    private fun renameConversation(
        sessionId: String,
        oldTitle: String
    ) {

        val editText = EditText(this)

        editText.setText(oldTitle)
        editText.setSelection(editText.text.length)

        AlertDialog.Builder(this)
            .setTitle("Rename conversation")
            .setView(editText)
            .setPositiveButton("Save") { _, _ ->

                val newTitle = editText.text.toString().trim()

                if (newTitle.isBlank()) {

                    Toast.makeText(
                        this,
                        "Title cannot be empty.",
                        Toast.LENGTH_SHORT
                    ).show()

                } else {

                    sessionsCollection()
                        .document(sessionId)
                        .update(
                            "title",
                            newTitle,
                            "updatedAt",
                            FieldValue.serverTimestamp()
                        )
                        .addOnSuccessListener {

                            Toast.makeText(
                                this,
                                "Conversation renamed.",
                                Toast.LENGTH_SHORT
                            ).show()

                            refreshSidebar()
                        }
                        .addOnFailureListener { e ->

                            Log.e(
                                "PetCareChatbot",
                                "Rename failed",
                                e
                            )

                            Toast.makeText(
                                this,
                                "Could not rename conversation.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ==========================================
    // PIN / UNPIN CHAT
    // ==========================================

    private fun togglePin(
        sessionId: String,
        pin: Boolean
    ) {

        sessionsCollection()
            .document(sessionId)
            .update(
                "isPinned",
                pin,
                "updatedAt",
                FieldValue.serverTimestamp()
            )
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    if (pin) "Chat pinned." else "Chat unpinned.",
                    Toast.LENGTH_SHORT
                ).show()

                refreshSidebar()
            }
            .addOnFailureListener { e ->

                Log.e(
                    "PetCareChatbot",
                    "Pin update failed",
                    e
                )

                Toast.makeText(
                    this,
                    "Could not update pin status.",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    // ==========================================
    // DELETE CHAT
    // ==========================================

    private fun deleteConversation(sessionId: String) {

        AlertDialog.Builder(this)
            .setTitle("Delete conversation?")
            .setMessage(
                "This conversation will be permanently deleted."
            )
            .setPositiveButton("Delete") { _, _ ->

                sessionsCollection()
                    .document(sessionId)
                    .delete()
                    .addOnSuccessListener {

                        if (currentSessionId == sessionId) {
                            startNewChat()
                        }

                        Toast.makeText(
                            this,
                            "Conversation deleted.",
                            Toast.LENGTH_SHORT
                        ).show()

                        refreshSidebar()
                    }
                    .addOnFailureListener { e ->

                        Log.e(
                            "PetCareChatbot",
                            "Delete failed",
                            e
                        )

                        Toast.makeText(
                            this,
                            "Could not delete conversation.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ==========================================
    // LOAD OLD CONVERSATION
    // ==========================================

    private fun loadConversation(sessionId: String) {

        if (isLoading) return

        lifecycleScope.launch {

            try {

                val document = withContext(Dispatchers.IO) {

                    Tasks.await(
                        sessionsCollection()
                            .document(sessionId)
                            .get()
                    )
                }

                if (!document.exists()) {

                    Toast.makeText(
                        this@ChatbotActivity,
                        "Conversation not found.",
                        Toast.LENGTH_SHORT
                    ).show()

                    return@launch
                }

                val rawMessages =
                    document.get("messages") as? List<*>
                        ?: emptyList<Any>()

                val messages = rawMessages.mapNotNull { item ->

                    val data = item as? Map<*, *>
                        ?: return@mapNotNull null

                    val role = data["role"] as? String
                        ?: return@mapNotNull null

                    val text = data["text"] as? String
                        ?: return@mapNotNull null

                    ChatMessage(role, text)
                }

                currentSessionId = sessionId

                chatContainer.removeAllViews()

                if (messages.isEmpty()) {

                    showWelcomeMessage()
                    chat = model.startChat()

                    return@launch
                }

                messages.forEach { item ->

                    when (item.role) {

                        "user" -> addMessage(
                            "You",
                            item.text,
                            true
                        )

                        "model" -> {

                            val bubble = addMessage(
                                "🐾 PawPal AI",
                                "",
                                false
                            )

                            bubble.append(
                                formatResponse(item.text)
                            )
                        }
                    }
                }

                // Restore previous conversation as context
                val transcript = buildString {

                    append(
                        "The following is the previous conversation. " +
                                "Use it as context for the next user message.\n\n"
                    )

                    messages.forEach { item ->

                        if (item.role == "user") {
                            append("User: ${item.text}\n\n")
                        } else {
                            append("Assistant: ${item.text}\n\n")
                        }
                    }

                    append("Continue the conversation naturally.")
                }

                chat = model.startChat(
                    history = listOf(
                        content(role = "user") {
                            text(transcript)
                        }
                    )
                )

                scrollToBottom()
                refreshSidebar()

                Toast.makeText(
                    this@ChatbotActivity,
                    "Conversation restored!",
                    Toast.LENGTH_SHORT
                ).show()

            } catch (e: Exception) {

                Log.e(
                    "PetCareChatbot",
                    "Conversation restore failed",
                    e
                )

                Toast.makeText(
                    this@ChatbotActivity,
                    "Unable to restore this conversation.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // ==========================================
    // MESSAGE BUBBLES
    // ==========================================

    private fun addMessage(
        sender: String,
        message: String,
        isUser: Boolean
    ): TextView {

        val textView = TextView(this)

        textView.text = if (isUser) {
            message
        } else {
            if (message.isEmpty()) {
                "$sender\n\n"
            } else {
                "$sender\n\n$message"
            }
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

    // ==========================================
    // FORMAT AI RESPONSE
    // ==========================================

    private fun formatResponse(
        response: String
    ): CharSequence {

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

        return Html.fromHtml(
            formatted,
            Html.FROM_HTML_MODE_LEGACY
        )
    }

    // ==========================================
    // SCROLL TO BOTTOM
    // ==========================================

    private fun scrollToBottom() {

        chatScrollView.post {
            chatScrollView.fullScroll(View.FOCUS_DOWN)
        }
    }
}
