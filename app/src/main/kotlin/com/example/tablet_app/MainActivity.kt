package com.example.tablet_app

import android.app.DatePickerDialog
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.tablet_app.data.Branch
import com.example.tablet_app.data.ChecklistForm
import com.example.tablet_app.data.FormField
import com.example.tablet_app.data.isVisible
import com.example.tablet_app.data.TrainingDocument
import com.example.tablet_app.ui.TabletState
import com.example.tablet_app.ui.TabletViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.io.File
import java.util.Calendar
import java.util.Locale

private val Ink = Color(0xFF20292D)
private val Sage = Color(0xFF003B4A)
private val Paper = Color(0xFFECEFF0)
private val Line = Color(0xFFD3D9DB)
private val Mist = Color(0xFFE3E8EA)
private val Sand = Color(0xFFF1E9DD)
private val ContentMaxWidth = 1120.dp

@Serializable
private sealed interface AppRoute : NavKey

@Serializable
private data object HomeRoute : AppRoute

@Serializable
private data class CategoryRoute(val category: String) : AppRoute

@Serializable
private data class FormRoute(val formId: Long, val newOptionalEntry: Boolean = false) : AppRoute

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
            primary = Sage,
            onPrimary = Color.White,
            secondary = Ink,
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

    if (state.booting) {
        FullscreenLoading()
        return
    }
    if (state.token == null) {
        LoginScreen(
            busy = state.busy,
            error = state.error,
            onLogin = viewModel::login,
            onClearError = viewModel::clearMessages,
        )
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 900
    var activeTab by rememberSaveable { mutableStateOf("forms") }
    val selectedFormRoute = backStack.lastOrNull() as? FormRoute
    val selectedForm = selectedFormRoute?.let { route ->
        state.forms.firstOrNull { it.id == route.formId }?.let { form ->
            form.copy(completed = !route.newOptionalEntry && if (state.selectedShift == null) form.completed else state.selectedShift in form.completedShifts)
        }
    }

    BackHandler(enabled = backStack.size > 1) { backStack.removeLastOrNull() }

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            AppTopBar(
                branch = state.branch,
                branches = state.branches,
                userName = state.user?.name.orEmpty(),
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
                                )
                            }
                            is CategoryRoute -> NavEntry(key) {
                                val route = key
                                CategoryScreen(
                                    state = state,
                                    category = route.category,
                                    wide = wide,
                                    onBack = { backStack.removeLastOrNull() },
                                    onRefresh = viewModel::refreshBranchData,
                                    onForm = { form, newOptionalEntry -> viewModel.beginForm(form, newOptionalEntry); backStack.add(FormRoute(form.id, newOptionalEntry)) },
                                )
                            }
                            is FormRoute -> NavEntry(key) {
                                val route = key
                                val form = state.forms.firstOrNull { it.id == route.formId }
                                if (form == null) {
                                    EmptyState(
                                        title = "Form bulunamadı",
                                        message = "Şube planı yenilenmiş olabilir. Geri dönüp listeyi yenileyin.",
                                        icon = Icons.Outlined.Info,
                                    )
                                } else {
                                    if (form.completed) {
                                        CompletedFormScreen(
                                            form = form,
                                            state = state,
                                            wide = wide,
                                            onBack = { viewModel.pauseForm(); backStack.removeLastOrNull() },
                                        )
                                    } else {
                                        FormScreen(
                                            form = form,
                                            state = state,
                                            wide = wide,
                                            onBack = { viewModel.pauseForm(); backStack.removeLastOrNull() },
                                            onAnswer = { field, value -> viewModel.answer(form, field, value) },
                                            onNote = { field, value -> viewModel.updateNote(form, field, value) },
                                            onSaveDraft = { viewModel.saveDraft(form) },
                                            onSubmit = {
                                                scope.launch {
                                                    if (viewModel.submit(form)) backStack.removeLastOrNull()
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBar(
    branch: Branch?,
    branches: List<Branch>,
    userName: String,
    onBranch: (Branch) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = Sage)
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
            }
        },
        actions = {
            IconButton(onClick = onRefresh) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Şubeyi ve formları yenile", tint = Sage)
            }
            Text(userName, color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp))
            TextButton(onClick = onLogout) { Text("Çıkış", color = Ink) }
        },
    )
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
                    contentDescription = "QTesto Temizlik logosu",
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
) {
    val shifts = state.forms.flatMap(ChecklistForm::shifts).distinct().sorted()
    val visibleForms = state.forms.filter { form ->
        state.selectedShift == null || form.shifts.isEmpty() || state.selectedShift in form.shifts
    }.map { it.copy(completed = if (state.selectedShift == null) it.completed else state.selectedShift in it.completedShifts) }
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
                    Text(state.date, color = Color.Gray, fontSize = 14.sp)
                }
                TextButton(onClick = { if (shifts.isNotEmpty()) onShift(shifts[(index + 1) % shifts.size]) }) { Text("›", fontSize = 30.sp) }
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
private fun CategoryScreen(
    state: TabletState,
    category: String,
    wide: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onForm: (ChecklistForm, Boolean) -> Unit,
) {
    val filtered = state.forms.filter { form ->
        form.category == category && (state.selectedShift == null || form.shifts.isEmpty() || state.selectedShift in form.shifts)
    }.map { it.copy(completed = if (state.selectedShift == null) it.completed else state.selectedShift in it.completedShifts) }
    val available = filtered.filter(ChecklistForm::optional)
    val visible = filtered.filter { !it.optional || it.completed }
    var showOptional by rememberSaveable(category) { mutableStateOf(false) }
    if (showOptional) {
        OptionalFormsDialog(
            category = category,
            forms = available,
            selectedShift = state.selectedShift,
            onDismiss = { showOptional = false },
            onSelect = { form -> showOptional = false; onForm(form, true) },
        )
    }
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = if (wide) 30.dp else 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kategorilere dön") }
            Column(Modifier.weight(1f)) {
                Eyebrow("KONTROL KATEGORİSİ")
                Text(category, color = Ink, fontWeight = FontWeight.Bold, fontSize = 19.sp)
            }
            Text("${visible.count(ChecklistForm::completed)}/${visible.size} tamamlandı", color = Sage, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            IconButton(onClick = onRefresh) { Icon(Icons.Outlined.Refresh, "Formları yenile", tint = Sage) }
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
            items(visible, key = ChecklistForm::id) { form ->
                FormCard(form = form, onClick = { onForm(form, false) })
            }
        }
    }
    androidx.compose.material3.FloatingActionButton(onClick = { showOptional = true }, modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp), containerColor = Sage, contentColor = Color.White) { Text("+", fontSize = 32.sp) }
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
                            Text("+", fontSize = 28.sp, color = Sage, fontWeight = FontWeight.Medium)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Serbest form ekle", color = Ink, fontWeight = FontWeight.Bold, fontSize = 21.sp)
                        Text(category, color = Color.Gray, fontSize = 13.sp)
                    }
                    TextButton(onClick = onDismiss) { Text("Kapat", color = Sage) }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    if (forms.isEmpty()) "Bu kategoride eklenebilecek serbest form bulunmuyor." else "Doldurmak istediğiniz formu seçin.",
                    color = Color(0xFF68777A), fontSize = 14.sp, lineHeight = 20.sp,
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
                                        Text("${form.fields.size} soru  ·  ${if (count > 0) "$count kayıt · yeni kayıt ekle" else "Yeni kayıt oluştur"}", color = Color(0xFF748287), fontSize = 12.sp)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text("›", color = Sage, fontSize = 25.sp)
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
    state: TabletState,
    wide: Boolean,
    onBack: () -> Unit,
) {
    val submission = state.selectedShift?.let(form.submissionsByShift::get)
        ?: form.submissionsByShift.values.maxByOrNull { it.submittedAt.orEmpty() }
    val visibleFields = form.fields.filter { it.isVisible(state.answers, form.fields) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = if (wide) 26.dp else 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Formlara dön") }
            Column(Modifier.weight(1f)) {
                Eyebrow("${state.selectedShift ?: submission?.let { form.submissionsByShift.entries.firstOrNull { it.value == submission }?.key } ?: "Vardiya"}  ·  ${state.date}")
                Text(form.title, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Surface(color = Color(0xFFE8F2EC), shape = RoundedCornerShape(30.dp)) {
                Text("Tamamlandı", Modifier.padding(horizontal = 12.dp, vertical = 7.dp), color = Sage, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        HorizontalDivider(color = Line)
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = if (wide) 34.dp else 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Surface(color = Color(0xFFF1F5F2), shape = RoundedCornerShape(14.dp)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Sage)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Yanıtlar kaydedildi", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(submission?.submittedAt?.replace('T', ' ')?.take(16) ?: "${visibleFields.size} soru", color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                }
            }
            if (submission == null) {
                item {
                    EmptyState(
                        title = "Yanıtlar yüklenemedi",
                        message = "Form tamamlandı olarak işaretli, ancak kayıtlı yanıtlar API'den gelmedi. Verileri yenileyip tekrar açın.",
                        icon = Icons.Outlined.Info,
                    )
                }
            } else {
                items(visibleFields, key = FormField::id) { field ->
                    val answer = state.answers[field.id]
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Line),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(field.label, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp)
                            Text(
                                when (answer) {
                                    true -> "Evet"
                                    false -> "Hayır"
                                    null, "" -> "Yanıt yok"
                                    else -> answer.toString() + (field.unit?.let { " $it" } ?: "")
                                },
                                color = if (answer == null || answer == "") Color.Gray else Ink,
                                fontSize = 15.sp,
                                lineHeight = 21.sp,
                            )
                            state.answers["__measurement_method__${field.id}"]?.let { method ->
                                Text("Ölçüm şekli: $method", color = Color(0xFF596C62), fontSize = 12.sp)
                            }
                            (state.answers["__note__${field.id}"] as? String)?.takeIf(String::isNotBlank)?.let { note ->
                                Text("Açıklama: $note", color = Color(0xFF596C62), fontSize = 12.sp, lineHeight = 18.sp)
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
        (field.required && (!state.answers.containsKey(field.id) || state.answers[field.id] == null || state.answers[field.id] == "")) ||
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
            Text("$completeCount/${form.fields.size}", color = Sage, fontWeight = FontWeight.Bold)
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
                        val current = (value as? String)?.split('-')?.mapNotNull(String::toIntOrNull)
                        val today = Calendar.getInstance()
                        val year = current?.getOrNull(0) ?: today.get(Calendar.YEAR)
                        val month = current?.getOrNull(1)?.minus(1) ?: today.get(Calendar.MONTH)
                        val day = current?.getOrNull(2) ?: today.get(Calendar.DAY_OF_MONTH)
                        DatePickerDialog(context, { _, y, m, d -> onAnswer(field, "%04d-%02d-%02d".format(y, m + 1, d)) }, year, month, day).show()
                    },
                )
            }
        }
        Surface(color = Color.White, shadowElevation = 4.dp) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = if (wide) 30.dp else 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBack) { Text("Duraklat") }
                TextButton(onClick = onSaveDraft, enabled = !state.busy) { Text("Taslağı kaydet") }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = onSubmit,
                    enabled = !state.busy,
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Sage),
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
            Row(Modifier.fillMaxWidth().background(if (expanded) Sage else Color(0xFF718087)).clickable(onClick = onToggle).padding(16.dp), verticalAlignment = Alignment.Top) {
                Surface(color = Mist, shape = RoundedCornerShape(9.dp)) {
                    Text(number.toString().padStart(2, '0'), modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), color = Sage, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(field.label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(if (field.required) "Zorunlu soru" else "İsteğe bağlı", color = Color.LightGray, fontSize = 12.sp)
                }
                if (value != null && value != "") Icon(Icons.Outlined.CheckCircle, null, tint = Sage, modifier = Modifier.size(20.dp))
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
                        field.options.forEach { option -> AnswerChoice(option, value == option, Modifier.fillMaxWidth()) { onAnswer(option) } }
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
        border = BorderStroke(1.dp, if (selected) Sage else Line),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.Info, contentDescription = null, tint = Sage, modifier = Modifier.size(18.dp))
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
            IconButton(onClick = onRefresh) { Icon(Icons.Outlined.Refresh, "Belgeleri yenile", tint = Sage) }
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
        Box(contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Sage) }
    }
}

@Composable
private fun LinearLoading() {
    androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth(), color = Sage, trackColor = Mist)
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
    Text(text, color = Sage, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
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
        name.contains("gıda", ignoreCase = true) -> Color(0xFF008477)
        name.contains("mal kabul", ignoreCase = true) -> Color(0xFF594196)
        name.contains("genel", ignoreCase = true) -> Color(0xFF80A92B)
        else -> Color(0xFF14709A)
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

@Composable
private fun FormCard(form: ChecklistForm, onClick: () -> Unit) {
    FormCard(
        formTitle = form.title,
        subtitle = "${form.fields.size} soru  ·  ${form.folder}",
        icon = if (form.completed) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
        status = if (form.completed) "Tamamlandı" else "Açık",
        onClick = onClick,
    )
}

@Composable
private fun FormCard(
    formTitle: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    status: String?,
    onClick: () -> Unit,
) {
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Sage)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(formTitle, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(subtitle, color = Color.Gray, fontSize = 12.sp)
            }
            status?.let { Text(it, color = if (it == "Tamamlandı") Sage else Color(0xFF9B662A), fontWeight = FontWeight.SemiBold, fontSize = 11.sp) }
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
            Icon(icon, null, tint = Sage, modifier = Modifier.size(30.dp))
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
