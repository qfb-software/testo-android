package com.example.tablet_app

import com.qfoodbeverage.qtesto.R
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text as MaterialText
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.tablet_app.data.Branch
import com.example.tablet_app.data.ChecklistForm
import com.example.tablet_app.data.FormField
import com.example.tablet_app.data.FormDraft
import com.example.tablet_app.data.CompletedSubmission
import com.example.tablet_app.data.isVisible
import com.example.tablet_app.data.isShiftOpen
import com.example.tablet_app.data.availableShifts
import com.example.tablet_app.data.TrainingDocument
import com.example.tablet_app.ui.TabletState
import com.example.tablet_app.ui.TabletViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.io.File
import java.util.Calendar
import java.util.Locale

private val Ink = Color(0xFF26211B)
private val Gold = Color(0xFF8A5B17)
private val GoldLight = Color(0xFFD4A34A)
private val LocalTabletEnglish = staticCompositionLocalOf { false }
private val englishUiText = mapOf(
    "Formlar" to "Forms", "Eğitim" to "Training", "Çıkış" to "Log out",
    "Ekran bulunamadı" to "Screen not found", "Günlük kontrol,\ntam zamanında." to "Daily checks,\nright on time.",
    "Şube operasyonlarına devam etmek için giriş yapın." to "Sign in to continue branch operations.",
    "Şube seçin" to "Select a branch", "E-posta" to "Email", "Şifre" to "Password", "Giriş yap" to "Sign in",
    "Tamamlanan formlar" to "Completed forms", "Gönderilmiş cevapları görüntüleyin" to "View submitted answers",
    "Tarih filtresi" to "Date filter", "Tarih seç" to "Select date",
    "TAMAMLANANLAR" to "COMPLETED", "Bir form seçerek sorularını yanıtlayın." to "Choose a form to answer its questions.",
    "Form ekle" to "Add form", "Kapat" to "Close", "Gönderiliyor…" to "Submitting…",
    "Formlara dön" to "Back to forms", "Taslağı kaydet" to "Save draft", "Ürün seçin" to "Select a product",
    "Ürün adı" to "Product name", "Ürün adını yazın" to "Enter the product name", "Ürün listesinden seç" to "Choose from product list",
    "Listede kayıtlı ürün bulunmuyor." to "No products are in the list.", "＋ Listede olmayan ürünü elle gir" to "＋ Enter an unlisted product",
    "Ölçüm şeklini seçin" to "Select a measurement method", "Açıklama (isteğe bağlı)" to "Notes (optional)",
    "Bu soruyla ilgili notunuzu yazın" to "Add a note about this question", "Ölçüm değerini girin" to "Enter the measurement",
    "Yanıtınızı yazın" to "Enter your answer", "Cevabınız" to "Your answer", "Cevabınız *" to "Your answer *",
    "İsteğe bağlı" to "Optional", "Zorunlu soru" to "Required question", "Kritik değer" to "Critical value",
    "Uyarı: değer belirlenen sınırın dışında." to "Warning: value is outside the configured range.",
    "Form bulunamadı" to "Form not found", "Taslak bulunamadı" to "Draft not found", "Gönderim bulunamadı" to "Submission not found",
    "Form bulunmuyor" to "No forms available", "Formu tamamla" to "Complete form", "Vardiya bekleniyor" to "Waiting for shift",
    "Formları yenile" to "Refresh forms", "Şubeyi ve formları yenile" to "Refresh branch and forms", "Kategorilere dön" to "Back to categories",
    "Liste yenilenmiş olabilir. Yenileyip tekrar deneyin." to "The list may have changed. Refresh and try again.",
    "Tüm vardiyalardaki formları görmek için vardiya filtresini temizleyin." to "Clear the shift filter to see forms from all shifts.",
    "Zorunlu veya serbest formları yeni bir kayıt olarak başlatın." to "Start required or optional forms as a new entry.",
    "Gönderim kaydı korunuyor; formun cevap alanları boş kaydedilmiş." to "The submission is kept; the form answers were saved as empty.",
    "Görüntüleme" to "View only", "İşlem devam ediyor" to "In progress", "Tamamlandı" to "Completed",
    "Yanıt yok" to "No answer", "Yanıtlar kaydedildi" to "Answers saved", "Kayıt vardiya başlangıcını bekliyor" to "Waiting for the shift to start",
    "Bu gönderimde cevap bulunmuyor" to "This submission has no answers", "Gönderim saati yok" to "No submission time",
    "Tüm vardiyalar" to "All shifts", "Tüm vardiyaları göster" to "Show all shifts",
    "EĞİTİM VE STANDARTLAR" to "TRAINING AND STANDARDS", "Eğitim kütüphanesi" to "Training library",
    "Şubeniz için yayınlanan el kitapları ve görsel yönergeler." to "Manuals and visual guides published for your branch.",
    "Henüz yayınlanmış bir kaynak yok." to "No published resources yet.",
    "Yayınlanan PDF, Word ve görsel yönergeler burada görünür." to "Published PDF, Word, and image guides appear here.",
    "KONTROL KATEGORİSİ" to "CHECKLIST CATEGORY", "KATEGORİDEKİ FORMLAR" to "FORMS IN THIS CATEGORY",
    "1. Vardiya" to "Shift 1", "2. Vardiya" to "Shift 2", "Vardiya belirtilmedi" to "Shift not specified",
    "Taslak" to "Draft", "Serbest" to "Optional", "Zorunlu" to "Required",
    "Bu vardiyaya atanmış form bulunmuyor." to "No forms are assigned to this shift.",
    "Diğer vardiyaları görmek için vardiya filtresini değiştirin." to "Change the shift filter to view other shifts.",
    "Yönetim panelinden bu şubeye form atayın." to "Assign forms to this branch from the admin panel.",
    "Gönderilen formlar burada cevaplarıyla birlikte listelenir." to "Submitted forms and answers are listed here.",
    "Form listesinden yeni bir taslak başlatın." to "Start a new draft from the form list.",
    "Önceki vardiyadaki cevaplardan devam edin · bitiş saati bekleniyor" to "Continue from the previous shift · waiting for end time",
    "Bitiş tarih ve saatini seçin" to "Select an end date and time", "Tarih seçin" to "Select a date",
    "Tarih ve saat seçin" to "Select date and time",
    "Şube planı yenilenmiş olabilir. Geri dönüp listeyi yenileyin." to "The branch plan may have changed. Go back and refresh the list.",
    "Form Tasarımcısı > Şube planı bölümünden şubeye form atayın. Taslak formlar onaylanmadan tablette görünmez." to "Assign forms in Form Designer > Branch Plan. Draft forms appear on the tablet after approval.",
)

private fun localizedUiText(text: String, english: Boolean): String {
    if (!english) return text
    when (text.trim().lowercase(Locale.forLanguageTag("tr-TR"))) {
        "evet" -> return "Yes"
        "hayır" -> return "No"
    }
    englishUiText[text]?.let { return it }
    if (text.matches(Regex("\\d+ açık"))) return text.removeSuffix(" açık") + " open"
    if (text.startsWith("Ölçüm şekli: ")) return "Measurement method: " + text.removePrefix("Ölçüm şekli: ")
    if (text.startsWith("Açıklama: ")) return "Notes: " + text.removePrefix("Açıklama: ")
    if (text.startsWith("Önlem: ")) return "Action: " + text.removePrefix("Önlem: ")
    if (text.startsWith("Belge açılamadı: ")) return "Could not open document: " + text.removePrefix("Belge açılamadı: ")
    if (text.endsWith(" için henüz form atanmamış.")) return "No forms have been assigned to " + text.removeSuffix(" için henüz form atanmamış.") + "."
    if (text.startsWith("Eksik soruya git (")) return "Go to missing question (" + text.removePrefix("Eksik soruya git (")
    if (text.contains(" soru") && (text.contains("taslak") || text.contains("yeni kayıt"))) {
        return text.replace("Serbest", "Optional").replace("Zorunlu", "Required")
            .replace(" soru", " questions").replace("taslak", "draft").replace("yeni kayıt", "new entry")
            .replace("tamamlanan", "completed").replace("yeni draft oluştur", "create a new draft")
    }
    if (text.contains(" saatleri dışında. Kendi saatleri başladığında form girişi açılır.")) {
        return text.replace(" saatleri dışında. Kendi saatleri başladığında form girişi açılır.", " is outside its hours. Form entry opens when its hours begin.")
    }
    return text
}

