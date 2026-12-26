package az.heytelefon.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale

private val Night = Color(0xFF080D16)
private val Panel = Color(0xFF111C2B)
private val Cyan = Color(0xFF35D9E8)
private val Blue = Color(0xFF398BFF)
private val Muted = Color(0xFF8FA5BB)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null
    private var onText: ((String) -> Unit)? = null
    private var onState: ((String) -> Unit)? = null
    private var onError: ((String) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        setContent {
            HeyTelefonScreen(
                startListening = { text, state, error ->
                    onText = text
                    onState = state
                    onError = error
                    beginListening()
                },
                speak = { say(it) }
            )
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val r = tts?.setLanguage(Locale.forLanguageTag("az-AZ")) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (r < TextToSpeech.LANG_AVAILABLE) tts?.setLanguage(Locale.forLanguageTag("tr-TR"))
        }
    }

    private fun say(message: String) {
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "heytelefon_reply")
    }

    private fun beginListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            onError?.invoke("Bu telefonda səs tanıma xidməti mövcud deyil.")
            return
        }

        recognizer?.destroy()
        // Azərbaycan dili üçün Google tanıma xidmətini seç
        val services = packageManager.queryIntentServices(Intent("android.speech.RecognitionService"), 0)
            .map { it.serviceInfo }
        val google = services.firstOrNull { it.packageName == "com.google.android.googlequicksearchbox" }
            ?: services.firstOrNull { it.packageName.startsWith("com.google") }
        recognizer = if (google != null)
            SpeechRecognizer.createSpeechRecognizer(this, android.content.ComponentName(google.packageName, google.name))
        else SpeechRecognizer.createSpeechRecognizer(this)

        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { onState?.invoke("Səni dinləyirəm…") }
            override fun onBeginningOfSpeech() { onState?.invoke("Danışırsan…") }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { onState?.invoke("Səs emal edilir…") }
            override fun onError(error: Int) {
                onState?.invoke("Dinləmə dayandı")
                onError?.invoke("Səsi tanımaq mümkün olmadı (kod $error). Yenidən yoxla.")
            }
            override fun onResults(results: Bundle?) {
                val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull().orEmpty()
                if (phrase.isNotBlank()) onText?.invoke(phrase)
                onState?.invoke("Hazıram")
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "az-AZ")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "az-AZ")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, "az-AZ")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        try {
            recognizer?.startListening(intent)
        } catch (_: Exception) {
            onError?.invoke("Mikrofonu başlatmaq mümkün olmadı.")
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun HeyTelefonScreen(
    startListening: ((String) -> Unit, (String) -> Unit, (String) -> Unit) -> Unit,
    speak: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var status by remember { mutableStateOf("Hazıram") }
    var heard by remember { mutableStateOf("Mənə toxun və danışmağa başla") }
    var reply by remember { mutableStateOf("Salam! Mən HEY TELEFON-am. Sənə necə kömək edə bilərəm?") }
    var listening by remember { mutableStateOf(false) }
    var hasPermission by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            listening = true
            startListening(
                { phrase ->
                    heard = phrase
                    listening = false
                    val answer = handleLocalCommand(context, phrase)
                    reply = answer.second
                    status = answer.first
                    speak(answer.second)
                },
                { state -> status = state },
                { error -> status = error; listening = false }
            )
        } else {
            status = "Mikrofon icazəsi verilmədi"
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Night,
            surface = Panel,
            primary = Cyan,
            secondary = Blue
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF101E31), Night, Color(0xFF070A11))))
        ) {
            Column(
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("HEY TELEFON", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("ŞƏXSİ SƏS KÖMƏKÇİN", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
                    }
                    Surface(color = Color(0xFF14283A), shape = CircleShape) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Wifi, null, tint = Cyan, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("HAZIR", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(Modifier.height(42.dp))
                Text("Salam!", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.height(7.dp))
                Text("Mənə nə etmək istədiyini de.", color = Muted, fontSize = 15.sp)

                Spacer(Modifier.weight(1f))
                VoiceOrb(listening = listening, onClick = {
                    if (ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED) {
                        listening = true
                        startListening(
                            { phrase ->
                                heard = phrase
                                listening = false
                                val answer = handleLocalCommand(context, phrase)
                                reply = answer.second
                                status = answer.first
                                speak(answer.second)
                            },
                            { state -> status = state },
                            { error -> status = error; listening = false }
                        )
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                })
                Spacer(Modifier.height(26.dp))
                Text(status.uppercase(), color = Cyan, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(14.dp))

                Surface(
                    color = Color(0xAA111E2D),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, Color(0x3335D9E8), RoundedCornerShape(22.dp))
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text("SƏN DEDİN", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(5.dp))
                        Text(heard, color = Color.White, fontSize = 15.sp)
                        Spacer(Modifier.height(15.dp))
                        Text("HEY TELEFON", color = Cyan, fontSize = 10.sp, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(5.dp))
                        Text(reply, color = Color(0xFFE4EDF7), fontSize = 15.sp, lineHeight = 22.sp)
                    }
                }

                Spacer(Modifier.height(22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickTile("Saat neçədir?", Icons.Rounded.History, Modifier.weight(1f)) {
                        val answer = handleLocalCommand(context, "saat").second
                        reply = answer; speak(answer)
                    }
                    QuickTile("Əmrlər", Icons.Rounded.GraphicEq, Modifier.weight(1f)) {
                        val answer = "De: YouTube, xəritə, parametrlər, zəng, kamera və ya saat."
                        reply = answer; speak(answer)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("İlk versiya • Lokal əmrlər + səsli cavab", color = Color(0xFF60758B), fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun VoiceOrb(listening: Boolean, onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "orb")
    val pulse by transition.animateFloat(
        initialValue = 1f, targetValue = if (listening) 1.16f else 1.06f,
        animationSpec = infiniteRepeatable(tween(if (listening) 650 else 1500), RepeatMode.Reverse),
        label = "pulse"
    )
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(236.dp)) {
        Box(Modifier.size(218.dp).scale(pulse).clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0x4435D9E8), Color(0x11398BFF), Color.Transparent))))
        Box(Modifier.size(174.dp).clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFF1C6680), Color(0xFF12314D), Color(0xFF0D1727))))
            .border(1.dp, Color(0xAA35D9E8), CircleShape))
        Box(Modifier.size(142.dp).clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFF35D9E8), Color(0xFF2876D9)))),
            contentAlignment = Alignment.Center) {
            IconButton(onClick = onClick, modifier = Modifier.fillMaxSize()) {
                Icon(Icons.Rounded.Mic, contentDescription = "Danış", tint = Color.White, modifier = Modifier.size(58.dp))
            }
        }
    }
}

