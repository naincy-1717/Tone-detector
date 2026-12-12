package com.example.tonedetector

import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class ToneResult(
    val primaryTone: String,
    val confidence: String,
    val badgeColor: Color,
    val reason: String,
    val rewrite: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            ToneDetectorApp()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToneDetectorApp() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(0) } // 0 = Paste Text, 1 = Upload .txt
    var messageInput by remember { mutableStateOf("") }
    var uploadedFileName by remember { mutableStateOf("") }
    var selectedRelation by remember { mutableStateOf("Friend") }
    var result by remember { mutableStateOf<ToneResult?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val relations = listOf("Friend", "Partner", "Work / Boss", "Family")

    // Android File Picker for .txt chat exports
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            uploadedFileName = it.lastPathSegment?.substringAfterLast("/") ?: "chat_export.txt"
            val content = context.contentResolver.openInputStream(it)
                ?.bufferedReader()
                ?.use { reader -> reader.readText() }
                .orEmpty()
            messageInput = content.take(4000)
            result = null
            errorMessage = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF000000))
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(top = 52.dp, start = 20.dp, end = 20.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header: App Icon + Title
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0D0E25)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "Tone Detector Logo",
                    modifier = Modifier.size(46.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column {
                Text(
                    text = "Tone Detector",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "What did they really mean?",
                    color = Color(0xFF8E8E93),
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Input Mode Switcher (Paste Text vs Upload Chat)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF12131A))
                .padding(4.dp)
        ) {
            listOf("Paste Message", "Upload Chat (.txt)").forEachIndexed { index, title ->
                val isSelected = selectedTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) Color(0xFF232536) else Color.Transparent)
                        .clickable {
                            selectedTab = index
                            result = null
                            errorMessage = null
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (isSelected) Color.White else Color(0xFF8E8E93),
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Relationship Context Selector
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "WHO IS THIS WITH?",
                color = Color(0xFF8E8E93),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                relations.forEach { relation ->
                    val selected = selectedRelation == relation
                    FilterChip(
                        selected = selected,
                        onClick = { selectedRelation = relation },
                        label = { Text(relation, fontSize = 13.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xFF12131A),
                            labelColor = Color(0xFFAAAAAA),
                            selectedContainerColor = Color(0xFF2A214A),
                            selectedLabelColor = Color(0xFFD0BCFF)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = Color(0xFF262837),
                            selectedBorderColor = Color(0xFF8B5CF6)
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Upload Button (Shown only on Upload Chat tab)
        if (selectedTab == 1) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF12131A))
                    .border(1.dp, Color(0xFF2E3144), RoundedCornerShape(14.dp))
                    .clickable { filePickerLauncher.launch("text/plain") }
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (uploadedFileName.isEmpty()) {
                        "Tap to choose WhatsApp / chat .txt file"
                    } else {
                        "Loaded: $uploadedFileName (Tap to change)"
                    },
                    color = Color(0xFF60A5FA),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Message Input Box + Quick Sample Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MESSAGE OR THREAD",
                color = Color(0xFF8E8E93),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
            Text(
                text = "Try Sample",
                color = Color(0xFF38BDF8),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable {
                    messageInput = "Me: Are you free to talk tonight?\nThem: Sure. Whatever works for you."
                    result = null
                    errorMessage = null
                }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = messageInput,
            onValueChange = {
                messageInput = it
                result = null
                errorMessage = null
            },
            placeholder = {
                Text(
                    text = "Paste a text message or conversation here...",
                    color = Color(0xFF555768),
                    fontSize = 14.sp
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedContainerColor = Color(0xFF12131A),
                unfocusedContainerColor = Color(0xFF12131A),
                focusedBorderColor = Color(0xFF8B5CF6),
                unfocusedBorderColor = Color(0xFF262837),
                cursorColor = Color(0xFF38BDF8)
            )
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Gradient "Detect Tone" Action Button
        Button(
            onClick = {
                if (messageInput.isNotBlank() && !isLoading) {
                    isLoading = true
                    errorMessage = null
                    result = null
                    coroutineScope.launch {
                        try {
                            result = analyzeToneWithGemini(messageInput, selectedRelation)
                        } catch (e: Exception) {
                            errorMessage = e.message ?: "Something went wrong while analyzing tone."
                        } finally {
                            isLoading = false
                        }
                    }
                }
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFFEC4899), Color(0xFF8B5CF6), Color(0xFF0EA5E9))
                    )
                ),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (isLoading) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Reading between the lines...",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Text(
                    text = "Detect Tone",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Error Banner (if offline or API key missing)
        errorMessage?.let { err ->
            Spacer(modifier = Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF2A1215))
                    .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = err,
                    color = Color(0xFFFCA5A5),
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }

        // Result Card
        result?.let { tone ->
            Spacer(modifier = Modifier.height(24.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF12131A))
                    .border(1.dp, Color(0xFF262837), RoundedCornerShape(18.dp))
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(tone.badgeColor.copy(alpha = 0.2f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = tone.primaryTone,
                            color = tone.badgeColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "${tone.confidence} confidence",
                        color = Color(0xFF8E8E93),
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Why it sounds this way",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = tone.reason,
                    color = Color(0xFFB0B3C6),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Clearer / Warmer Alternative",
                    color = Color(0xFF38BDF8),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = tone.rewrite,
                    color = Color.White,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

suspend fun analyzeToneWithGemini(text: String, relation: String): ToneResult =
    withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey.contains("paste_your")) {
            throw IllegalStateException(
                "Missing GEMINI_API_KEY. Add your key in local.properties and click Sync Now in Android Studio."
            )
        }

        val endpoint = URL(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent"
        )

        val schema = JSONObject().apply {
            put("type", "OBJECT")
            put("properties", JSONObject().apply {
                put("primaryTone", JSONObject().apply {
                    put("type", "STRING")
                    put("description", "Nuanced tone label such as Warm, Passive-Aggressive, Sarcastic, Defensive, Urgent, Anxious, Casual, Dismissive, or Neutral.")
                })
                put("confidence", JSONObject().apply {
                    put("type", "STRING")
                    put("description", "Confidence percentage formatted like 91%.")
                })
                put("sentimentCategory", JSONObject().apply {
                    put("type", "STRING")
                    put("enum", JSONArray(listOf("POSITIVE", "WARNING", "NEGATIVE", "NEUTRAL")))
                    put("description", "POSITIVE for warm/supportive, WARNING for passive-aggressive/sarcastic/anxious, NEGATIVE for hostile/defensive/dismissive, NEUTRAL for direct.")
                })
                put("reason", JSONObject().apply {
                    put("type", "STRING")
                    put("description", "1 to 2 clear sentences explaining specific texting cues (punctuation, brevity, emojis, word choice) behind this tone.")
                })
                put("rewrite", JSONObject().apply {
                    put("type", "STRING")
                    put("description", "A clearer, calmer, or warmer alternative message.")
                })
            })
            put("required", JSONArray(listOf("primaryTone", "confidence", "sentimentCategory", "reason", "rewrite")))
        }

        val requestBody = JSONObject().apply {
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put(
                    "text",
                    "You are an expert in texting pragmatics and emotional subtext. " +
                            "Judge the tone of messages using the sender's relationship context, " +
                            "paying close attention to short replies, trailing periods, capitalization, slang, and emojis."
                )))
            })
            put("contents", JSONArray().put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put(
                    "text",
                    "Relationship context: $relation\n\nMessage or conversation:\n$text"
                )))
            }))
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.2)
                put("responseMimeType", "application/json")
                put("responseSchema", schema)
            })
        }

        val connection = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("x-goog-api-key", apiKey)
            connectTimeout = 15000
            readTimeout = 20000
            doOutput = true
        }

        try {
            connection.outputStream.use { os ->
                os.write(requestBody.toString().toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                val apiErr = runCatching {
                    JSONObject(responseText).getJSONObject("error").getString("message")
                }.getOrDefault("API Error ($code)")
                throw RuntimeException(apiErr)
            }

            val modelJsonText = JSONObject(responseText)
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

            val parsed = JSONObject(modelJsonText)
            val badgeColor = when (parsed.optString("sentimentCategory", "NEUTRAL")) {
                "POSITIVE" -> Color(0xFF10B981) // Green
                "WARNING" -> Color(0xFFF59E0B)  // Amber
                "NEGATIVE" -> Color(0xFFEF4444) // Red
                else -> Color(0xFF38BDF8)       // Sky Blue
            }

            ToneResult(
                primaryTone = parsed.optString("primaryTone", "Neutral"),
                confidence = parsed.optString("confidence", "85%"),
                badgeColor = badgeColor,
                reason = parsed.optString("reason", ""),
                rewrite = parsed.optString("rewrite", "")
            )
        } catch (e: java.io.IOException) {
            throw RuntimeException("Network error: Check your internet connection and try again.")
        } finally {
            connection.disconnect()
        }
    }