@Composable
private fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    val displayed = localizedUiText(text, LocalTabletEnglish.current)
    MaterialText(text = displayed, modifier = modifier, color = color, fontSize = fontSize, fontWeight = fontWeight,
        textAlign = textAlign, lineHeight = lineHeight, letterSpacing = letterSpacing, maxLines = maxLines,
        overflow = overflow, style = style)
}
private val Paper = Color(0xFFF7F4EE)
private val Line = Color(0xFFE3DCCF)
private val Mist = Color(0xFFF0EADF)
private val Sand = Color(0xFFF5E8CF)
private val ContentMaxWidth = 1120.dp

@Serializable
private sealed interface AppRoute : NavKey

@Serializable
private data object HomeRoute : AppRoute

@Serializable
private data class CategoryRoute(val category: String) : AppRoute

@Serializable
private data object CompletedFormsRoute : AppRoute

@Serializable
private data class CompletedSubmissionRoute(val formId: Long, val submissionId: Long, val date: String) : AppRoute

@Serializable
private data class FormRoute(
    val formId: Long,
    val draftId: String? = null,
    val allowRepeat: Boolean = false,
    val submissionId: Long? = null,
) : AppRoute

private data class CategoryFormRow(
    val form: ChecklistForm,
    val submission: CompletedSubmission? = null,
    val draft: FormDraft? = null,
    val key: String,
)

@Serializable
private data object GuideRoute : AppRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TestoTheme { TestoApp() } }
    }
}

@Composable
private fun TestoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Gold,
            onPrimary = Color.White,
            secondary = GoldLight,
            background = Paper,
            surface = Color.White,
            onSurface = Ink,
            outline = Line,
            error = Color(0xFF9F3D36),
        ),
        content = content,
    )
}