@Composable
private fun QuickTile(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Color(0xFF132235), shape = RoundedCornerShape(16.dp), modifier = modifier.height(76.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Cyan, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(9.dp))
            Text(title, color = Color(0xFFDCE8F5), fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

private fun handleLocalCommand(context: android.content.Context, raw: String): Pair<String, String> {
    val text = raw.lowercase(Locale("az", "AZ")).replace("ı", "i")
    fun has(vararg w: String) = w.any { it.replace("ı", "i") in text }
    fun open(intent: Intent, ok: String): Pair<String, String> = try {
        context.startActivity(intent)
        Pair("ƏMR İCRA OLUNDU", ok)
    } catch (_: Exception) {
        Pair("XƏTA", "Bunu aça bilmədim.")
    }
    fun view(url: String) = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
    return when {
        has("youtube", "you tube", "yutub", "yutup") -> open(view("https://www.youtube.com"), "YouTube açılır.")
        has("xərit", "map", "naviqa") -> open(view("geo:0,0?q="), "Xəritə açılır.")
        has("parametr", "ayar", "tənzimləmə") -> open(Intent(android.provider.Settings.ACTION_SETTINGS), "Parametrlər açılır.")
        has("zəng", "telefonu aç", "nömrə") -> open(Intent(Intent.ACTION_DIAL), "Zəng ekranı açılır.")
        has("kamera", "şəkil çək") -> open(Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "Kamera açılır.")
        has("saat") -> Pair("SAAT", "Saat " + java.text.SimpleDateFormat("HH:mm", Locale.US).format(java.util.Date()))
        has("salam") -> Pair("SALAMLAMA", "Salam! Səni eşidirəm.")
        else -> Pair("LOKAL REJİM", "Bu əmri hələ bilmirəm: $raw")
    }
}