@Composable
private fun TestoApp(viewModel: TabletViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val backStack = rememberNavBackStack(HomeRoute)
    val lifecycleOwner = LocalLifecycleOwner.current
    val editingForm = backStack.lastOrNull() is FormRoute

    LaunchedEffect(lifecycleOwner, state.token, state.branch?.id, editingForm) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (!editingForm) viewModel.refreshIfShiftBoundaryChanged()
            while (state.token != null && state.branch != null && !editingForm) {
                kotlinx.coroutines.delay(60_000)
                viewModel.refreshIfShiftBoundaryChanged()
            }
        }
    }

    if (state.booting) {
        FullscreenLoading()
        return
    }
    if (state.token == null) {
        CompositionLocalProvider(LocalTabletEnglish provides state.isEnglish) {
            LoginScreen(
                busy = state.busy,
                error = state.error,
                onLogin = viewModel::login,
                onClearError = viewModel::clearMessages,
            )
        }
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 900
    var activeTab by rememberSaveable { mutableStateOf("forms") }
    BackHandler(enabled = backStack.size > 1) { backStack.removeLastOrNull() }

    CompositionLocalProvider(LocalTabletEnglish provides state.isEnglish) {
    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            AppTopBar(
                branch = state.branch,
                branches = state.branches,
                userName = state.user?.name.orEmpty(),
                isEnglish = state.isEnglish,
                onLanguage = viewModel::selectLanguage,
                onBranch = { branch ->
                    activeTab = "forms"
                    backStack.clear()
                    backStack.add(HomeRoute)
                    viewModel.changeBranch(branch)
                },
                onRefresh = viewModel::refreshBranchData,
                onLogout = viewModel::logout,
            )
        },
        bottomBar = {
            if (!wide) {
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(
                        selected = activeTab == "forms",
                        onClick = { activeTab = "forms"; backStack.clear(); backStack.add(HomeRoute) },
                        icon = { Icon(Icons.Outlined.CheckCircle, null) },
                        label = { Text("Formlar") },
                    )
                    NavigationBarItem(
                        selected = activeTab == "guide",
                        onClick = { activeTab = "guide"; backStack.clear(); backStack.add(GuideRoute); viewModel.loadDocuments() },
                        icon = { Icon(Icons.Outlined.Info, null) },
                        label = { Text("Eğitim") },
                    )
                }
            }
        },
    ) { padding ->
        Row(Modifier.fillMaxSize().padding(padding)) {
            if (wide) {
                NavigationRail(containerColor = Color.White) {
                    NavigationRailItem(
                        selected = activeTab == "forms",
                        onClick = { activeTab = "forms"; backStack.clear(); backStack.add(HomeRoute) },
                        icon = { Icon(Icons.Outlined.CheckCircle, null) },
                        label = { Text("Formlar") },
                    )
                    NavigationRailItem(
                        selected = activeTab == "guide",
                        onClick = { activeTab = "guide"; backStack.clear(); backStack.add(GuideRoute); viewModel.loadDocuments() },
                        icon = { Icon(Icons.Outlined.Info, null) },
                        label = { Text("Eğitim") },
                    )
                    Spacer(Modifier.weight(1f))
                    NavigationRailItem(
                        selected = false,
                        onClick = viewModel::logout,
                        icon = { Icon(Icons.Outlined.Info, null) },
                        label = { Text("Çıkış") },
                    )
                }
            }
            Box(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxSize()) {
                    if (state.error != null || state.notice != null) {
                        MessageBanner(
                            text = state.error ?: state.notice.orEmpty(),
                            isError = state.error != null,
                            onClose = viewModel::clearMessages,
                        )
                    }
                    if (state.loading) {
                        LinearLoading()
                    }
                    Box(Modifier.fillMaxSize()) {
                        NavDisplay(
                        backStack = backStack,
                        onBack = { backStack.removeLastOrNull() },
                        entryProvider = { key ->
                            when (key) {
                            is HomeRoute -> NavEntry(key) {
                                HomeScreen(
                                    state = state,
                                    wide = wide,
                                    onRefresh = viewModel::refreshBranchData,
                                    onShift = viewModel::selectShift,
                                    onCategory = { backStack.add(CategoryRoute(it)) },
                                    onCompletedForms = {
                                        backStack.add(CompletedFormsRoute)
                                        viewModel.loadCompletedForms(state.date)
                                    },
                                )
                            }
                            is CompletedFormsRoute -> NavEntry(key) {
                                CompletedFormsScreen(
                                    state = state,
                                    wide = wide,
                                    onBack = { backStack.removeLastOrNull() },
                                    onDate = viewModel::loadCompletedForms,
                                    onSubmission = { form, submission ->
                                        backStack.add(CompletedSubmissionRoute(form.id, submission.id, state.completedDate))
                                    },
                                )
                            }
                            is CompletedSubmissionRoute -> NavEntry(key) {
                                val form = state.completedForms.firstOrNull { it.id == key.formId }?.localized(state.isEnglish)
                                val submission = form?.submissions?.firstOrNull { it.id == key.submissionId }
                                if (form != null && submission != null) {
                                    CompletedFormScreen(
                                        form = form,
                                        submission = submission,
                                        date = key.date,
                                        wide = wide,
                                        onBack = { backStack.removeLastOrNull() },
                                    )
                                } else {
                                    EmptyState("Gönderim bulunamadı", "Liste yenilenmiş olabilir. Tarihi yeniden seçip tekrar deneyin.", Icons.Outlined.Info)
                                }
                            }
                            is CategoryRoute -> NavEntry(key) {
                                val route = key
                                CategoryScreen(
                                    state = state,
                                    category = route.category,
                                    wide = wide,
                                    onBack = { backStack.removeLastOrNull() },
                                    onRefresh = viewModel::refreshBranchData,
                                    onForm = { form, draft ->
                                        val selectedDraft = draft ?: viewModel.createDraft(form, allowRepeat = true)
                                        if (selectedDraft != null) {
                                            viewModel.beginForm(form, selectedDraft.id)
                                            backStack.add(FormRoute(form.id, selectedDraft.id, selectedDraft.allowRepeat))
                                        }
                                    },
                                    onContinue = { form, submission ->
                                        val draft = viewModel.createDraft(form, allowRepeat = true, sourceSubmission = submission)
                                        if (draft != null) {
                                            viewModel.beginForm(form, draft.id)
                                            backStack.add(FormRoute(form.id, draft.id, draft.allowRepeat))
                                        }
                                    },
                                    onSubmission = { form, submission -> backStack.add(FormRoute(form.id, submissionId = submission.id)) },
                                )
                            }
                            is FormRoute -> NavEntry(key) {
                                val route = key
                                val form = state.forms.firstOrNull { it.id == route.formId }?.localized(state.isEnglish)
                                val submission = route.submissionId?.let { id -> form?.submissions?.firstOrNull { it.id == id } }
                                if (form == null) {
                                    EmptyState(
                                        title = "Form bulunamadı",
                                        message = "Şube planı yenilenmiş olabilir. Geri dönüp listeyi yenileyin.",
                                        icon = Icons.Outlined.Info,
                                    )
                                } else if (route.submissionId != null) {
                                    if (submission != null) {
                                        CompletedFormScreen(
                                            form = form,
                                            submission = submission,
                                            date = state.date,
                                            wide = wide,
                                            onBack = { backStack.removeLastOrNull() },
                                        )
                                    } else {
                                        EmptyState(title = "Gönderim bulunamadı", message = "Liste yenilenmiş olabilir. Yenileyip tekrar deneyin.", icon = Icons.Outlined.Info)
                                    }
                                } else {
                                    val draftId = route.draftId
                                    if (draftId == null) {
                                        EmptyState(title = "Taslak bulunamadı", message = "Form listesinden yeni bir taslak başlatın.", icon = Icons.Outlined.Info)
                                    } else {
                                        FormScreen(
                                            form = form,
                                            state = state,
                                            wide = wide,
                                            onBack = { viewModel.pauseForm(); backStack.removeLastOrNull() },
                                            onAnswer = { field, value -> viewModel.answer(form, draftId, field, value) },
                                            onNote = { field, value -> viewModel.updateNote(form, draftId, field, value) },
                                            onSaveDraft = { viewModel.saveDraft(form, draftId) },
                                            onSubmit = {
                                                scope.launch {
                                                    if (viewModel.submit(form, draftId, route.allowRepeat)) backStack.removeLastOrNull()
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                            is GuideRoute -> NavEntry(key) {
                                GuideScreen(
                                    documents = state.documents,
                                    onRefresh = viewModel::loadDocuments,
                                    onOpen = { document ->
                                        scope.launch {
                                            val downloaded = viewModel.downloadDocument(document) ?: return@launch
                                            runCatching {
                                                val folder = File(context.cacheDir, "training").apply { mkdirs() }
                                                val safeName = document.fileName.substringAfterLast('/').ifBlank { "egitim-belgesi" }
                                                val file = File(folder, safeName)
                                                file.writeBytes(downloaded.first)
                                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                                                val intent = Intent(Intent.ACTION_VIEW)
                                                    .setDataAndType(uri, downloaded.second ?: document.mimeType)
                                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                context.startActivity(intent)
                                            }.onFailure {
                                                viewModel.clearMessages()
                                                android.widget.Toast.makeText(context, "Belge açılamadı: ${it.message}", android.widget.Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                )
                            }
                            else -> NavEntry(key) { Text("Ekran bulunamadı") }
                            }
                        },
                        )
                    }
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBar(
    branch: Branch?,
    branches: List<Branch>,
    userName: String,
    isEnglish: Boolean,
    onLanguage: (Boolean) -> Unit,
    onBranch: (Branch) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = Gold)
                Spacer(Modifier.width(8.dp))
                Box {
                    TextButton(onClick = { expanded = true }, modifier = Modifier.widthIn(max = 360.dp)) {
                        Text(
                            branch?.name ?: "Şube seçin",
                            color = Ink,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        branches.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item.name) },
                                onClick = { expanded = false; onBranch(item) },
                            )
                        }
                    }
                }
                if (branch?.isInternational == true) {
                    Spacer(Modifier.width(8.dp))
                    LanguageSelector(isEnglish = isEnglish, onLanguage = onLanguage)
                }
            }
        },
        actions = {
            IconButton(onClick = onRefresh) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Şubeyi ve formları yenile", tint = Gold)
            }
            Text(userName, color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp))
            TextButton(onClick = onLogout) { Text("Çıkış", color = Ink) }
        },
    )
}

@Composable
private fun LanguageSelector(isEnglish: Boolean, onLanguage: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .selectableGroup()
            .clip(RoundedCornerShape(50))
            .background(Mist)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf("TR" to false, "EN" to true).forEach { (label, english) ->
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 40.dp, minHeight = 36.dp)
                    .selectable(
                        selected = isEnglish == english,
                        role = Role.RadioButton,
                        onClick = { onLanguage(english) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (isEnglish == english) Gold else Color.Transparent)
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    color = if (isEnglish == english) Color.White else Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun LoginScreen(
    busy: Boolean,
    error: String?,
    onLogin: (String, String) -> Unit,
    onClearError: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    Surface(color = Paper, modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().fillMaxHeight()
                    .verticalScroll(rememberScrollState()).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.qtesto_logo),
                    contentDescription = "QSafeCheck logosu",
                    modifier = Modifier.size(176.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text("Günlük kontrol,\ntam zamanında.", color = Ink, fontSize = 34.sp, fontWeight = FontWeight.Bold, lineHeight = 40.sp)
                Spacer(Modifier.height(10.dp))
                Text("Şube operasyonlarına devam etmek için giriş yapın.", color = Color.Gray, fontSize = 15.sp)
                Spacer(Modifier.height(28.dp))
                if (error != null) MessageBanner(error, isError = true, onClose = onClearError)
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("E-posta") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Şifre") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { onLogin(email, password) },
                    enabled = !busy && email.isNotBlank() && password.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                    else Text("Giriş yap", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    state: TabletState,
    wide: Boolean,
    onRefresh: () -> Unit,
    onShift: (String?) -> Unit,
    onCategory: (String) -> Unit,
    onCompletedForms: () -> Unit,
) {
    val shifts = state.forms.availableShifts().sorted()
    val visibleForms = state.forms.map { it.localized(state.isEnglish) }.filter { form -> form.isAvailableForShift(state.selectedShift) }
        .map { form -> form.copy(completed = form.isCompletedForShift(state.selectedShift)) }
    val categories = visibleForms.groupBy(ChecklistForm::category).toSortedMap()
    val completed = visibleForms.count(ChecklistForm::completed)
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = if (wide) 34.dp else 18.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 26.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                val index = shifts.indexOf(state.selectedShift)
                TextButton(onClick = { if (shifts.isNotEmpty()) onShift(shifts[(index - 1 + shifts.size).coerceAtLeast(0) % shifts.size]) }) { Text("‹", fontSize = 30.sp) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(state.selectedShift ?: "Tüm vardiyalar", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    val shiftHours = state.selectedShift?.let { state.branch?.shiftSchedule?.get(it) }
                    Text(
                        if (shiftHours == null) state.date else "${state.date} · ${shiftHours.start}–${shiftHours.end}",
                        color = Color.Gray,
                        fontSize = 14.sp,
                    )
                }
                TextButton(onClick = { if (shifts.isNotEmpty()) onShift(shifts[(index + 1) % shifts.size]) }) { Text("›", fontSize = 30.sp) }
            }
        }
        item {
            val completedCount = state.forms.sumOf { form -> form.submissions.count { !form.isOpenEndSubmission(it) } }
            ElevatedCard(
                onClick = onCompletedForms,
                colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Color(0xFF2F7548))
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text("Tamamlanan formlar", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Text("Gönderilmiş cevapları görüntüleyin", color = Color.Gray, fontSize = 13.sp)
                    }
                    Text(completedCount.toString(), color = Color(0xFF2F7548), fontWeight = FontWeight.Bold)
                    Text("  ›", color = Color.Gray, fontSize = 22.sp)
                }
            }
        }
        if (visibleForms.isNotEmpty()) {
            items(categories.entries.toList(), key = { it.key }) { (category, forms) ->
                val requiredForms = forms.filter { !it.optional || it.completed }
                val done = requiredForms.count(ChecklistForm::completed)
                CategoryCard(category, requiredForms.size, requiredForms.size - done, done) { onCategory(category) }
            }
        } else {
            item {
                EmptyState(
                    title = if (state.forms.isEmpty()) "${state.branch?.name ?: "Bu şube"} için henüz form atanmamış." else "Bu vardiyada form bulunmuyor.",
                    message = if (state.forms.isEmpty()) "Form Tasarımcısı > Şube planı bölümünden şubeye form atayın. Taslak formlar onaylanmadan tablette görünmez." else "Tüm vardiyalardaki formları görmek için vardiya filtresini temizleyin.",
                    icon = Icons.Outlined.CheckCircle,
                    action = if (state.forms.isNotEmpty()) "Tüm vardiyaları göster" else null,
                    onAction = if (state.forms.isNotEmpty()) ({ onShift(null) }) else null,
                )
            }
        }

    }
}

@Composable
private fun CompletedFormsScreen(
    state: TabletState,
    wide: Boolean,
    onBack: () -> Unit,
    onDate: (String) -> Unit,
    onSubmission: (ChecklistForm, CompletedSubmission) -> Unit,
) {
    val context = LocalContext.current
    val completed = state.completedForms.map { it.localized(state.isEnglish) }.flatMap { form ->
        form.submissions.filterNot(form::isOpenEndSubmission).distinctBy(CompletedSubmission::id).map { form to it }
    }.sortedByDescending { (_, submission) -> submission.submittedAt.orEmpty() }
    val completedByCategory = completed.groupBy { it.first.category.ifBlank { "Genel" } }.toSortedMap()
    val branchTimeZone = java.util.TimeZone.getTimeZone(state.branch?.timezone ?: "Europe/Istanbul")
    val selectedCalendar = remember(state.completedDate, state.branch?.timezone) {
        Calendar.getInstance(branchTimeZone).apply {
            state.completedDate.split('-').mapNotNull(String::toIntOrNull).takeIf { it.size == 3 }?.let { parts ->
                set(parts[0], parts[1] - 1, parts[2], 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }
    }
    val latestCalendar = Calendar.getInstance(branchTimeZone)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Geri") }
            Column(Modifier.weight(1f)) {
                Text("TAMAMLANANLAR", color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Tamamlanan formlar", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
            Text(completed.size.toString(), color = Color(0xFF2F7548), fontWeight = FontWeight.Bold)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("Tarih filtresi", color = Color.Gray, fontSize = 12.sp)
                Text(state.completedDate, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = {
                    DatePickerDialog(
                        context,
                        { _, year, month, day -> onDate("%04d-%02d-%02d".format(Locale.ROOT, year, month + 1, day)) },
                        selectedCalendar.get(Calendar.YEAR),
                        selectedCalendar.get(Calendar.MONTH),
                        selectedCalendar.get(Calendar.DAY_OF_MONTH),
                    ).apply {
                        datePicker.maxDate = latestCalendar.timeInMillis
                    }.show()
                },
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Tarih seç")
            }
        }
        HorizontalDivider(color = Line)
        if (state.completedLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Gold)
            }
        } else if (completed.isEmpty()) {
            EmptyState("Tamamlanan form yok", "Gönderilen formlar burada cevaplarıyla birlikte listelenir.", Icons.Outlined.CheckCircle)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = if (wide) 34.dp else 18.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                completedByCategory.forEach { (category, entries) ->
                    item(key = "completed-category-${state.completedDate}-$category") {
                        Text(
                            category,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
                            color = Gold,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    itemsIndexed(entries, key = { _, item -> "completed-${state.completedDate}-${item.first.id}-${item.second.id}" }) { index, (form, submission) ->
                        FormCard(
                            formTitle = "${index + 1}. ${form.title}",
                            subtitle = "${submission.shift ?: "Vardiya belirtilmedi"} · ${submission.submittedAt?.replace('T', ' ')?.take(16) ?: "Saat bilgisi yok"}",
                            icon = Icons.Outlined.CheckCircle,
                            status = firstAnswerSummary(form, submission) ?: "Tamamlandı",
                            enabled = true,
                            onClick = { onSubmission(form, submission) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryScreen(
    state: TabletState,
    category: String,
    wide: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onForm: (ChecklistForm, FormDraft?) -> Unit,
    onContinue: (ChecklistForm, CompletedSubmission) -> Unit,
    onSubmission: (ChecklistForm, CompletedSubmission) -> Unit,
) {
    val filtered = state.forms.map { it.localized(state.isEnglish) }.filter { form ->
        form.category == category && form.isAvailableForShift(state.selectedShift)
    }.map { form -> form.copy(completed = form.isCompletedForShift(state.selectedShift)) }
    val visible = filtered.flatMap { form ->
        val isCarryForm = form.fields.any { it.type == "end" }
        val carryShiftSelected = state.selectedShift in listOf("1. Vardiya", "2. Vardiya")
        val allSubmissions = if (isCarryForm && carryShiftSelected) {
            form.submissions.filter { it.shift in listOf("1. Vardiya", "2. Vardiya") }.map { it.copy(shift = state.selectedShift) }.distinctBy(CompletedSubmission::id)
        } else {
            form.submissions.filter { state.selectedShift == null || it.shift == state.selectedShift }
        }
        val submissions = allSubmissions
            .filter { submission -> form.isOpenEndSubmission(submission) }
            .filterNot { submission -> form.drafts.any { it.sourceSubmissionId == submission.id } }
        val openCarryIds = form.openCarrySubmissions().mapTo(mutableSetOf(), CompletedSubmission::id)
        val drafts = when {
            isCarryForm && carryShiftSelected -> form.drafts.filter {
                it.sourceSubmissionId in openCarryIds ||
                    (it.sourceSubmissionId == null && (it.shift == null || it.shift == state.selectedShift))
            }
            else -> form.drafts.filter { state.selectedShift == null || it.shift == null || it.shift == state.selectedShift }
        }
        buildList {
            drafts.forEach { draft -> add(CategoryFormRow(form, draft = draft, key = "draft-${draft.id}")) }
            // Submission IDs from the legacy `submissions_by_shift` fallback are
            // generated per form, so the same negative ID can appear on several
            // forms. Include the form ID to keep LazyColumn keys globally unique.
            submissions.forEach { submission -> add(CategoryFormRow(form, submission = submission, key = "submission-${form.id}-${submission.id}")) }
            if (allSubmissions.isEmpty() && drafts.isEmpty() && (!form.optional || (carryShiftSelected && form.openCarrySubmissions().isNotEmpty()))) add(CategoryFormRow(form, key = "form-${form.id}"))
        }
    }
    val available = filtered
    val selectedShiftOpen = state.selectedShift?.let { state.branch?.isShiftOpen(it) } ?: true
    val selectedShiftClosedMessage = "${state.selectedShift ?: "Bu vardiya"} saatleri dışında. Kendi saatleri başladığında form girişi açılır."
    val categoryStatusMessage = if (selectedShiftOpen) {
        "${visible.count { it.submission != null && it.form.isOpenEndSubmission(it.submission) }} işlemde · ${visible.count { it.draft != null }} taslak · tamamlananlar ayrı"
    } else {
        selectedShiftClosedMessage
    }
    var showOptional by rememberSaveable(category) { mutableStateOf(false) }
    if (showOptional) {
        OptionalFormsDialog(
            category = category,
            forms = if (selectedShiftOpen) available else emptyList(),
            selectedShift = state.selectedShift,
            onDismiss = { showOptional = false },
            onSelect = { form -> showOptional = false; onForm(form, null) },
        )
    }
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = if (wide) 30.dp else 14.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kategorilere dön") }
                Column(Modifier.weight(1f)) {
                    Eyebrow("KONTROL KATEGORİSİ")
                    Text(category, color = Ink, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                }
                IconButton(onClick = onRefresh) { Icon(Icons.Outlined.Refresh, "Formları yenile", tint = Gold) }
            }
            Text(
                text = categoryStatusMessage,
                modifier = Modifier.fillMaxWidth().padding(start = 48.dp, top = 4.dp, end = 4.dp),
                color = if (selectedShiftOpen) Gold else Color(0xFF9A6335),
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
            )
        }
        HorizontalDivider(color = Line)
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = if (wide) 34.dp else 18.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Eyebrow("KATEGORİDEKİ FORMLAR")
                Text("Bir form seçerek sorularını yanıtlayın.", color = Color.Gray, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
            }
            if (visible.isEmpty()) {
                item { EmptyState("Bu kategoride form yok", "Vardiya filtresini kontrol edip listeyi yenileyin.", Icons.Outlined.Info, action = "Yenile", onAction = onRefresh) }
            }
            items(visible, key = CategoryFormRow::key) { row ->
                val rowNumber = visible.indexOf(row) + 1
                when {
                    row.submission != null -> {
                        val submission = row.submission
                        val submittedAt = submission.submittedAt?.replace('T', ' ')?.take(16) ?: "Gönderim saati yok"
                        val ongoing = row.form.isOpenEndSubmission(submission)
                        val lockedBeforeShift = !selectedShiftOpen
                        FormCard(
                            formTitle = "$rowNumber. ${row.form.title}",
                            subtitle = if (lockedBeforeShift && ongoing) selectedShiftClosedMessage else "${submission.shift ?: "Vardiya belirtilmedi"} · $submittedAt · ${submission.user ?: "Kullanıcı bilgisi yok"}",
                            icon = if (ongoing) Icons.Outlined.Info else Icons.Outlined.CheckCircle,
                            status = if (lockedBeforeShift && ongoing) "Görüntüleme" else if (ongoing) "İşlem devam ediyor" else firstAnswerSummary(row.form, submission) ?: "Tamamlandı",
                            enabled = true,
                            onClick = {
                                if (lockedBeforeShift && ongoing) onSubmission(row.form, submission)
                                else if (ongoing) onContinue(row.form, submission)
                                else onSubmission(row.form, submission)
                            },
                        )
                    }
                    row.draft != null -> {
                        val draft = row.draft
                        val createdAt = draft.createdAt.toLongOrNull()?.let { java.text.SimpleDateFormat("dd.MM HH:mm", Locale.forLanguageTag("tr-TR")).format(java.util.Date(it)) } ?: ""
                        val source = draft.sourceSubmissionId?.let { id -> row.form.submissions.firstOrNull { it.id == id } }
                        val ongoing = source?.let(row.form::isOpenEndSubmission) == true
                        val lockedBeforeShift = !selectedShiftOpen
                        FormCard(
                            formTitle = "$rowNumber. ${row.form.title}",
                            subtitle = if (lockedBeforeShift) selectedShiftClosedMessage else if (ongoing) "${draft.shift ?: "Vardiya"} · mevcut cevaplardan devam edin" else "${draft.shift ?: "Vardiya seçilmedi"} · Taslak${if (createdAt.isNotBlank()) " · $createdAt" else ""}",
                            icon = Icons.Outlined.Info,
                            status = if (lockedBeforeShift) "Vardiya bekleniyor" else if (ongoing) "İşlem devam ediyor" else "Taslak",
                            enabled = !lockedBeforeShift || ongoing,
                            onClick = {
                                if (lockedBeforeShift) {
                                    source?.let { onSubmission(row.form, it.copy(shift = state.selectedShift ?: it.shift)) }
                                }
                                else onForm(row.form, draft)
                            },
                        )
                    }
                    else -> {
                        val carrying = state.selectedShift in listOf("1. Vardiya", "2. Vardiya") && row.form.openCarrySubmissions().isNotEmpty()
                        val lockedBeforeShift = !selectedShiftOpen
                        FormCard(
                            formTitle = "$rowNumber. ${row.form.title}",
                            subtitle = if (lockedBeforeShift) selectedShiftClosedMessage else if (carrying) "Önceki vardiyadaki cevaplardan devam edin · bitiş saati bekleniyor" else "${row.form.fields.size} soru · yeni kayıt",
                            icon = Icons.Outlined.Info,
                            status = if (lockedBeforeShift) "Vardiya bekleniyor" else if (carrying) "İşlem devam ediyor" else "Açık",
                            enabled = !lockedBeforeShift,
                            onClick = {
                                if (lockedBeforeShift) row.form.openCarrySubmissions().firstOrNull()?.let { onSubmission(row.form, it) }
                                else if (carrying) row.form.openCarrySubmissions().firstOrNull()?.let { onContinue(row.form, it) }
                                else if (lockedBeforeShift) Unit
                                else onForm(row.form, null)
                            },
                        )
                    }
                }
            }
        }
    }
    androidx.compose.material3.FloatingActionButton(onClick = { if (selectedShiftOpen) showOptional = true }, modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp), containerColor = if (selectedShiftOpen) Gold else Color.Gray, contentColor = Color.White) { Text("+", fontSize = 32.sp) }
    }
}

@Composable
private fun OptionalFormsDialog(
    category: String,
    forms: List<ChecklistForm>,
    selectedShift: String?,
    onDismiss: () -> Unit,
    onSelect: (ChecklistForm) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp),
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            tonalElevation = 2.dp,
        ) {
            Column(Modifier.fillMaxWidth().padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(13.dp), color = Mist) {
                        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Text("+", fontSize = 28.sp, color = Gold, fontWeight = FontWeight.Medium)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Form ekle", color = Ink, fontWeight = FontWeight.Bold, fontSize = 21.sp)
                        Text(category, color = Color.Gray, fontSize = 13.sp)
                    }
                    TextButton(onClick = onDismiss) { Text("Kapat", color = Gold) }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    if (forms.isEmpty()) "Bu vardiyaya atanmış form bulunmuyor." else "Zorunlu veya serbest formları yeni bir kayıt olarak başlatın.",
                    color = Color(0xFF756B5C), fontSize = 14.sp, lineHeight = 20.sp,
                )
                if (forms.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(forms, key = ChecklistForm::id) { form ->
                            Surface(
                                onClick = { onSelect(form) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF6F8F8),
                                border = BorderStroke(1.dp, Line),
                            ) {
                                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(form.title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp)
                                        Spacer(Modifier.height(4.dp))
                                        val count = selectedShift?.let { form.submissionCountByShift[it] ?: 0 }
                                            ?: form.submissionCountByShift.values.sum()
                                        Text("${if (form.optional) "Serbest" else "Zorunlu"}  ·  ${form.fields.size} soru  ·  ${form.drafts.size} taslak${if (count > 0) " · $count tamamlanan" else ""} · yeni taslak oluştur", color = Color(0xFF807565), fontSize = 12.sp)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text("›", color = Gold, fontSize = 25.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedFormScreen(
    form: ChecklistForm,
    submission: CompletedSubmission,
    date: String,
    wide: Boolean,
    onBack: () -> Unit,
) {
    val visibleFields = form.fields.filter { it.isVisible(submission.answers, form.fields) }
    val ongoing = form.isOpenEndSubmission(submission)
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = if (wide) 26.dp else 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Formlara dön") }
            Column(Modifier.weight(1f)) {
                Eyebrow("${submission.shift ?: "Vardiya"}  ·  $date")
                Text(form.title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Surface(color = Color(0xFFF6EBD7), shape = RoundedCornerShape(30.dp)) {
                Text(if (ongoing) "İşlem devam ediyor" else "Tamamlandı", Modifier.padding(horizontal = 12.dp, vertical = 7.dp), color = Gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        HorizontalDivider(color = Line)
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = if (wide) 34.dp else 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Surface(color = Color(0xFFFAF5EA), shape = RoundedCornerShape(14.dp)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (ongoing) Icons.Outlined.Info else Icons.Outlined.CheckCircle, contentDescription = null, tint = Gold)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(if (ongoing) "Kayıt vardiya başlangıcını bekliyor" else "Yanıtlar kaydedildi", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(submission.submittedAt?.replace('T', ' ')?.take(16) ?: "${visibleFields.size} soru", color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                }
            }
            if (submission.answers.isEmpty()) {
                item { EmptyState(title = "Bu gönderimde cevap bulunmuyor", message = "Gönderim kaydı korunuyor; formun cevap alanları boş kaydedilmiş.", icon = Icons.Outlined.Info) }
            } else {
                items(visibleFields, key = FormField::id) { field ->
                    val answer = submission.answers[field.id]
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Line),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(field.label, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp)
                            val answerText = when (answer) {
                                true -> "Evet"
                                false -> "Hayır"
                                null, "" -> "Yanıt yok"
                                is String -> field.sourceOptions.indexOf(answer).takeIf { it >= 0 }?.let { field.options.getOrNull(it) } ?: answer
                                else -> answer.toString()
                            }
                            Text(
                                answerText + if (answer != null && answer != "" && answer !is Boolean) field.unit?.let { " $it" }.orEmpty() else "",
                                color = if (answer == null || answer == "") Color.Gray else Ink,
                                fontSize = 15.sp,
                                lineHeight = 21.sp,
                            )
                            submission.measurementMethods[field.id]?.let { method ->
                                Text("Ölçüm şekli: $method", color = Color(0xFF6F6250), fontSize = 12.sp)
                            }
                            submission.notes[field.id]?.takeIf(String::isNotBlank)?.let { note ->
                                Text("Açıklama: $note", color = Color(0xFF6F6250), fontSize = 12.sp, lineHeight = 18.sp)
                            }
                        }
                    }
                }
            }
        }
        Surface(color = Color.White, shadowElevation = 4.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = if (wide) 30.dp else 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.End) {
                OutlinedButton(onClick = onBack, shape = RoundedCornerShape(12.dp)) { Text("Formlara dön") }
            }
        }
    }
}

@Composable
private fun FormScreen(
    form: ChecklistForm,
    state: TabletState,
    wide: Boolean,
    onBack: () -> Unit,
    onAnswer: (FormField, Any?) -> Unit,
    onNote: (FormField, String) -> Unit,
    onSaveDraft: () -> Unit,
    onSubmit: () -> Unit,
) {
    val context = LocalContext.current
    val visibleFields = form.fields.filter { it.isVisible(state.answers, form.fields) }
    val requiredMissing = visibleFields.firstOrNull { field ->
        (field.required && field.type != "end" && (!state.answers.containsKey(field.id) || state.answers[field.id] == null || state.answers[field.id] == "")) ||
            (field.measurementMethods.isNotEmpty() && state.answers["__measurement_method__${field.id}"] !in field.measurementMethods)
    }
    val completeCount = visibleFields.count { field ->
        (state.answers.containsKey(field.id) && state.answers[field.id] != null && state.answers[field.id] != "") &&
            (field.measurementMethods.isEmpty() || state.answers["__measurement_method__${field.id}"] in field.measurementMethods)
    }
    val expanded = rememberSaveable(form.id) { androidx.compose.runtime.mutableStateListOf<String>().apply { form.fields.firstOrNull()?.let { add(it.id) } } }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = if (wide) 26.dp else 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Formlara dön") }
            Column(Modifier.weight(1f)) {
                Eyebrow("${form.category}  ·  ${state.date}")
                Text(form.title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("$completeCount/${form.fields.size}", color = Gold, fontWeight = FontWeight.Bold)
        }
        HorizontalDivider(color = Line)
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = if (wide) 34.dp else 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(visibleFields.indices.toList(), key = { visibleFields[it].id }) { index ->
                val field = visibleFields[index]
                val value = state.answers[field.id]
                QuestionCard(
                    number = index + 1,
                    field = field,
                    value = value,
                    expanded = expanded.contains(field.id),
                    onToggle = { if (expanded.contains(field.id)) expanded.remove(field.id) else expanded.add(field.id) },
                    onAnswer = { answer -> onAnswer(field, answer) },
                    measurementMethod = state.answers["__measurement_method__${field.id}"] as? String,
                    onMeasurementMethod = { method -> onAnswer(field.copy(id = "__measurement_method__${field.id}"), method) },
                    note = state.answers["__note__${field.id}"] as? String ?: "",
                    onNote = { onNote(field, it) },
                    onDate = {
                        val current = (value as? String)?.take(16)?.split(' ')
                        val currentDate = current?.firstOrNull()?.split('-')?.mapNotNull(String::toIntOrNull)
                        val currentTime = current?.getOrNull(1)?.split(':')?.mapNotNull(String::toIntOrNull)
                        val today = Calendar.getInstance()
                        val year = currentDate?.getOrNull(0) ?: today.get(Calendar.YEAR)
                        val month = currentDate?.getOrNull(1)?.minus(1) ?: today.get(Calendar.MONTH)
                        val day = currentDate?.getOrNull(2) ?: today.get(Calendar.DAY_OF_MONTH)
                        val selectDate: (Int, Int, Int) -> Unit = { y, m, d ->
                            val date = "%04d-%02d-%02d".format(y, m + 1, d)
                            if (field.type == "date_time" || field.type == "end") {
                                TimePickerDialog(context, { _, hour, minute -> onAnswer(field, "$date %02d:%02d".format(hour, minute)) }, currentTime?.getOrNull(0) ?: today.get(Calendar.HOUR_OF_DAY), currentTime?.getOrNull(1) ?: today.get(Calendar.MINUTE), true).show()
                            } else onAnswer(field, date)
                        }
                        DatePickerDialog(context, { _, y, m, d -> selectDate(y, m, d) }, year, month, day).show()
                    },
                )
            }
        }
        Surface(color = Color.White, shadowElevation = 4.dp) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = if (wide) 30.dp else 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onSaveDraft, enabled = !state.busy) { Text("Taslağı kaydet") }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = onSubmit,
                    enabled = !state.busy,
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold),
                ) {
                    Text(if (state.busy) "Gönderiliyor…" else if (requiredMissing == null) "Formu tamamla" else "Eksik soruya git ($completeCount/${form.fields.size})", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun QuestionCard(
    number: Int,
    field: FormField,
    value: Any?,
    expanded: Boolean,
    onToggle: () -> Unit,
    onAnswer: (Any?) -> Unit,
    measurementMethod: String?,
    onMeasurementMethod: (String) -> Unit,
    note: String,
    onNote: (String) -> Unit,
    onDate: () -> Unit,
) {
    var manualProductEntry by rememberSaveable(field.id) {
        mutableStateOf(field.type == "product" && value != null && value.toString() !in field.options)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Line),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().background(if (expanded) Gold else Color(0xFF8E867A)).clickable(onClick = onToggle).padding(16.dp), verticalAlignment = Alignment.Top) {
                Surface(color = Mist, shape = RoundedCornerShape(9.dp)) {
                    Text(number.toString().padStart(2, '0'), modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), color = Gold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(field.label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(if (field.required) "Zorunlu soru" else "İsteğe bağlı", color = Color.LightGray, fontSize = 12.sp)
                }
                if (value != null && value != "") Icon(Icons.Outlined.CheckCircle, null, tint = Gold, modifier = Modifier.size(20.dp))
            }
            if (expanded) {
                Column(Modifier.padding(16.dp)) {
                Spacer(Modifier.height(16.dp))
                field.helpText?.takeIf(String::isNotBlank)?.let {
                    Text(it, color = Color.Gray, fontSize = 13.sp, lineHeight = 19.sp)
                    Spacer(Modifier.height(12.dp))
                }
                when (field.type) {
                    "checkbox" -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AnswerChoice("Evet", value == true, Modifier.weight(1f)) { onAnswer(true) }
                        AnswerChoice("Hayır", value == false, Modifier.weight(1f)) { onAnswer(false) }
                    }
                    "select" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        field.options.forEachIndexed { index, option -> AnswerChoice(option, value == field.sourceOptions.getOrNull(index), Modifier.fillMaxWidth()) { onAnswer(field.sourceOptions.getOrNull(index) ?: option) } }
                    }
                    "product" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Ürün seçin", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        if (manualProductEntry) {
                            OutlinedTextField(
                                value = value as? String ?: "",
                                onValueChange = { if (it.length <= 160) onAnswer(it) },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Ürün adı") },
                                placeholder = { Text("Ürün adını yazın") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                            )
                            TextButton(onClick = { manualProductEntry = false; onAnswer(null) }) {
                                Text("Ürün listesinden seç")
                            }
                        } else {
                            if (field.options.isEmpty()) Text("Listede kayıtlı ürün bulunmuyor.", color = Color.Gray, fontSize = 14.sp)
                            field.options.forEach { option -> AnswerChoice(option, value == option, Modifier.fillMaxWidth()) { onAnswer(option) } }
                            TextButton(onClick = { manualProductEntry = true; onAnswer(null) }) {
                                Text("＋ Listede olmayan ürünü elle gir")
                            }
                        }
                    }
                    "date" -> OutlinedButton(onClick = onDate, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Text((value as? String) ?: "Tarih seçin", color = if (value == null) Color.Gray else Ink)
                    }
                    "date_time", "end" -> OutlinedButton(onClick = onDate, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Text((value as? String) ?: if (field.type == "end") "Bitiş tarih ve saatini seçin" else "Tarih ve saat seçin", color = if (value == null) Color.Gray else Ink)
                    }
                    else -> OutlinedTextField(
                        value = (value as? String) ?: value?.toString().orEmpty(),
                        onValueChange = { input ->
                            if (field.type !in setOf("number", "temperature") || input.matches(Regex("-?\\d*(?:[.,]\\d*)?"))) onAnswer(input)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(if (field.required) "Cevabınız *" else "Cevabınız") },
                        placeholder = { Text(if (field.type == "temperature") "Ölçüm değerini girin" else "Yanıtınızı yazın") },
                        singleLine = field.type in setOf("number", "temperature"),
                        keyboardOptions = KeyboardOptions(keyboardType = if (field.type in setOf("number", "temperature")) KeyboardType.Number else KeyboardType.Text),
                        suffix = if (field.type == "temperature") ({ Text(field.unit ?: "°C") }) else null,
                        shape = RoundedCornerShape(12.dp),
                    )
                }
                if (field.measurementMethods.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text("Ölçüm şeklini seçin", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        field.measurementMethods.forEach { method ->
                            AnswerChoice(method, measurementMethod == method, Modifier.fillMaxWidth()) { onMeasurementMethod(method) }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 2000) onNote(it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Açıklama (isteğe bağlı)") },
                    placeholder = { Text("Bu soruyla ilgili notunuzu yazın") },
                    minLines = 2,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                )
                val measurement = value?.toString()?.replace(',', '.')?.toDoubleOrNull()
                val critical = measurement != null && ((field.alarmMin != null && measurement < field.alarmMin) || (field.alarmMax != null && measurement > field.alarmMax))
                val warning = measurement != null && ((field.warningMin != null && measurement < field.warningMin) || (field.warningMax != null && measurement > field.warningMax))
                if (critical || warning) {
                    Spacer(Modifier.height(10.dp))
                    Text(if (critical) "Kritik değer" else "Uyarı: değer belirlenen sınırın dışında.", color = Color(0xFFAD3C30), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    if (critical && !field.correctiveAction.isNullOrBlank()) Text("Önlem: ${field.correctiveAction}", color = Ink, fontSize = 14.sp)
                }
                field.rules.forEach { rule ->
                    val answer = value
                    val number = answer?.toString()?.replace(',', '.')?.toDoubleOrNull()
                    val expectedNumber = rule.value?.toString()?.toDoubleOrNull()
                    val actualText = answer?.toString().orEmpty()
                    val expectedText = rule.value?.toString().orEmpty()
                    val triggered = when (rule.operator) {
                        "gt" -> number != null && expectedNumber != null && number > expectedNumber
                        "gte" -> number != null && expectedNumber != null && number >= expectedNumber
                        "lt" -> number != null && expectedNumber != null && number < expectedNumber
                        "lte" -> number != null && expectedNumber != null && number <= expectedNumber
                        "eq" -> answer?.toString() == expectedText
                        "neq" -> answer != null && answer.toString() != expectedText
                        "contains" -> actualText.contains(expectedText, ignoreCase = true)
                        "not_contains" -> !actualText.contains(expectedText, ignoreCase = true)
                        "is_empty" -> answer == null || actualText.isBlank()
                        "not_empty" -> answer != null && actualText.isNotBlank()
                        else -> false
                    }
                    if (triggered) {
                        val color = if (rule.severity == "critical") Color(0xFFAD3C30) else if (rule.severity == "warning") Color(0xFF9A641A) else Ink
                        Spacer(Modifier.height(8.dp))
                        Text(rule.name, color = color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        if (!rule.action.isNullOrBlank()) Text(rule.action, color = Ink, fontSize = 14.sp)
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun AnswerChoice(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        color = if (selected) Mist else Color.White,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) Gold else Line),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.Info, contentDescription = null, tint = Gold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(label, color = Ink, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

@Composable
private fun GuideScreen(
    documents: List<TrainingDocument>,
    onRefresh: () -> Unit,
    onOpen: (TrainingDocument) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Eyebrow("EĞİTİM VE STANDARTLAR")
                Text("Eğitim kütüphanesi", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                Text("Şubeniz için yayınlanan el kitapları ve görsel yönergeler.", color = Color.Gray)
            }
            IconButton(onClick = onRefresh) { Icon(Icons.Outlined.Refresh, "Belgeleri yenile", tint = Gold) }
        }
        if (documents.isEmpty()) {
            EmptyState("Henüz yayınlanmış bir kaynak yok.", "Yayınlanan PDF, Word ve görsel yönergeler burada görünür.", Icons.Outlined.Info)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(documents, key = TrainingDocument::id) { doc ->
                    FormCard(
                        formTitle = doc.title,
                        subtitle = doc.fileName,
                        icon = Icons.Outlined.Info,
                        status = null,
                        onClick = { onOpen(doc) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LoginUnused() = Unit

@Composable
private fun FullscreenLoading() {
    Surface(Modifier.fillMaxSize(), color = Paper) {
        Box(contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Gold) }
    }
}

@Composable
private fun LinearLoading() {
    androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth(), color = Gold, trackColor = Mist)
}

@Composable
private fun MessageBanner(text: String, isError: Boolean, onClose: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = if (isError) Color(0xFFFFECE8) else Mist),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 5.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, Modifier.weight(1f), color = if (isError) Color(0xFF8D2F2F) else Ink, fontSize = 13.sp)
            TextButton(onClick = onClose) { Text("Kapat") }
        }
    }
}

@Composable
private fun Eyebrow(text: String) {
    Text(text, color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
}

@Composable
private fun MetricPill(value: String, label: String, color: Color) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Line)) {
        Column(Modifier.padding(horizontal = 15.dp, vertical = 10.dp)) {
            Text(value, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(label, color = Color.Gray, fontSize = 9.sp, letterSpacing = 1.sp)
        }
    }
}

@Composable
private fun SummaryCard(label: String, count: String, color: Color, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = color), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Ink)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(count, color = Ink, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                Text(label, color = Color.Gray, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun ShiftButton(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) {
        FilledTonalButton(onClick = onClick, shape = RoundedCornerShape(12.dp)) { Text(label, color = Ink) }
    } else {
        OutlinedButton(onClick = onClick, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Line)) { Text(label, color = Ink) }
    }
}

@Composable
private fun CategoryCard(name: String, formCount: Int, open: Int, done: Int, onClick: () -> Unit) {
    val accent = when {
        name.contains("gıda", ignoreCase = true) -> Gold
        name.contains("mal kabul", ignoreCase = true) -> Color(0xFFB9852E)
        name.contains("genel", ignoreCase = true) -> Color(0xFFD4A34A)
        else -> Color(0xFF70502A)
    }
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(7.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp),
    ) {
        Column {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 26.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(name, modifier = Modifier.weight(1f), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                Surface(color = Mist, shape = RoundedCornerShape(30.dp)) {
                    Text(if (open == 0 && formCount > 0) "Tamamlandı" else "$open açık", Modifier.padding(horizontal = 16.dp, vertical = 10.dp), color = Ink, fontSize = 14.sp)
                }
                Text("  ›", color = Ink, fontSize = 28.sp)
            }
            Row(Modifier.fillMaxWidth().height(9.dp).background(Line)) {
                Box(Modifier.fillMaxWidth(if (formCount == 0) 0f else (done.toFloat() / formCount).coerceAtLeast(0.05f)).height(9.dp).background(accent))
            }
        }
    }
}

private fun ChecklistForm.isAvailableForShift(shift: String?): Boolean {
    if (shift == null) return true
    val carryHasEntries = fields.any { it.type == "end" } && submissions.any { it.shift in listOf("1. Vardiya", "2. Vardiya") }
    return (shifts.isEmpty() || shift in shifts) || carryHasEntries
}

private fun ChecklistForm.isCompletedForShift(shift: String?): Boolean {
    if (fields.any { it.type == "end" } && shift in listOf("1. Vardiya", "2. Vardiya")) {
        val carryEntries = submissions.filter { it.shift in listOf("1. Vardiya", "2. Vardiya") }
        if (carryEntries.isNotEmpty()) return carryEntries.none(::isOpenEndSubmission)
    }
    val latest = submissions.filter { shift == null || it.shift == shift }.maxByOrNull { it.submittedAt.orEmpty() }
    if (latest != null) return !isOpenEndSubmission(latest)
    return if (shift == null) completed else shift in completedShifts
}

private fun ChecklistForm.isOpenEndSubmission(submission: CompletedSubmission): Boolean {
    val endFields = fields.filter { it.type == "end" }
    return endFields.isNotEmpty() && endFields.any { field ->
        val value = submission.answers[field.id]
        value == null || value.toString().isBlank()
    }
}

private fun ChecklistForm.openCarrySubmissions(): List<CompletedSubmission> {
    val endFields = fields.filter { it.type == "end" }
    if (endFields.isEmpty()) return emptyList()
    return submissions.filter { submission ->
        submission.shift in listOf("1. Vardiya", "2. Vardiya") && isOpenEndSubmission(submission)
    }
}

@Composable
private fun FormCard(form: ChecklistForm, onClick: () -> Unit) {
    FormCard(
        formTitle = form.title,
        subtitle = "${form.fields.size} soru  ·  ${form.folder}",
        icon = if (form.completed && !form.hasDraft) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
        status = if (form.hasDraft) "Taslak" else if (form.completed) "Tamamlandı" else "Açık",
        onClick = onClick,
    )
}

private fun firstAnswerSummary(form: ChecklistForm, submission: CompletedSubmission): String? {
    val normalizedTitle = java.text.Normalizer.normalize(
        form.title.lowercase(Locale.forLanguageTag("tr-TR")),
        java.text.Normalizer.Form.NFD,
    ).replace("\\p{Mn}+".toRegex(), "")
    if (!normalizedTitle.contains("cozundurme") && !normalizedTitle.contains("mal kabul")) return null

    val firstField = form.fields.firstOrNull() ?: return null
    val answer = submission.answers[firstField.id] ?: return null
    return when (answer) {
        is Boolean -> if (answer) "Evet" else "Hayır"
        is List<*> -> answer.filterNotNull().joinToString(", ") { it.toString() }
        else -> answer.toString().trim()
    }.takeIf(String::isNotBlank)
}

@Composable
private fun FormCard(
    formTitle: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    status: String?,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    ElevatedCard(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Gold)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(formTitle, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(subtitle, color = Color.Gray, fontSize = 12.sp)
            }
            status?.let {
                Text(
                    it,
                    modifier = Modifier.widthIn(max = 124.dp),
                    color = if (it == "Açık" || it == "Taslak") Color(0xFF9B662A) else Gold,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
            }
        }
    }
}

@Composable
private fun EmptyState(
    title: String,
    message: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Line),
    ) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = Gold, modifier = Modifier.size(30.dp))
            Spacer(Modifier.height(12.dp))
            Text(title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(message, color = Color.Gray, fontSize = 13.sp)
            if (action != null && onAction != null) {
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = onAction) { Text(action) }
            }
        }
    }
}
