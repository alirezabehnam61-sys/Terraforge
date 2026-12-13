package com.terraforge.android

import android.os.Bundle
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.room.withTransaction
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.pointer.pointerInteropFilter
import android.view.MotionEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import com.terraforge.android.survey.PointDelimiter
import com.terraforge.android.survey.PointFileParser
import com.terraforge.android.survey.PointFormat
import com.terraforge.android.survey.PointSearch
import com.terraforge.android.survey.SurveyPoint
import com.terraforge.android.survey.TinTriangulationResult
import com.terraforge.android.survey.TinTriangulator
import com.terraforge.android.survey.TinBoundaryClipper
import com.terraforge.android.survey.TinBoundaryVertex
import com.terraforge.android.survey.TinVolumeCalculator
import com.terraforge.android.survey.TinVolumeMetrics
import com.terraforge.android.survey.SurveyLinearUnit
import com.terraforge.android.survey.SurveyExporters
import com.terraforge.android.survey.TinAnalyzer
import com.terraforge.android.survey.SurveyAssistant
import com.terraforge.android.survey.SampleProjectFactory
import com.terraforge.android.survey.AssistantSeverity
import com.terraforge.android.data.LegacyProjectMigration
import com.terraforge.android.data.LegacyMigrationResult
import com.terraforge.android.data.SurveyPointEntity
import com.terraforge.android.data.SurveyProjectEntity
import com.terraforge.android.data.ProjectFactory
import com.terraforge.android.data.SurveySurfaceEntity
import com.terraforge.android.data.SurfaceSnapshotCodec
import kotlinx.coroutines.launch
import com.terraforge.android.data.TerraForgeDatabase
import org.json.JSONArray
import org.json.JSONObject

private val Bg = Color(0xFF101820)
private val Panel = Color(0xFF1A2732)
private val Panel2 = Color(0xFF223341)
private val Accent = Color(0xFF39C6B0)
private val Muted = Color(0xFF91A4B3)
private val Ink = Color(0xFFEAF1F5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { TerraForgeApp() }
    }
}

private enum class Module { POINT, SURFACE, VOLUME, MEASURE, DRAWING, EXPORT, ASSISTANT }
private data class ImportPayload(val name: String, val content: String)

private fun localizedAssistantFinding(finding: com.terraforge.android.survey.AssistantFinding, persian: Boolean): Triple<String, String, String> {
    if (!persian) return Triple(finding.title, finding.detail, finding.recommendation)
    return when (finding.code) {
        "NO_POINTS" -> Triple("هنوز نقطه‌ای وارد نشده", "پروژه فعال هیچ نقطه‌ای ندارد.", "فایل XYZ/XYZD وارد کنید یا یک نقطه دستی بسازید.")
        "NON_FINITE_COORDINATES" -> Triple("مختصات نامعتبر در داده‌ها", "مقدار شرقی، شمالی یا ارتفاع بعضی نقاط عدد معتبر و محدود نیست.", "ردیف‌های منبع را بررسی و در ویرایشگر نقاط اصلاح کنید.")
        "DUPLICATE_XY" -> Triple("مختصات افقی تکراری", "چند مشاهده در موقعیت‌های E,N یکسان قرار دارند؛ ارتفاع یا کد آن‌ها ممکن است متفاوت باشد.", "مشاهدات تکراری را بررسی کنید و آگاهانه تصمیم بگیرید کدام مشاهده مبنای سطح باشد. هیچ نقطه‌ای حذف نشده است.")
        "DEGENERATE_EXTENT" -> Triple("گستره نقاط نامعتبر یا تک‌بعدی است", "در یکی از دو راستای افقی، گستره نقاط صفر یا نامعتبر است.", "ترتیب ستون‌ها، واحدها و دوبعدی‌بودن واقعی داده‌ها را کنترل کنید.")
        "EXTREME_ASPECT_RATIO" -> Triple("محدوده برداشت بیش از حد کشیده است", "نسبت طول به عرض محدوده بسیار زیاد است و ممکن است مثلث‌بندی از نواحی کم‌نقطه عبور کند.", "لبه‌های بلند را بررسی کنید و فقط در صورت وجود شواهد میدانی، نقطه یا خط شکست اضافه کنید.")
        "TOO_FEW_POINTS" -> Triple("تعداد نقاط برای ساخت سطح کافی نیست", "برای ساخت TIN حداقل سه موقعیت افقی یکتا و غیرهم‌خط لازم است.", "پیش از ساخت سطح، نقاط معتبر بیشتری وارد یا ثبت کنید.")
        "TOO_FEW_UNIQUE_XY" -> Triple("موقعیت افقی یکتا کافی نیست", "پس از کنار گذاشتن موقعیت‌های تکراری، کمتر از سه نقطه افقی باقی می‌ماند.", "مختصات E و N و نقاط تکراری را بررسی کنید.")
        "COLLINEAR_XY" -> Triple("نقاط تقریباً روی یک خط قرار دارند", "گستره افقی برای تشکیل سطح دوبعدی مناسب نیست.", "برداشت‌های مستقل در عرض محدوده اضافه کنید؛ ارتفاع به‌تنهایی مشکل هندسه افقی را حل نمی‌کند.")
        "DUPLICATE_TRIANGLES" -> Triple("مثلث تکراری در سطح", "یک وجه با همان سه رأس بیش از یک بار ثبت شده است.", "TIN را بازسازی و ارجاع رأس‌ها را بررسی کنید.")
        "DEGENERATE_TRIANGLES" -> Triple("مثلث با مساحت افقی ناچیز", "یک یا چند وجه سطح مساحت افقی صفر یا بسیار ناچیز دارند.", "نقاط تکراری یا تقریباً هم‌خط را بررسی و سطح را بازسازی کنید.")
        "NON_MANIFOLD_EDGES" -> Triple("لبه غیرمانفولد در سطح", "بیش از دو وجه به یک لبه مشترک متصل شده‌اند.", "تا اصلاح توپولوژی از این سطح برای محاسبه احجام استفاده نکنید.")
        "DISCONNECTED_TIN" -> Triple("بخش‌های جدا از هم در سطح", "شبکه مثلث‌ها بیش از یک مؤلفه جداگانه دارد.", "خوشه‌های نقاط، وجوه مفقود یا محدوده‌های برداشت مستقل را بررسی کنید.")
        "INVALID_TRIANGLE_INDEX" -> Triple("ارجاع مثلث‌های سطح نامعتبر است", "تعدادی از مثلث‌ها به شماره نقطه‌ای اشاره می‌کنند که در فهرست نقاط وجود ندارد.", "تا زمان بازسازی و کنترل توپولوژی، از این سطح برای محاسبه احجام استفاده نکنید.")
        "LONG_TIN_EDGE" -> Triple("یک ضلع بلند و مشکوک در سطح دیده شد", "طول بعضی از اضلاع نسبت به طول معمول مثلث‌ها بسیار زیاد است.", "ناحیه مربوط را در نمای سطح بررسی کنید؛ فقط بر اساس شواهد برداشت، نقطه یا خط شکست اضافه کنید.")
        "TIN_NOT_AVAILABLE" -> Triple("سطح TIN فعالی برای بررسی وجود ندارد", "کنترل نقاط انجام شده، اما کیفیت مثلث‌بندی هنوز ارزیابی نشده است.", "برای فعال‌شدن کنترل سطح، یک TIN بسازید یا سطح ذخیره‌شده را بارگذاری کنید.")
        else -> Triple("کنترل‌های پایه بدون مورد مشهود", "در کنترل‌های قطعی فعلی موردی شناسایی نشد.", "این نتیجه تأیید نقشه‌برداری نیست؛ کدگذاری، کنترل مبنا، دستگاه مختصات و رفتار سطح باید جداگانه بررسی شوند.")
    }
}

private fun moduleLabel(module: Module, persian: Boolean): String = if (!persian) module.name else when (module) {
    Module.POINT -> "نقاط"
    Module.SURFACE -> "سطح"
    Module.VOLUME -> "حجم"
    Module.MEASURE -> "اندازه‌گیری"
    Module.DRAWING -> "ترسیم"
    Module.EXPORT -> "خروجی"
    Module.ASSISTANT -> "دستیار"
}

private const val PROJECT_PREFS = "terraforge_project"
private const val POINTS_KEY = "points_v1"

private fun loadProjectPoints(context: android.content.Context): List<SurveyPoint> {
    val raw = context.getSharedPreferences(PROJECT_PREFS, android.content.Context.MODE_PRIVATE)
        .getString(POINTS_KEY, null) ?: return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        List(array.length()) { index ->
            val item = array.getJSONObject(index)
            SurveyPoint(
                easting = item.getDouble("e"),
                northing = item.getDouble("n"),
                elevation = item.getDouble("z"),
                code = item.optString("code").takeIf { it.isNotEmpty() },
                sourceLine = item.optInt("line", index + 1),
                id = item.optString("id").takeIf { it.isNotBlank() } ?: java.util.UUID.randomUUID().toString()
            )
        }
    }.getOrDefault(emptyList())
}

private fun saveProjectPoints(context: android.content.Context, points: List<SurveyPoint>) {
    val array = JSONArray()
    points.forEach { point ->
        array.put(JSONObject().apply {
            put("e", point.easting)
            put("n", point.northing)
            put("z", point.elevation)
            put("code", point.code ?: "")
            put("line", point.sourceLine)
            put("id", point.id)
        })
    }
    context.getSharedPreferences(PROJECT_PREFS, android.content.Context.MODE_PRIVATE)
        .edit().putString(POINTS_KEY, array.toString()).apply()
}


@Composable
private fun TerraForgeApp() {
    var persian by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(Module.SURFACE) }
    var panelOpen by remember { mutableStateOf(true) }
    var pinned by remember { mutableStateOf(false) }
    var projectName by remember { mutableStateOf("Site Survey 01") }
    var projectHorizontalUnit by remember { mutableStateOf(SurveyLinearUnit.METRE) }
    var projectVerticalUnit by remember { mutableStateOf(SurveyLinearUnit.METRE) }
    var showDashboard by remember { mutableStateOf(true) }
    var activeProjectId by remember { mutableStateOf(LegacyProjectMigration.LEGACY_PROJECT_ID) }
    var projects by remember { mutableStateOf<List<SurveyProjectEntity>>(emptyList()) }
    var projectSurfaces by remember { mutableStateOf<List<SurveySurfaceEntity>>(emptyList()) }
    var surfaceToRename by remember { mutableStateOf<SurveySurfaceEntity?>(null) }
    var activeSurfaceId by remember { mutableStateOf<String?>(null) }
    var surfacePointsSnapshot by remember { mutableStateOf<List<SurveyPoint>?>(null) }
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("Ready") }
    var importPayload by remember { mutableStateOf<ImportPayload?>(null) }
    val context = LocalContext.current
    val database = remember { TerraForgeDatabase.getInstance(context) }
    var projectPoints by remember { mutableStateOf(loadProjectPoints(context)) }
    var databaseReady by remember { mutableStateOf(false) }
    var startupError by remember { mutableStateOf<String?>(null) }
    var selectedPointIndex by remember { mutableIntStateOf(-1) }
    var deletedPoint by remember { mutableStateOf<Pair<Int, SurveyPoint>?>(null) }
    var undoSnapshot by remember { mutableStateOf<List<SurveyPoint>?>(null) }
    var showEditPoint by remember { mutableStateOf(false) }
    var showAddPointDialog by remember { mutableStateOf(false) }
    var pointSearch by remember { mutableStateOf("") }
    var tinResult by remember { mutableStateOf<TinTriangulationResult?>(null) }
    var preserveTinOnNextPointChange by remember { mutableStateOf(false) }
    var showBoundaryDialog by remember { mutableStateOf(false) }
    var is3DView by remember { mutableStateOf(false) }
    var showVolumeDialog by remember { mutableStateOf(false) }
    var volumeMetrics by remember { mutableStateOf<TinVolumeMetrics?>(null) }
    var pendingExport by remember { mutableStateOf<Pair<String, String>?>(null) }
    val filteredPoints = PointSearch.filter(projectPoints, pointSearch)
    val assistantPoints = surfacePointsSnapshot ?: projectPoints
    val assistantFindings = remember(assistantPoints, tinResult) { SurveyAssistant.inspect(assistantPoints, tinResult?.triangles.orEmpty()) }

    LaunchedEffect(database) {
        when (val migration = LegacyProjectMigration.migrateIfNeeded(context, database)) {
            is LegacyMigrationResult.Failed -> startupError = migration.reason
            else -> {
                projects = database.projectDao().getAll()
                val project = database.projectDao().getById(activeProjectId) ?: projects.firstOrNull()
                if (project == null) {
                    startupError = "No project is available after migration"
                } else {
                    activeProjectId = project.id
                    projectName = project.name
                    projectHorizontalUnit = runCatching { SurveyLinearUnit.valueOf(project.horizontalUnit) }.getOrDefault(SurveyLinearUnit.METRE)
                    projectVerticalUnit = runCatching { SurveyLinearUnit.valueOf(project.verticalUnit) }.getOrDefault(SurveyLinearUnit.METRE)
                    projectPoints = database.pointDao().getForProject(project.id).map {
                        SurveyPoint(it.easting, it.northing, it.elevation, it.code, it.sourceLine, it.id)
                    }
                    projectSurfaces = database.surfaceDao().getForProject(project.id)
                    activeSurfaceId = null
                    surfacePointsSnapshot = null
                    databaseReady = true
                    showDashboard = true
                }
            }
        }
    }

    LaunchedEffect(projectPoints, activeProjectId) {
        if (preserveTinOnNextPointChange) preserveTinOnNextPointChange = false
        else tinResult = null
    }

    LaunchedEffect(projectPoints, databaseReady, activeProjectId) {
        if (databaseReady) {
            val rows = projectPoints.mapIndexed { index, point ->
                SurveyPointEntity(
                    id = point.id,
                    projectId = activeProjectId,
                    ordinal = index,
                    easting = point.easting,
                    northing = point.northing,
                    elevation = point.elevation,
                    code = point.code,
                    sourceLine = point.sourceLine
                )
            }
            database.pointDao().replaceForProject(activeProjectId, rows)
        }
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Unable to read selected file")
            }.onSuccess { content ->
                importPayload = ImportPayload(uri.lastPathSegment?.substringAfterLast('/') ?: "Survey points", content)
                message = if (persian) "پیش‌نمایش فایل آماده است" else "File preview ready"
            }.onFailure {
                message = if (persian) "خواندن فایل ناموفق بود" else "Could not read selected file"
            }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val pending = pendingExport
        if (uri != null && pending != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(pending.second) }
                    ?: error("Unable to create export file")
            }.onSuccess {
                message = if (persian) "فایل ${pending.first} ذخیره شد" else "Saved ${pending.first}"
            }.onFailure {
                message = if (persian) "ذخیره فایل ناموفق بود" else "Export save failed: ${it.message}"
            }
        }
        pendingExport = null
    }
    val modules = Module.entries

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Panel, primary = Accent,
        onBackground = Ink, onSurface = Ink, onPrimary = Bg
    )) {
        CompositionLocalProvider(LocalLayoutDirection provides if (persian) androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr) {
            if (showDashboard) {
                ProjectDashboard(
                    projects = projects,
                    persian = persian,
                    onCreate = { name ->
                        scope.launch {
                            val created = ProjectFactory.create(name)
                            database.projectDao().insertIgnore(created)
                            projects = database.projectDao().getAll()
                            activeProjectId = created.id
                            projectName = created.name
                            projectHorizontalUnit = SurveyLinearUnit.METRE
                            projectVerticalUnit = SurveyLinearUnit.METRE
                            projectPoints = emptyList()
                            projectSurfaces = emptyList()
                            activeSurfaceId = null
                            surfacePointsSnapshot = null
                            tinResult = null
                            volumeMetrics = null
                            selectedPointIndex = -1
                            deletedPoint = null
                            undoSnapshot = null
                            pointSearch = ""
                            showDashboard = false
                            message = if (persian) "پروژه جدید ساخته شد" else "Project created"
                        }
                    },
                    onOpen = { project ->
                        scope.launch {
                            val current = database.projectDao().getById(project.id) ?: project
                            val loadedPoints = database.pointDao().getForProject(current.id).map {
                                SurveyPoint(it.easting, it.northing, it.elevation, it.code, it.sourceLine, it.id)
                            }
                            val loadedSurfaces = database.surfaceDao().getForProject(current.id)
                            activeProjectId = current.id
                            projectName = current.name
                            projectHorizontalUnit = runCatching { SurveyLinearUnit.valueOf(current.horizontalUnit) }.getOrDefault(SurveyLinearUnit.METRE)
                            projectVerticalUnit = runCatching { SurveyLinearUnit.valueOf(current.verticalUnit) }.getOrDefault(SurveyLinearUnit.METRE)
                            projectPoints = loadedPoints
                            projectSurfaces = loadedSurfaces
                            activeSurfaceId = null
                            surfacePointsSnapshot = null
                            volumeMetrics = null
                            selectedPointIndex = -1
                            deletedPoint = null
                            undoSnapshot = null
                            pointSearch = ""
                            showDashboard = false
                            databaseReady = true
                        }
                    },
                    onRename = { project, name ->
                        scope.launch {
                            database.projectDao().rename(project.id, name, System.currentTimeMillis())
                            projects = database.projectDao().getAll()
                            if (activeProjectId == project.id) projectName = name
                        }
                    },
                    onDelete = { project ->
                        scope.launch {
                            if (database.projectDao().count() > 1) {
                                database.projectDao().deleteById(project.id)
                                projects = database.projectDao().getAll()
                                if (activeProjectId == project.id) {
                                    val next = projects.first()
                                    val loadedPoints = database.pointDao().getForProject(next.id).map {
                                        SurveyPoint(it.easting, it.northing, it.elevation, it.code, it.sourceLine, it.id)
                                    }
                                    val loadedSurfaces = database.surfaceDao().getForProject(next.id)
                                    activeProjectId = next.id
                                    projectName = next.name
                                    projectHorizontalUnit = runCatching { SurveyLinearUnit.valueOf(next.horizontalUnit) }.getOrDefault(SurveyLinearUnit.METRE)
                                    projectVerticalUnit = runCatching { SurveyLinearUnit.valueOf(next.verticalUnit) }.getOrDefault(SurveyLinearUnit.METRE)
                                    projectPoints = loadedPoints
                                    projectSurfaces = loadedSurfaces
                                    activeSurfaceId = null
                                    surfacePointsSnapshot = null
                                    tinResult = null
                                    undoSnapshot = null
                                    volumeMetrics = null
                                }
                            }
                        }
                    },
                    onLanguageToggle = { persian = !persian }
                )
            } else {
            Column(Modifier.fillMaxSize().background(Bg)) {
                Row(
                    Modifier.fillMaxWidth().background(Panel).padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showDashboard = true }) {
                        Icon(Icons.Default.Home, contentDescription = if (persian) "خانه" else "Home", tint = Accent)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("TERRAFORGE", color = Accent, fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        Text(if (persian) "محیط مهندسی نقشه‌برداری" else "SURVEY ENGINEERING WORKSPACE", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
                    }
                    TextButton(onClick = { persian = !persian }) {
                        Text(if (persian) "EN" else "فا", color = Accent, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { message = if (persian) "تنظیمات در نسخه بعدی" else "Settings planned for next slice" }) {
                        Icon(Icons.Default.Settings, null, tint = Muted)
                    }
                }
                Row(Modifier.fillMaxWidth().background(Color(0xFF14212B)).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FolderOpen, null, tint = Accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(projectName, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text(if (persian) "پروژه فعال" else "ACTIVE PROJECT", color = Muted, fontSize = 9.sp)
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).background(Panel).padding(horizontal = 6.dp, vertical = 5.dp)) {
                    modules.forEach { module ->
                        val active = module == selected
                        Column(
                            Modifier.padding(horizontal = 3.dp).background(if (active) Panel2 else Color.Transparent, RoundedCornerShape(7.dp))
                                .clickable { selected = module; panelOpen = true }.padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(moduleLabel(module, persian), color = if (active) Accent else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            if (active) Spacer(Modifier.height(2.dp).width(22.dp).background(Accent).height(2.dp))
                        }
                    }
                }
                Row(Modifier.weight(1f).fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.width(54.dp).fillMaxHeight().background(Panel, RoundedCornerShape(9.dp)).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        listOf(Icons.Default.NearMe, Icons.Default.SelectAll, Icons.Default.Add, Icons.Default.Remove, Icons.Default.ZoomIn).forEachIndexed { index, icon ->
                            IconButton(onClick = {
                                message = if (persian) "این ابزار هنوز پیاده‌سازی نشده است" else "This tool is not implemented yet"
                            }, enabled = false) {
                                Icon(icon, null, tint = Muted.copy(alpha = 0.45f))
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { panelOpen = !panelOpen }) { Icon(Icons.Default.Tune, null, tint = Accent) }
                    }
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (persian) "فضای ترسیم" else "MODEL SPACE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { is3DView = !is3DView }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                                Text(if (is3DView) "3D  •  WCS" else "2D  •  WCS", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF0B131A), RoundedCornerShape(8.dp)).border(1.dp, Color(0xFF2C3D49), RoundedCornerShape(8.dp))) {
                            if (selected == Module.ASSISTANT) {
                                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                    Text(if (persian) "دستیار نقشه‌برداری" else "SURVEY ASSISTANT", color = Accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text(if (persian) "بررسی محلی و قانون‌محور؛ فقط گزارش می‌دهد و هیچ نقطه یا سطحی را تغییر نمی‌دهد." else "Local, rule-based inspection. It only reports findings and never changes points or surfaces.", color = Muted, fontSize = 10.sp)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(if (persian) "نقاط: ${projectPoints.size}" else "Points: ${projectPoints.size}", color = Ink, fontSize = 10.sp)
                                        Text("•", color = Muted)
                                        Text(if (persian) "سطح فعال: ${if (tinResult?.isUsable == true) "بله" else "خیر"}" else "Active TIN: ${if (tinResult?.isUsable == true) "Yes" else "No"}", color = Ink, fontSize = 10.sp)
                                    }
                                    assistantFindings.forEach { finding ->
                                        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(8.dp)).border(1.dp, Color(0xFF344754), RoundedCornerShape(8.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            val severityText = when (finding.severity) {
                                                AssistantSeverity.ERROR -> if (persian) "خطا" else "ERROR"
                                                AssistantSeverity.WARNING -> if (persian) "هشدار" else "WARNING"
                                                AssistantSeverity.INFO -> if (persian) "اطلاعات" else "INFO"
                                            }
                                            val localizedFinding = localizedAssistantFinding(finding, persian)
                                            Text("$severityText  •  ${localizedFinding.first}", color = when (finding.severity) { AssistantSeverity.ERROR -> Color(0xFFE58B83); AssistantSeverity.WARNING -> Color(0xFFE6B85C); AssistantSeverity.INFO -> Accent }, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            Text(localizedFinding.second, color = Ink, fontSize = 10.sp)
                                            Text((if (persian) "پیشنهاد: " else "Suggestion: ") + localizedFinding.third, color = Muted, fontSize = 10.sp)
                                        }
                                    }
                                    Text(if (persian) "محدودیت: این نسخه هنوز مدل هوش مصنوعی زبانی متصل ندارد؛ نتایج بالا کنترل‌های قطعی نرم‌افزاری هستند و جای کنترل مهندس نقشه‌بردار را نمی‌گیرند." else "Scope: this build has no connected language-model backend yet. Findings are deterministic software checks, not a substitute for surveyor review.", color = Muted, fontSize = 9.sp)
                                }
                            } else if (selected == Module.POINT) {
                                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp)) {
                                    Text(if (persian) "نقاط پروژه: ${projectPoints.size}" else "PROJECT POINTS: ${projectPoints.size}", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(
                                        value = pointSearch,
                                        onValueChange = { pointSearch = it },
                                        modifier = Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 3.dp),
                                        singleLine = true,
                                        label = { Text(if (persian) "جست‌وجو: کد یا مختصات" else "Search code or coordinate", fontSize = 10.sp) },
                                        trailingIcon = {
                                            if (pointSearch.isNotEmpty()) IconButton(onClick = { pointSearch = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = if (persian) "پاک کردن جست‌وجو" else "Clear search", tint = Muted)
                                            } else Icon(Icons.Default.Search, contentDescription = null, tint = Muted)
                                        },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Accent, unfocusedBorderColor = Color(0xFF344754),
                                            focusedTextColor = Ink, unfocusedTextColor = Ink,
                                            focusedLabelColor = Accent, unfocusedLabelColor = Muted,
                                            cursorColor = Accent
                                        )
                                    )
                                    Text(if (persian) "نمایش ${filteredPoints.size} از ${projectPoints.size}" else "Showing ${filteredPoints.size} of ${projectPoints.size}", color = Muted, fontSize = 9.sp)
                                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(if (selectedPointIndex in projectPoints.indices) (if (persian) "انتخاب: ${selectedPointIndex + 1}" else "Selected: ${selectedPointIndex + 1}") else (if (persian) "نقطه‌ای انتخاب نشده" else "No point selected"), color = Muted, fontSize = 9.sp, modifier = Modifier.weight(1f))
                                        TextButton(onClick = { showEditPoint = true }, enabled = selectedPointIndex in projectPoints.indices, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 0.dp)) { Text(if (persian) "ویرایش" else "EDIT", fontSize = 9.sp, color = Accent) }
                                        TextButton(onClick = {
                                            if (selectedPointIndex in projectPoints.indices) {
                                                undoSnapshot = projectPoints.toList()
                                                deletedPoint = selectedPointIndex to projectPoints[selectedPointIndex]
                                                projectPoints = projectPoints.toMutableList().also { it.removeAt(selectedPointIndex) }
                                                selectedPointIndex = -1
                                                message = if (persian) "نقطه حذف شد؛ امکان بازگردانی وجود دارد" else "Point deleted; undo is available"
                                            }
                                        }, enabled = selectedPointIndex in projectPoints.indices, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 0.dp)) { Text(if (persian) "حذف" else "DELETE", fontSize = 9.sp, color = Color(0xFFE58B83)) }
                                        TextButton(onClick = {
                                            undoSnapshot?.let { previous ->
                                                projectPoints = previous
                                                undoSnapshot = null
                                                deletedPoint = null
                                                message = if (persian) "آخرین تغییر نقاط بازگردانی شد" else "Last point change undone"
                                            }
                                        }, enabled = undoSnapshot != null, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 0.dp)) { Text(if (persian) "بازگردانی" else "UNDO", fontSize = 9.sp, color = Accent) }
                                    }
                                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                        Text("Point ID", Modifier.weight(.75f), color = Muted, fontSize = 9.sp)
                                        Text("Easting", Modifier.weight(1.25f), color = Muted, fontSize = 9.sp)
                                        Text("Northing", Modifier.weight(1.25f), color = Muted, fontSize = 9.sp)
                                        Text("Z", Modifier.weight(.8f), color = Muted, fontSize = 9.sp)
                                        Text("Code", Modifier.weight(.8f), color = Muted, fontSize = 9.sp)
                                    }
                                    HorizontalDivider(color = Color(0xFF344754))
                                    filteredPoints.forEach { indexed ->
                                        val index = indexed.index
                                        val point = indexed.value
                                        Row(Modifier.fillMaxWidth().background(if (selectedPointIndex == index) Color(0xFF25443F) else Color.Transparent, RoundedCornerShape(4.dp)).clickable { selectedPointIndex = index }.padding(vertical = 5.dp, horizontal = 3.dp)) {
                                            Text("P-${point.id.take(8).uppercase()}", Modifier.weight(.75f), color = Muted, fontSize = 8.sp)
                                            Text("%.3f".format(point.easting), Modifier.weight(1.25f), color = Ink, fontSize = 9.sp, maxLines = 1)
                                            Text("%.3f".format(point.northing), Modifier.weight(1.25f), color = Ink, fontSize = 9.sp, maxLines = 1)
                                            Text("%.3f".format(point.elevation), Modifier.weight(.8f), color = Ink, fontSize = 9.sp)
                                            Text(point.code ?: "—", Modifier.weight(.8f), color = Accent, fontSize = 9.sp, maxLines = 1)
                                        }
                                        HorizontalDivider(color = Color(0xFF223341))
                                    }
                                    if (projectPoints.isEmpty()) Text(if (persian) "هنوز نقطه‌ای به پروژه وارد نشده است." else "No points have been imported yet.", color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 14.dp))
                                    else if (filteredPoints.isEmpty()) Text(if (persian) "نقطه‌ای با این عبارت پیدا نشد." else "No points match this search.", color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 14.dp))
                                }
                            } else {
                                if (selected == Module.SURFACE && tinResult?.isUsable == true) {
                                    val surfaceDisplayPoints = surfacePointsSnapshot ?: projectPoints
                                    if (is3DView) Tin3DViewport(surfaceDisplayPoints, tinResult!!) else TinViewport(
                                        surfaceDisplayPoints, tinResult!!, selectedPointIndex, persian, projectVerticalUnit.displayName
                                    ) { pickedIndex ->
                                        val pickedPoint = surfaceDisplayPoints.getOrNull(pickedIndex)
                                        val projectIndex = pickedPoint?.let { candidate ->
                                            projectPoints.indexOfFirst { it.id == candidate.id || (
                                                it.easting == candidate.easting &&
                                                it.northing == candidate.northing &&
                                                it.elevation == candidate.elevation &&
                                                it.code == candidate.code &&
                                                it.sourceLine == candidate.sourceLine
                                            ) }
                                        } ?: -1
                                        if (projectIndex >= 0) {
                                            selectedPointIndex = projectIndex
                                            pointSearch = ""
                                            selected = Module.POINT
                                            panelOpen = true
                                        } else {
                                            selectedPointIndex = -1
                                            message = if (persian)
                                                "این رأس در فهرست نقاط قابل ویرایش پروژه موجود نیست."
                                            else
                                                "This surface vertex has no matching editable project point."
                                        }
                                    }
                                    val metrics = TinAnalyzer.analyze(surfaceDisplayPoints, tinResult!!.triangles)
                                    Column(Modifier.align(Alignment.TopStart).padding(10.dp)) {
                                        Text("TIN • ${metrics.validTriangleCount} FACES", color = Accent, fontSize = 9.sp)
                                        Text(
                                            if (persian) "مساحت افقی خام: %.2f واحد ورودی²\nمساحت سه‌بعدی خام: %.2f (فقط با واحد یکسان E,N,Z معتبر است)".format(metrics.planArea, metrics.surfaceArea3d)
                                            else "Plan area (source XY units²): %.2f\nRaw 3D area (requires matching XY/Z units): %.2f".format(metrics.planArea, metrics.surfaceArea3d),
                                            color = Muted, fontSize = 8.sp
                                        )
                                    }
                                } else if (selected == Module.VOLUME && volumeMetrics?.isValid == true) {
                                    CadViewport()
                                    Column(Modifier.align(Alignment.TopStart).padding(12.dp).background(Panel.copy(alpha = 0.96f), RoundedCornerShape(8.dp)).padding(12.dp)) {
                                        Text(if (persian) "گزارش حجم" else "VOLUME REPORT", color = Accent, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        Text(if (persian) "مساحت مشترک: %.3f m²".format(volumeMetrics!!.overlapArea) else "Overlap area: %.3f m²".format(volumeMetrics!!.overlapArea), color = Ink, fontSize = 10.sp)
                                        Text(if (persian) "خاکبرداری: %.3f m³".format(volumeMetrics!!.cutVolume) else "Cut: %.3f m³".format(volumeMetrics!!.cutVolume), color = Color(0xFFE6B85C), fontSize = 10.sp)
                                        Text(if (persian) "خاکریزی: %.3f m³".format(volumeMetrics!!.fillVolume) else "Fill: %.3f m³".format(volumeMetrics!!.fillVolume), color = Accent, fontSize = 10.sp)
                                        Text(if (persian) "خالص: %.3f m³".format(volumeMetrics!!.netVolume) else "Net: %.3f m³".format(volumeMetrics!!.netVolume), color = Ink, fontSize = 10.sp)
                                        Text(if (persian) "واحدهای ورودی تبدیل شده‌اند؛ خروجی بر حسب مترمربع و مترمکعب" else "Input units normalized; outputs are m² and m³", color = Muted, fontSize = 8.sp)
                                    }
                                } else {
                                    CadViewport()
                                    Text("SCHEMATIC VIEW", color = Color(0xFF68818F), fontSize = 9.sp, modifier = Modifier.align(Alignment.TopStart).padding(10.dp))
                                }
                                Text("N ↑", color = Accent, fontSize = 11.sp, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp))
                                val selectedPoint = projectPoints.getOrNull(selectedPointIndex)
                                Text(
                                    selectedPoint?.let { "E  %.3f\nN  %.3f".format(it.easting, it.northing) }
                                        ?: if (persian) "مختصات انتخابی: —" else "Selected coordinate: —",
                                    color = Muted, fontSize = 9.sp,
                                    modifier = Modifier.align(Alignment.BottomStart).padding(9.dp)
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(6.dp)).padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            val statusPoint = projectPoints.getOrNull(selectedPointIndex)
                            Text(
                                statusPoint?.let { "E %.3f   N %.3f   Z %.3f".format(it.easting, it.northing, it.elevation) }
                                    ?: if (persian) "نقطه‌ای انتخاب نشده" else "No point selected",
                                color = Muted, fontSize = 9.sp
                            )
                            Spacer(Modifier.weight(1f))
                            Text("SNAP  GRID", color = Accent, fontSize = 9.sp)
                        }
                    }
                    if (panelOpen) {
                        Column(Modifier.widthIn(min = 116.dp, max = 154.dp).fillMaxHeight().background(Panel, RoundedCornerShape(9.dp)).padding(9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (persian) "ابزارها" else selected.name, color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                IconButton(onClick = { pinned = !pinned }, modifier = Modifier.size(24.dp)) {
                                    Icon(if (pinned) Icons.Default.PushPin else Icons.Default.PushPin, null, tint = if (pinned) Accent else Muted, modifier = Modifier.size(15.dp))
                                }
                            }
                            HorizontalDivider(color = Color(0xFF344754))
                            val commands = when (selected) {
                                Module.POINT -> listOf("Import XYZ", "Point List", "Add Point", "Edit Point", "Point Codes")
                                Module.SURFACE -> listOf(if (persian) "بارگذاری سطح آزمایشی" else "Load sample surface", "Create TIN", "Boundary", "Contours", "3D View", "Properties")
                                Module.VOLUME -> listOf("Compare", "Cut", "Fill", "Net Volume", "Report")
                                Module.MEASURE -> listOf("Distance", "Area", "Slope", "Elevation", "Coordinate")
                                Module.DRAWING -> listOf("Line", "Polyline", "Breakline", "Boundary", "Layers")
                                Module.EXPORT -> listOf("CSV", "TXT", "DXF", "LandXML", "Report")
                                Module.ASSISTANT -> listOf(if (persian) "بررسی داده‌ها" else "Inspect data", if (persian) "کنترل سطح" else "Surface checks", if (persian) "راهنمای نقشه‌برداری" else "Survey guidance")
                            }
                            commands.forEach { command ->
                                Text(
                                    command,
                                    color = if (
                                        (selected == Module.POINT && (command == "Import XYZ" || command == "Add Point")) ||
                                        (selected == Module.SURFACE && (command == "Create TIN" || command == "Boundary" || command == "Load sample surface" || command == "بارگذاری سطح آزمایشی")) || (selected == Module.VOLUME && command == "Compare") || selected == Module.EXPORT
                                    ) Accent else Muted.copy(alpha = 0.55f),
                                    fontSize = 10.sp,
                                    modifier = Modifier.fillMaxWidth().then(
                                        if (
                                            (selected == Module.POINT && (command == "Import XYZ" || command == "Add Point")) ||
                                            (selected == Module.SURFACE && (command == "Create TIN" || command == "Boundary" || command == "Load sample surface" || command == "بارگذاری سطح آزمایشی")) || (selected == Module.VOLUME && command == "Compare") || selected == Module.EXPORT
                                        ) Modifier.clickable {
                                            when {
                                                selected == Module.POINT && command == "Import XYZ" ->
                                                    filePicker.launch(arrayOf("text/*", "application/octet-stream", "application/csv", "*/*"))
                                                selected == Module.POINT && command == "Add Point" -> showAddPointDialog = true
                                                selected == Module.SURFACE && (command == "Load sample surface" || command == "بارگذاری سطح آزمایشی") -> {
                                                    scope.launch {
                                                        runCatching {
                                                            val demoId = SampleProjectFactory.PROJECT_ID
                                                            if (database.projectDao().getById(demoId) == null) {
                                                                val seedPoints = SampleProjectFactory.createPoints()
                                                                val seedTin = TinTriangulator.triangulate(seedPoints)
                                                                check(seedTin.isUsable) { "Could not generate the demonstration TIN" }
                                                                val seedMetrics = TinAnalyzer.analyze(seedPoints, seedTin.triangles)
                                                                val now = System.currentTimeMillis()
                                                                val demoProject = SurveyProjectEntity(
                                                                    id = demoId,
                                                                    name = SampleProjectFactory.PROJECT_NAME,
                                                                    createdAt = now,
                                                                    updatedAt = now
                                                                )
                                                                val demoSurface = SurveySurfaceEntity(
                                                                    id = SampleProjectFactory.SURFACE_ID,
                                                                    projectId = demoId,
                                                                    name = if (persian) "سطح مبنای نمونه" else "Demo Existing Ground",
                                                                    createdAt = now,
                                                                    updatedAt = now,
                                                                    status = "DEMO_TIN",
                                                                    pointsJson = SurfaceSnapshotCodec.encodePoints(seedPoints),
                                                                    trianglesJson = SurfaceSnapshotCodec.encodeTriangles(seedTin.triangles),
                                                                    planArea = seedMetrics.planArea,
                                                                    surfaceArea3d = seedMetrics.surfaceArea3d,
                                                                    pointCount = seedPoints.size,
                                                                    triangleCount = seedTin.triangles.size
                                                                )
                                                                database.withTransaction {
                                                                    if (database.projectDao().getById(demoId) == null) {
                                                                        database.projectDao().insertIgnore(demoProject)
                                                                        database.pointDao().insertAll(seedPoints.mapIndexed { index, point ->
                                                                            SurveyPointEntity(
                                                                                id = point.id,
                                                                                projectId = demoId,
                                                                                ordinal = index,
                                                                                easting = point.easting,
                                                                                northing = point.northing,
                                                                                elevation = point.elevation,
                                                                                code = point.code,
                                                                                sourceLine = point.sourceLine
                                                                            )
                                                                        })
                                                                        database.surfaceDao().insert(demoSurface)
                                                                    }
                                                                }
                                                            }

                                                            val demoProject = database.projectDao().getById(demoId)
                                                                ?: error("Demonstration project could not be created")
                                                            val loadedPoints = database.pointDao().getForProject(demoId).map {
                                                                SurveyPoint(it.easting, it.northing, it.elevation, it.code, it.sourceLine, it.id)
                                                            }
                                                            var loadedSurfaces = database.surfaceDao().getForProject(demoId)
                                                            if (loadedSurfaces.isEmpty() && loadedPoints.size >= 3) {
                                                                val rebuilt = TinTriangulator.triangulate(loadedPoints)
                                                                check(rebuilt.isUsable) { "The demonstration project's points cannot form a TIN" }
                                                                val metrics = TinAnalyzer.analyze(loadedPoints, rebuilt.triangles)
                                                                val now = System.currentTimeMillis()
                                                                database.surfaceDao().insert(
                                                                    SurveySurfaceEntity(
                                                                        id = java.util.UUID.randomUUID().toString(),
                                                                        projectId = demoId,
                                                                        name = if (persian) "سطح نمونه بازسازی‌شده" else "Rebuilt Demo Surface",
                                                                        createdAt = now,
                                                                        updatedAt = now,
                                                                        status = "TIN",
                                                                        pointsJson = SurfaceSnapshotCodec.encodePoints(loadedPoints),
                                                                        trianglesJson = SurfaceSnapshotCodec.encodeTriangles(rebuilt.triangles),
                                                                        planArea = metrics.planArea,
                                                                        surfaceArea3d = metrics.surfaceArea3d,
                                                                        pointCount = loadedPoints.size,
                                                                        triangleCount = rebuilt.triangles.size
                                                                    )
                                                                )
                                                                loadedSurfaces = database.surfaceDao().getForProject(demoId)
                                                            }
                                                            Triple(demoProject, loadedPoints, loadedSurfaces)
                                                        }.onSuccess { (demoProject, loadedPoints, loadedSurfaces) ->
                                                            activeProjectId = demoProject.id
                                                            projectName = demoProject.name
                                                            projectHorizontalUnit = runCatching { SurveyLinearUnit.valueOf(demoProject.horizontalUnit) }.getOrDefault(SurveyLinearUnit.METRE)
                                                            projectVerticalUnit = runCatching { SurveyLinearUnit.valueOf(demoProject.verticalUnit) }.getOrDefault(SurveyLinearUnit.METRE)
                                                            preserveTinOnNextPointChange = true
                                                            projectPoints = loadedPoints
                                                            projectSurfaces = loadedSurfaces
                                                            val selectedSurface = loadedSurfaces.firstOrNull()
                                                            activeSurfaceId = selectedSurface?.id
                                                            surfacePointsSnapshot = selectedSurface?.let { SurfaceSnapshotCodec.decodePoints(it.pointsJson) }
                                                            tinResult = selectedSurface?.let { TinTriangulationResult(SurfaceSnapshotCodec.decodeTriangles(it.trianglesJson), emptyList()) }
                                                            is3DView = false
                                                            volumeMetrics = null
                                                            selectedPointIndex = -1
                                                            deletedPoint = null
                                                            undoSnapshot = null
                                                            pointSearch = ""
                                                            projects = database.projectDao().getAll()
                                                            showDashboard = false
                                                            message = if (persian) "پروژه نمونه مستقل باز شد؛ پروژه‌های واقعی بدون تغییر باقی ماندند." else "Independent demo project opened. Your survey projects were not changed."
                                                        }.onFailure { error ->
                                                            message = if (persian) "بازکردن پروژه نمونه ناموفق بود: ${error.message}" else "Could not open demo project: ${error.message}"
                                                        }
                                                    }
                                                }
                                                selected == Module.SURFACE && command == "Create TIN" -> {
                                                    val sourcePoints = projectPoints.toList()
                                                    val result = TinTriangulator.triangulate(sourcePoints)
                                                    tinResult = result
                                                    surfacePointsSnapshot = sourcePoints
                                                    activeSurfaceId = null
                                                    if (result.isUsable) {
                                                        val metrics = TinAnalyzer.analyze(sourcePoints, result.triangles)
                                                        val now = System.currentTimeMillis()
                                                        val saved = SurveySurfaceEntity(
                                                            id = java.util.UUID.randomUUID().toString(),
                                                            projectId = activeProjectId,
                                                            name = "Surface ${projectSurfaces.size + 1}",
                                                            createdAt = now,
                                                            updatedAt = now,
                                                            status = "TIN",
                                                            pointsJson = SurfaceSnapshotCodec.encodePoints(sourcePoints),
                                                            trianglesJson = SurfaceSnapshotCodec.encodeTriangles(result.triangles),
                                                            planArea = metrics.planArea,
                                                            surfaceArea3d = metrics.surfaceArea3d,
                                                            pointCount = sourcePoints.size,
                                                            triangleCount = result.triangles.size
                                                        )
                                                        scope.launch {
                                                            database.surfaceDao().insert(saved)
                                                            projectSurfaces = database.surfaceDao().getForProject(activeProjectId)
                                                            activeSurfaceId = saved.id
                                                        }
                                                        message = if (persian) "سطح ${saved.name} ساخته و ذخیره شد؛ ${result.triangles.size} مثلث" else "${saved.name} created and saved; ${result.triangles.size} triangles"
                                                    } else {
                                                        message = result.message ?: if (persian) "ساخت سطح ممکن نشد" else "TIN could not be created"
                                                    }
                                                }
                                                selected == Module.SURFACE && command == "Boundary" -> {
                                                    if (tinResult?.isUsable == true) showBoundaryDialog = true
                                                    else message = if (persian) "ابتدا یک سطح TIN بسازید یا بارگذاری کنید" else "Create or load a TIN before clipping"
                                                }
                                                selected == Module.VOLUME && command == "Compare" -> {
                                                    if (projectSurfaces.size >= 2) showVolumeDialog = true
                                                    else message = if (persian) "برای مقایسه حداقل دو سطح ذخیره‌شده لازم است" else "Save at least two surfaces before comparing"
                                                }
                                                selected == Module.EXPORT -> {
                                                    val sourcePoints = surfacePointsSnapshot ?: projectPoints
                                                    val sourceTriangles = tinResult?.triangles.orEmpty()
                                                    val surfaceName = projectSurfaces.firstOrNull { it.id == activeSurfaceId }?.name ?: "TerraForge Surface"
                                                    val export = runCatching {
                                                        when (command) {
                                                            "CSV" -> "points.csv" to SurveyExporters.csv(projectPoints)
                                                            "TXT" -> "points.txt" to buildString {
                                                                appendLine("PointID\tEasting\tNorthing\tElevation\tCode\tSourceLine")
                                                                projectPoints.forEach { p ->
                                                                    appendLine("${p.id}\t${p.easting}\t${p.northing}\t${p.elevation}\t${p.code.orEmpty()}\t${p.sourceLine}")
                                                                }
                                                            }
                                                            "DXF" -> "survey.dxf" to SurveyExporters.dxf(sourcePoints, sourceTriangles)
                                                            "LandXML" -> "surface.xml" to SurveyExporters.landXml(
                                                                surfaceName, sourcePoints, sourceTriangles,
                                                                horizontalUnit = projectHorizontalUnit,
                                                                verticalUnit = projectVerticalUnit
                                                            )
                                                            "Report" -> {
                                                                val metrics = TinAnalyzer.analyze(sourcePoints, sourceTriangles)
                                                                "terraforge-report.txt" to "Surface: $surfaceName\nPoints: ${sourcePoints.size}\nTriangles: ${metrics.validTriangleCount}\nPlan area: ${metrics.planArea}\n3D area: ${metrics.surfaceArea3d}\n"
                                                            }
                                                            else -> error("Unsupported export")
                                                        }
                                                    }
                                                    export.onSuccess { (fileName, content) ->
                                                        pendingExport = fileName to content
                                                        exportLauncher.launch(fileName)
                                                    }.onFailure {
                                                        message = if (persian) "خروجی آماده نشد: ${it.message}" else "Export unavailable: ${it.message}"
                                                    }
                                                }
                                            }
                                        } else Modifier
                                    ).padding(vertical = 9.dp)
                                )
                                HorizontalDivider(color = Color(0xFF2B3B46))
                            }
                            if (selected == Module.SURFACE) {
                                Text(if (persian) "سطوح ذخیره‌شده" else "SAVED SURFACES", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                                if (projectSurfaces.isEmpty()) Text(if (persian) "هنوز سطحی ذخیره نشده" else "No saved surfaces", color = Muted, fontSize = 8.sp)
                                projectSurfaces.forEach { surface ->
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(
                                            Modifier.weight(1f).clickable {
                                                scope.launch {
                                                    val stored = database.surfaceDao().getById(surface.id, activeProjectId)
                                                    if (stored != null) {
                                                        runCatching {
                                                            surfacePointsSnapshot = SurfaceSnapshotCodec.decodePoints(stored.pointsJson)
                                                            tinResult = TinTriangulationResult(SurfaceSnapshotCodec.decodeTriangles(stored.trianglesJson), emptyList())
                                                            activeSurfaceId = stored.id
                                                            message = if (persian) "سطح ${stored.name} بازیابی شد" else "${stored.name} loaded"
                                                        }.onFailure {
                                                            message = if (persian) "اطلاعات سطح معتبر نیست؛ بارگذاری انجام نشد" else "Invalid surface snapshot; load cancelled"
                                                        }
                                                    }
                                                }
                                            }.padding(vertical = 5.dp)
                                        ) {
                                            Text(surface.name, color = if (activeSurfaceId == surface.id) Accent else Ink, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${surface.triangleCount} TIN", color = Muted, fontSize = 7.sp)
                                        }
                                        IconButton(onClick = { surfaceToRename = surface }, modifier = Modifier.size(24.dp)) {
                                            Icon(Icons.Default.Edit, contentDescription = if (persian) "تغییر نام سطح" else "Rename surface", tint = Muted, modifier = Modifier.size(13.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    database.surfaceDao().delete(surface.id, activeProjectId)
                                                    projectSurfaces = database.surfaceDao().getForProject(activeProjectId)
                                                    if (activeSurfaceId == surface.id) {
                                                        activeSurfaceId = null
                                                        surfacePointsSnapshot = null
                                                        tinResult = null
                                                    }
                                                }
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) { Icon(Icons.Default.Delete, contentDescription = if (persian) "حذف سطح" else "Delete surface", tint = Color(0xFFE58B83), modifier = Modifier.size(13.dp)) }
                                    }
                                    HorizontalDivider(color = Color(0xFF2B3B46))
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            Text(if (pinned) "PINNED" else "CONTEXT PANEL", color = Muted, fontSize = 8.sp)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().background(Panel).padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (persian) "فرمان" else "COMMAND", color = Accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Text(message, color = Muted, fontSize = 10.sp, modifier = Modifier.weight(1f))
                    Text(if (persian) "● محلی" else "● LOCAL", color = Muted, fontSize = 8.sp)
                }
            }
            }
        }
    }
    surfaceToRename?.let { surface ->
        RenameSurfaceDialog(
            currentName = surface.name,
            persian = persian,
            onDismiss = { surfaceToRename = null },
            onRename = { newName ->
                scope.launch {
                    database.surfaceDao().rename(surface.id, activeProjectId, newName, System.currentTimeMillis())
                    projectSurfaces = database.surfaceDao().getForProject(activeProjectId)
                    message = if (persian) "نام سطح تغییر کرد" else "Surface renamed"
                    surfaceToRename = null
                }
            }
        )
    }
    if (showVolumeDialog) {
        VolumeCompareDialog(
            surfaces = projectSurfaces,
            persian = persian,
            initialHorizontalUnit = projectHorizontalUnit,
            initialVerticalUnit = projectVerticalUnit,
            onDismiss = { showVolumeDialog = false },
            onCompare = { referenceId, comparisonId, horizontalUnit, verticalUnit ->
                showVolumeDialog = false
                scope.launch {
                    runCatching {
                        database.projectDao().updateUnits(activeProjectId, horizontalUnit.name, verticalUnit.name, System.currentTimeMillis())
                        val reference = database.surfaceDao().getById(referenceId, activeProjectId) ?: error("Reference surface not found")
                        val comparison = database.surfaceDao().getById(comparisonId, activeProjectId) ?: error("Comparison surface not found")
                        TinVolumeCalculator.compare(
                            SurfaceSnapshotCodec.decodePoints(reference.pointsJson),
                            SurfaceSnapshotCodec.decodeTriangles(reference.trianglesJson),
                            SurfaceSnapshotCodec.decodePoints(comparison.pointsJson),
                            SurfaceSnapshotCodec.decodeTriangles(comparison.trianglesJson),
                            horizontalUnit = horizontalUnit,
                            verticalUnit = verticalUnit
                        )
                    }.onSuccess { result ->
                        projectHorizontalUnit = horizontalUnit
                        projectVerticalUnit = verticalUnit
                        volumeMetrics = result
                        message = if (result.isValid) {
                            if (persian) "مقایسه انجام شد؛ خالص ${"%.3f".format(result.netVolume)} مترمکعب" else "Surface comparison complete; net ${"%.3f".format(result.netVolume)} m³"
                        } else result.error ?: if (persian) "محاسبه حجم معتبر نیست" else "Volume result is invalid"
                    }.onFailure {
                        volumeMetrics = null
                        message = if (persian) "خواندن سطح برای مقایسه ناموفق بود" else "Could not load surfaces for comparison"
                    }
                }
            }
        )
    }
    if (showBoundaryDialog) {
        BoundaryInputDialog(
            persian = persian,
            onDismiss = { showBoundaryDialog = false },
            onApply = { boundary ->
                showBoundaryDialog = false
                val sourcePoints = surfacePointsSnapshot ?: projectPoints
                val sourceTin = tinResult
                if (sourceTin == null) {
                    message = if (persian) "سطح فعالی برای برش وجود ندارد" else "No active TIN to clip"
                } else {
                    val clipped = TinBoundaryClipper.clip(sourcePoints, sourceTin.triangles, boundary)
                    if (!clipped.isUsable) {
                        message = clipped.error ?: if (persian) "برش سطح انجام نشد" else "TIN clipping failed"
                    } else {
                        val metrics = TinAnalyzer.analyze(clipped.points, clipped.triangles)
                        val now = System.currentTimeMillis()
                        val saved = SurveySurfaceEntity(
                            id = java.util.UUID.randomUUID().toString(),
                            projectId = activeProjectId,
                            name = "Clipped Surface ${projectSurfaces.size + 1}",
                            createdAt = now,
                            updatedAt = now,
                            status = "CLIPPED_TIN",
                            pointsJson = SurfaceSnapshotCodec.encodePoints(clipped.points),
                            trianglesJson = SurfaceSnapshotCodec.encodeTriangles(clipped.triangles),
                            planArea = metrics.planArea,
                            surfaceArea3d = metrics.surfaceArea3d,
                            pointCount = clipped.points.size,
                            triangleCount = clipped.triangles.size
                        )
                        scope.launch {
                            database.surfaceDao().insert(saved)
                            projectSurfaces = database.surfaceDao().getForProject(activeProjectId)
                            activeSurfaceId = saved.id
                            surfacePointsSnapshot = clipped.points
                            tinResult = TinTriangulationResult(clipped.triangles, emptyList())
                            message = if (persian) "مرز اعمال شد؛ سطح جدید ${saved.name} ذخیره شد" else "Boundary clipped and saved as ${saved.name}"
                        }
                    }
                }
            }
        )
    }
    importPayload?.let { payload ->
        ImportPreviewDialog(payload = payload, persian = persian, onDismiss = { importPayload = null }, 
onImport = { points, replaceCurrent ->
            undoSnapshot = projectPoints.toList()
            projectPoints = if (replaceCurrent) points else projectPoints + points
            if (replaceCurrent) {
                selectedPointIndex = -1
                activeSurfaceId = null
                surfacePointsSnapshot = null
                tinResult = null
                volumeMetrics = null
            }
            importPayload = null
            message = if (persian) {
                if (replaceCurrent) "مجموعه نقاط جاری با ${points.size} نقطه جایگزین شد؛ سطوح ذخیره‌شده قبلی محفوظ‌اند."
                else "${points.size} نقطه به مجموعه جاری افزوده شد."
            } else {
                if (replaceCurrent) "Current point set replaced with ${points.size} points; saved surfaces remain unchanged."
                else "${points.size} points appended to the current point set."
            }
        })
    }
    if (showAddPointDialog) {
        AddSurveyPointDialog(
            persian = persian,
            onDismiss = { showAddPointDialog = false },
            onSave = { point ->
                undoSnapshot = projectPoints.toList()
                projectPoints = projectPoints + point
                showAddPointDialog = false
                selectedPointIndex = projectPoints.lastIndex
                message = if (persian) "نقطه جدید به پروژه افزوده شد" else "New point added to project"
            }
        )
    }
    if (showEditPoint && selectedPointIndex in projectPoints.indices) {
        EditSurveyPointDialog(
            point = projectPoints[selectedPointIndex], persian = persian,
            onDismiss = { showEditPoint = false },
            onSave = { updated ->
                undoSnapshot = projectPoints.toList()
                projectPoints = projectPoints.toMutableList().also { it[selectedPointIndex] = updated }
                showEditPoint = false
                message = if (persian) "نقطه ویرایش و ذخیره شد" else "Point updated and saved"
            }
        )
    }
}


@Composable
private fun RenameSurfaceDialog(
    currentName: String,
    persian: Boolean,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit
) {
    var name by remember(currentName) { mutableStateOf(currentName) }
    val valid = name.trim().isNotEmpty() && name.trim() != currentName
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text(if (persian) "تغییر نام سطح" else "RENAME SURFACE", color = Accent) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(if (persian) "نام سطح" else "Surface name") }
            )
        },
        confirmButton = {
            TextButton(onClick = { onRename(name.trim()) }, enabled = valid) {
                Text(if (persian) "ذخیره" else "SAVE", color = Accent)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (persian) "انصراف" else "CANCEL", color = Muted) } }
    )
}

@Composable
private fun VolumeCompareDialog(
    surfaces: List<SurveySurfaceEntity>,
    persian: Boolean,
    initialHorizontalUnit: SurveyLinearUnit,
    initialVerticalUnit: SurveyLinearUnit,
    onDismiss: () -> Unit,
    onCompare: (String, String, SurveyLinearUnit, SurveyLinearUnit) -> Unit
) {
    var referenceId by remember(surfaces) { mutableStateOf(surfaces.firstOrNull()?.id.orEmpty()) }
    var comparisonId by remember(surfaces) { mutableStateOf(surfaces.getOrNull(1)?.id.orEmpty()) }
    var horizontalUnit by remember(initialHorizontalUnit) { mutableStateOf(initialHorizontalUnit) }
    var verticalUnit by remember(initialVerticalUnit) { mutableStateOf(initialVerticalUnit) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text(if (persian) "مقایسه دو سطح" else "COMPARE TWO SURFACES", color = Accent) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                Text(if (persian) "سطح مبنا" else "REFERENCE SURFACE", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                surfaces.forEach { surface ->
                    Row(Modifier.fillMaxWidth().clickable { referenceId = surface.id }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = referenceId == surface.id, onClick = { referenceId = surface.id })
                        Text(surface.name, color = Ink, fontSize = 11.sp)
                    }
                }
                HorizontalDivider(color = Color(0xFF344754))
                Text(if (persian) "واحد مختصات افقی" else "HORIZONTAL COORDINATE UNIT", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                TextButton(onClick = { horizontalUnit = horizontalUnit.next() }) {
                    Text("${if (persian) "واحد افقی" else "Horizontal"}: ${horizontalUnit.displayName}  ·  ${if (persian) "تغییر" else "CHANGE"}", color = Ink)
                }
                Text(if (persian) "واحد ارتفاعی" else "ELEVATION UNIT", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = { verticalUnit = verticalUnit.next() }) {
                    Text("${if (persian) "واحد ارتفاع" else "Vertical"}: ${verticalUnit.displayName}  ·  ${if (persian) "تغییر" else "CHANGE"}", color = Ink)
                }
                Text(
                    if (persian) "خروجی حجم و مساحت به‌ترتیب بر حسب مترمکعب و مترمربع گزارش می‌شود."
                    else "Results are normalized to cubic metres (m³) and square metres (m²).",
                    color = Muted, fontSize = 10.sp
                )
                HorizontalDivider(color = Color(0xFF344754))
                Text(if (persian) "سطح مقایسه" else "COMPARISON SURFACE", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                surfaces.forEach { surface ->
                    Row(Modifier.fillMaxWidth().clickable { comparisonId = surface.id }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = comparisonId == surface.id, onClick = { comparisonId = surface.id })
                        Text(surface.name, color = Ink, fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCompare(referenceId, comparisonId, horizontalUnit, verticalUnit) }, enabled = referenceId.isNotBlank() && comparisonId.isNotBlank() && referenceId != comparisonId) {
                Text(if (persian) "محاسبه حجم" else "CALCULATE VOLUME", color = Accent)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (persian) "انصراف" else "CANCEL", color = Muted) } }
    )
}

@Composable
private fun BoundaryInputDialog(
    persian: Boolean,
    onDismiss: () -> Unit,
    onApply: (List<TinBoundaryVertex>) -> Unit
) {
    var raw by remember { mutableStateOf("") }
    val lines = raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    val parsed = lines.mapNotNull { line ->
        val columns = line.split(Regex("[,;\\s]+"))
        if (columns.size != 2) null else {
            val e = columns[0].toDoubleOrNull()
            val n = columns[1].toDoubleOrNull()
            if (e?.isFinite() == true && n?.isFinite() == true) TinBoundaryVertex(e, n) else null
        }
    }
    val valid = lines.size >= 3 && parsed.size == lines.size
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text(if (persian) "تعریف مرز سطح" else "DEFINE SURFACE BOUNDARY", color = Accent) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (persian) "مختصات گوشه‌های مرز را به ترتیب، هر خط یک جفت E,N وارد کنید. جداکننده: فاصله یا ویرگول." else "Enter boundary vertices in order, one E,N pair per line. Use a space or comma separator.",
                    color = Muted,
                    fontSize = 11.sp
                )
                OutlinedTextField(
                    value = raw,
                    onValueChange = { raw = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    maxLines = 8,
                    placeholder = { Text("500000, 3210000\n500020, 3210000\n500020, 3210020\n500000, 3210020") }
                )
                Text(
                    if (valid) (if (persian) "${parsed.size} رأس معتبر" else "${parsed.size} valid vertices")
                    else if (persian) "حداقل سه جفت مختصات معتبر لازم است." else "At least three valid coordinate pairs are required.",
                    color = if (valid) Accent else Color(0xFFE6B85C),
                    fontSize = 10.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(parsed) }, enabled = valid) {
                Text(if (persian) "برش و ذخیره سطح جدید" else "CLIP AND SAVE", color = Accent)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (persian) "انصراف" else "CANCEL", color = Muted) } }
    )
}

@Composable
private fun AddSurveyPointDialog(
    persian: Boolean,
    onDismiss: () -> Unit,
    onSave: (SurveyPoint) -> Unit
) {
    var easting by remember { mutableStateOf("") }
    var northing by remember { mutableStateOf("") }
    var elevation by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    val e = easting.toDoubleOrNull()
    val n = northing.toDoubleOrNull()
    val z = elevation.toDoubleOrNull()
    val valid = e?.isFinite() == true && n?.isFinite() == true && z?.isFinite() == true
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text(if (persian) "افزودن نقطه" else "ADD SURVEY POINT", color = Accent) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                OutlinedTextField(easting, { easting = it }, label = { Text(if (persian) "شرقی (E)" else "Easting") }, singleLine = true)
                OutlinedTextField(northing, { northing = it }, label = { Text(if (persian) "شمالی (N)" else "Northing") }, singleLine = true)
                OutlinedTextField(elevation, { elevation = it }, label = { Text(if (persian) "ارتفاع (Z)" else "Elevation") }, singleLine = true)
                OutlinedTextField(code, { code = it }, label = { Text(if (persian) "کد نقطه" else "Point code") }, singleLine = true)
                if (!valid) Text(if (persian) "مختصات باید عدد معتبر باشند." else "Enter finite numeric coordinates.", color = Color(0xFFE6B85C), fontSize = 10.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(SurveyPoint(e!!, n!!, z!!, code.trim().ifEmpty { null }, sourceLine = 0)) }, enabled = valid) {
                Text(if (persian) "افزودن" else "ADD", color = Accent)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (persian) "انصراف" else "CANCEL", color = Muted) } }
    )
}

@Composable
private fun EditSurveyPointDialog(
    point: SurveyPoint,
    persian: Boolean,
    onDismiss: () -> Unit,
    onSave: (SurveyPoint) -> Unit
) {
    var easting by remember(point) { mutableStateOf(point.easting.toString()) }
    var northing by remember(point) { mutableStateOf(point.northing.toString()) }
    var elevation by remember(point) { mutableStateOf(point.elevation.toString()) }
    var code by remember(point) { mutableStateOf(point.code.orEmpty()) }
    val e = easting.toDoubleOrNull()
    val n = northing.toDoubleOrNull()
    val z = elevation.toDoubleOrNull()
    val valid = e?.isFinite() == true && n?.isFinite() == true && z?.isFinite() == true
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text(if (persian) "ویرایش نقطه" else "EDIT SURVEY POINT", color = Accent) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(easting, { easting = it }, label = { Text("Easting") }, singleLine = true)
                OutlinedTextField(northing, { northing = it }, label = { Text("Northing") }, singleLine = true)
                OutlinedTextField(elevation, { elevation = it }, label = { Text("Elevation / Z") }, singleLine = true)
                OutlinedTextField(code, { code = it }, label = { Text("Point code") }, singleLine = true)
                if (!valid) Text(if (persian) "مختصات باید عدد معتبر و محدود باشند." else "Coordinates must be valid finite numbers.", color = Color(0xFFE6B85C), fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(point.copy(easting = e!!, northing = n!!, elevation = z!!, code = code.trim().ifEmpty { null })) },
                enabled = valid
            ) { Text(if (persian) "ذخیره" else "SAVE", color = Accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (persian) "انصراف" else "CANCEL", color = Muted) } }
    )
}

@Composable
private fun ImportPreviewDialog(payload: ImportPayload, persian: Boolean, onDismiss: () -> Unit, onImport: (List<com.terraforge.android.survey.SurveyPoint>, Boolean) -> Unit) {
    var format by remember(payload.name) { mutableStateOf(PointFormat.XYZ) }
    var delimiter by remember(payload.name) { mutableStateOf(PointDelimiter.COMMA) }
    var replaceCurrent by remember(payload.name) { mutableStateOf(false) }
    val result = remember(payload.content, format, delimiter) { PointFileParser.parse(payload.content, format, delimiter) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = {
            Column {
                Text(if (persian) "پیش‌نمایش ورود نقاط" else "POINT IMPORT PREVIEW", color = Accent, fontWeight = FontWeight.Bold)
                Text(payload.name, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                Text(if (persian) "ساختار فایل" else "FILE FORMAT", color = Muted, fontSize = 10.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = format == PointFormat.XYZ, onClick = { format = PointFormat.XYZ }, label = { Text("XYZ") })
                    FilterChip(selected = format == PointFormat.XYZD, onClick = { format = PointFormat.XYZD }, label = { Text("XYZD") })
                }
                Text(if (persian) "جداکننده ستون‌ها" else "COLUMN DELIMITER", color = Muted, fontSize = 10.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    PointDelimiter.entries.forEach { item ->
                        FilterChip(selected = delimiter == item, onClick = { delimiter = item }, label = {
                            Text(when (item) {
                                PointDelimiter.COMMA -> ","
                                PointDelimiter.SEMICOLON -> ";"
                                PointDelimiter.TAB -> "TAB"
                                PointDelimiter.WHITESPACE -> "SPACE"
                            })
                        })
                    }
                }
                HorizontalDivider(color = Color(0xFF344754))
                Text(if (persian) "نحوه استفاده از نقاط" else "HOW TO USE IMPORTED POINTS", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth().clickable { replaceCurrent = false }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = !replaceCurrent, onClick = { replaceCurrent = false })
                    Text(if (persian) "افزودن به مجموعه نقاط فعلی" else "Append to current point set", color = Ink, fontSize = 10.sp)
                }
                Row(Modifier.fillMaxWidth().clickable { replaceCurrent = true }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = replaceCurrent, onClick = { replaceCurrent = true })
                    Column(Modifier.weight(1f)) {
                        Text(if (persian) "جایگزینی مجموعه نقاط جاری" else "Replace current point set", color = Ink, fontSize = 10.sp)
                        Text(if (persian) "برای ساخت سطح دوم؛ سطوح ذخیره‌شده قبلی حذف نمی‌شوند." else "For a separate second surface; previously saved surfaces are preserved.", color = Muted, fontSize = 8.sp)
                    }
                }
                HorizontalDivider(color = Color(0xFF344754))
                Text(
                    if (persian) "سالم: ${result.points.size}   ردشده: ${result.rejectedRows}   هشدار: ${result.warningCount}"
                    else "Accepted: ${result.points.size}   Rejected: ${result.rejectedRows}   Warnings: ${result.warningCount}",
                    color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp)
                )
                Text(if (persian) "نمونه نقاط (حداکثر ۲۰ ردیف)" else "POINT SAMPLE (UP TO 20 ROWS)", color = Accent, fontSize = 10.sp)
                result.points.take(20).forEach { point ->
                    Text(
                        "${point.sourceLine}: E ${point.easting}  N ${point.northing}  Z ${point.elevation}${point.code?.let { "  " + it } ?: ""}",
                        color = Muted, fontSize = 9.sp, modifier = Modifier.padding(vertical = 3.dp)
                    )
                }
                if (result.issues.isNotEmpty()) {
                    HorizontalDivider(color = Color(0xFF344754))
                    Text(if (persian) "گزارش خطاها" else "VALIDATION ISSUES", color = Color(0xFFE6B85C), fontSize = 10.sp)
                    result.issues.take(12).forEach { issue ->
                        Text("${issue.line}: ${issue.message}", color = Color(0xFFE6B85C), fontSize = 9.sp)
                    }
                }
                Text(
                    if (persian) "این فقط پیش‌نمایش است؛ هنوز هیچ نقطه‌ای به پروژه اضافه نشده است."
                    else "Preview only. No points have been added to the project.",
                    color = Accent, fontSize = 10.sp, modifier = Modifier.padding(top = 10.dp)
                )
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text(if (persian) "انصراف" else "CANCEL", color = Muted) }
                TextButton(onClick = { onImport(result.points, replaceCurrent) }, enabled = result.points.isNotEmpty()) {
                    Text(if (persian) { if (replaceCurrent) "جایگزینی نقاط" else "افزودن به پروژه" } else { if (replaceCurrent) "REPLACE POINTS" else "ADD TO PROJECT" }, color = Accent)
                }
            }
        }
    )
}


@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TinViewport(points: List<SurveyPoint>, result: TinTriangulationResult, selectedPointIndex: Int, persian: Boolean, verticalUnitLabel: String, onPointSelected: (Int) -> Unit) {
    var showContours by remember { mutableStateOf(true) }
    var showContourLabels by remember { mutableStateOf(true) }
    var contourInterval by remember { mutableFloatStateOf(1f) }
    var showPointNumber by remember { mutableStateOf(true) }
    var showElevation by remember { mutableStateOf(true) }
    var showDescription by remember { mutableStateOf(false) }
    var showLabelSettings by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var lastX by remember { mutableFloatStateOf(0f) }
    var lastY by remember { mutableFloatStateOf(0f) }
    var downX by remember { mutableFloatStateOf(0f) }
    var downY by remember { mutableFloatStateOf(0f) }
    var pinchDistance by remember { mutableFloatStateOf(0f) }
    var pinchCenterX by remember { mutableFloatStateOf(0f) }
    var pinchCenterY by remember { mutableFloatStateOf(0f) }
    var viewportWidth by remember { mutableFloatStateOf(0f) }
    var viewportHeight by remember { mutableFloatStateOf(0f) }
    fun clampPan() {
        if (viewportWidth > 0f) panX = panX.coerceIn(-viewportWidth * 0.45f, viewportWidth * 0.45f)
        if (viewportHeight > 0f) panY = panY.coerceIn(-viewportHeight * 0.45f, viewportHeight * 0.45f)
    }

    // Geometry and label text are stable between gestures. Cache them so the
    // Canvas redraw does not recompute contours or format every point on each frame.
    val contourSegments = remember(points, result.triangles, contourInterval, showContours) {
        if (showContours) com.terraforge.android.survey.TinContours.generate(
            points, result.triangles, contourInterval.toDouble()
        ) else emptyList()
    }
    val pointLabels = remember(points, showPointNumber, showElevation, showDescription) {
        points.mapIndexed { index, point ->
            buildList {
                if (showPointNumber) add("P-${point.id.take(6).uppercase()}")
                if (showElevation) add("%.2f".format(point.elevation))
                if (showDescription && !point.code.isNullOrBlank()) add(point.code!!)
            }.joinToString(" | ")
        }
    }

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier.fillMaxSize().onSizeChanged { viewportWidth = it.width.toFloat(); viewportHeight = it.height.toFloat() }.pointerInteropFilter { event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> { lastX = event.x; lastY = event.y; downX = event.x; downY = event.y }
                    MotionEvent.ACTION_POINTER_DOWN -> if (event.pointerCount >= 2) {
                        val dx = event.getX(0) - event.getX(1)
                        val dy = event.getY(0) - event.getY(1)
                        pinchDistance = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                        pinchCenterX = (event.getX(0) + event.getX(1)) * 0.5f
                        pinchCenterY = (event.getY(0) + event.getY(1)) * 0.5f
                    }
                    MotionEvent.ACTION_MOVE -> if (event.pointerCount >= 2) {
                        val dx = event.getX(0) - event.getX(1)
                        val dy = event.getY(0) - event.getY(1)
                        val distance = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                        if (pinchDistance > 0f && distance > 0f) zoom = (zoom * distance / pinchDistance).coerceIn(0.35f, 8f)
                        val cx = (event.getX(0) + event.getX(1)) * 0.5f
                        val cy = (event.getY(0) + event.getY(1)) * 0.5f
                        panX += cx - pinchCenterX
                        panY += cy - pinchCenterY
                        pinchDistance = distance
                        pinchCenterX = cx
                        pinchCenterY = cy
                        clampPan()
                    } else {
                        panX += event.x - lastX
                        panY += event.y - lastY
                        lastX = event.x
                        lastY = event.y
                        clampPan()
                    }
                    MotionEvent.ACTION_POINTER_UP -> {
                        pinchDistance = 0f
                        val remaining = if (event.actionIndex == 0) 1 else 0
                        lastX = event.getX(remaining); lastY = event.getY(remaining)
                    }
                    MotionEvent.ACTION_UP -> {
                        if (kotlin.math.hypot((event.x - downX).toDouble(), (event.y - downY).toDouble()) < 12.0 && viewportWidth > 0f && viewportHeight > 0f && points.isNotEmpty()) {
                            val minX = points.minOf { it.easting }
                            val maxX = points.maxOf { it.easting }
                            val minY = points.minOf { it.northing }
                            val maxY = points.maxOf { it.northing }
                            val rangeX = (maxX - minX).takeIf { it > 0.0 } ?: 1.0
                            val rangeY = (maxY - minY).takeIf { it > 0.0 } ?: 1.0
                            val margin = 28f
                            val baseScale = minOf((viewportWidth - margin * 2f) / rangeX.toFloat(), (viewportHeight - margin * 2f) / rangeY.toFloat())
                            val scale = baseScale * zoom
                            val drawingWidth = rangeX.toFloat() * scale
                            val drawingHeight = rangeY.toFloat() * scale
                            val offsetX = (viewportWidth - drawingWidth) / 2f + panX
                            val offsetY = (viewportHeight - drawingHeight) / 2f + panY
                            val screenPoints = points.map { point ->
                                com.terraforge.android.survey.TinScreenPoint(
                                    x = (offsetX + ((point.easting - minX) * scale)).toDouble(),
                                    y = (viewportHeight - offsetY - ((point.northing - minY) * scale)).toDouble()
                                )
                            }
                            com.terraforge.android.survey.TinPointPicker.nearestIndex(
                                screenPoints, event.x.toDouble(), event.y.toDouble()
                            )?.let(onPointSelected)
                        }
                        pinchDistance = 0f
                    }
                    MotionEvent.ACTION_CANCEL -> pinchDistance = 0f
                }
                true
            }
        ) {
            if (points.isEmpty() || result.triangles.isEmpty()) return@Canvas
            val minX = points.minOf { it.easting }
            val maxX = points.maxOf { it.easting }
            val minY = points.minOf { it.northing }
            val maxY = points.maxOf { it.northing }
            val rangeX = (maxX - minX).takeIf { it > 0.0 } ?: 1.0
            val rangeY = (maxY - minY).takeIf { it > 0.0 } ?: 1.0
            val margin = 28f
            val baseScale = minOf((size.width - margin * 2f) / rangeX.toFloat(), (size.height - margin * 2f) / rangeY.toFloat())
            val scale = baseScale * zoom
            val drawingWidth = rangeX.toFloat() * scale
            val drawingHeight = rangeY.toFloat() * scale
            val boundedPanX = panX.coerceIn(-size.width * 0.45f, size.width * 0.45f)
            val boundedPanY = panY.coerceIn(-size.height * 0.45f, size.height * 0.45f)
            val offsetX = (size.width - drawingWidth) / 2f + boundedPanX
            val offsetY = (size.height - drawingHeight) / 2f + boundedPanY
            fun screen(index: Int): Offset {
                val p = points[index]
                return Offset(offsetX + ((p.easting - minX) * scale).toFloat(), size.height - offsetY - ((p.northing - minY) * scale).toFloat())
            }
            result.triangles.forEach { triangle ->
                if (triangle.a !in points.indices || triangle.b !in points.indices || triangle.c !in points.indices) return@forEach
                val a = screen(triangle.a); val b = screen(triangle.b); val c = screen(triangle.c)
                drawLine(Color(0xFF39C6B0), a, b, 2f)
                drawLine(Color(0xFF39C6B0), b, c, 2f)
                drawLine(Color(0xFF39C6B0), c, a, 2f)
            }
            contourSegments.forEach { segment ->
                val a = Offset(offsetX + ((segment.startEasting - minX) * scale).toFloat(), size.height - offsetY - ((segment.startNorthing - minY) * scale).toFloat())
                val b = Offset(offsetX + ((segment.endEasting - minX) * scale).toFloat(), size.height - offsetY - ((segment.endNorthing - minY) * scale).toFloat())
                val major = com.terraforge.android.survey.TinContours.isMajor(segment.elevation, contourInterval.toDouble())
                drawLine(if (major) Color(0xFFFFC45C) else Color(0xFF48AFA5), a, b, if (major) 3.0f else 1.25f)
                if (showContourLabels && major && kotlin.math.hypot((b.x - a.x).toDouble(), (b.y - a.y).toDouble()) >= 72.0) {
                    drawContext.canvas.nativeCanvas.drawText(
                        "%.2f".format(segment.elevation),
                        (a.x + b.x) * 0.5f,
                        (a.y + b.y) * 0.5f - 3f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = android.graphics.Color.WHITE
                            textSize = 21f
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            setShadowLayer(3f, 1f, 1f, android.graphics.Color.BLACK)
                        }
                    )
                }
            }
            points.forEachIndexed { index, point ->
                val p = screen(index)
                if (index == selectedPointIndex) drawCircle(Color(0xFF39C6B0), 8f, p)
                drawCircle(if (index == selectedPointIndex) Color.White else Color(0xFFE6B85C), if (index == selectedPointIndex) 5.2f else 4.5f, p)
                drawCircle(Color(0xFF0B131A), 1.8f, p)
                val label = pointLabels[index]
                if (label.isNotEmpty()) {
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        p.x + 7f,
                        p.y - 7f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = android.graphics.Color.WHITE
                            textSize = 25f
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            setShadowLayer(3f, 1f, 1f, android.graphics.Color.BLACK)
                        }
                    )
                }
            }
        }
        Column(Modifier.align(Alignment.TopStart).padding(8.dp).background(Panel.copy(alpha = 0.96f), RoundedCornerShape(8.dp)).padding(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showContours = !showContours }, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 0.dp)) {
                    Text(if (persian) { if (showContours) "منحنی میزان روشن" else "منحنی میزان خاموش" } else { if (showContours) "CONTOURS ON" else "CONTOURS OFF" }, color = if (showContours) Accent else Muted, fontSize = 8.sp)
                }
                TextButton(onClick = { contourInterval = when (contourInterval) { 0.5f -> 1f; 1f -> 2f; else -> 0.5f } }, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 0.dp)) {
                    Text(if (persian) "فاصله ${contourInterval} $verticalUnitLabel" else "CI ${contourInterval} $verticalUnitLabel", color = Ink, fontSize = 8.sp)
                }
                TextButton(onClick = { showLabelSettings = !showLabelSettings }, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 0.dp)) {
                    Text(if (persian) "برچسب‌ها" else "LABELS", color = Accent, fontSize = 8.sp)
                }
            }
            if (showLabelSettings) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { showPointNumber = !showPointNumber }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) { Text(if (persian) { if (showPointNumber) "شماره ✓" else "شماره" } else { if (showPointNumber) "No ✓" else "No" }, color = Ink, fontSize = 8.sp) }
                    TextButton(onClick = { showElevation = !showElevation }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) { Text(if (persian) { if (showElevation) "ارتفاع ✓" else "ارتفاع" } else { if (showElevation) "Z ✓" else "Z" }, color = Ink, fontSize = 8.sp) }
                    TextButton(onClick = { showDescription = !showDescription }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) { Text(if (persian) { if (showDescription) "شرح ✓" else "شرح" } else { if (showDescription) "Desc ✓" else "Desc" }, color = Ink, fontSize = 8.sp) }
                    TextButton(onClick = { showContourLabels = !showContourLabels }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) { Text(if (persian) { if (showContourLabels) "عدد منحنی ✓" else "عدد منحنی" } else { if (showContourLabels) "Contour Z ✓" else "Contour Z" }, color = Ink, fontSize = 8.sp) }
                }
            }
        }
        Column(Modifier.align(Alignment.BottomEnd).padding(10.dp).background(Panel.copy(alpha = 0.94f), RoundedCornerShape(8.dp))) {
            IconButton(onClick = { zoom = (zoom * 1.25f).coerceAtMost(8f) }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = Accent)
            }
            IconButton(onClick = { zoom = (zoom / 1.25f).coerceAtLeast(0.35f) }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = Accent)
            }
            IconButton(onClick = { zoom = 1f; panX = 0f; panY = 0f }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.CenterFocusStrong, contentDescription = "Reset view", tint = Muted)
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun Tin3DViewport(points: List<SurveyPoint>, result: TinTriangulationResult) {
    var yaw by remember { mutableFloatStateOf(0f) }
    var pitch by remember { mutableFloatStateOf(0.72f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    var lastX by remember { mutableFloatStateOf(0f) }
    var lastY by remember { mutableFloatStateOf(0f) }
    var pinchDistance by remember { mutableFloatStateOf(0f) }
    var pinchCenterX by remember { mutableFloatStateOf(0f) }
    var pinchCenterY by remember { mutableFloatStateOf(0f) }
    var viewportWidth by remember { mutableFloatStateOf(0f) }
    var viewportHeight by remember { mutableFloatStateOf(0f) }
    fun clampPan() {
        if (viewportWidth > 0f) panX = panX.coerceIn(-viewportWidth * 0.45f, viewportWidth * 0.45f)
        if (viewportHeight > 0f) panY = panY.coerceIn(-viewportHeight * 0.45f, viewportHeight * 0.45f)
    }

    Box(Modifier.fillMaxSize()) {
    Canvas(
        Modifier.fillMaxSize().onSizeChanged { viewportWidth = it.width.toFloat(); viewportHeight = it.height.toFloat() }.pointerInteropFilter { event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastX = event.x
                    lastY = event.y
                }
                MotionEvent.ACTION_POINTER_DOWN -> if (event.pointerCount >= 2) {
                    val dx = event.getX(0) - event.getX(1)
                    val dy = event.getY(0) - event.getY(1)
                    pinchDistance = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                    pinchCenterX = (event.getX(0) + event.getX(1)) * 0.5f
                    pinchCenterY = (event.getY(0) + event.getY(1)) * 0.5f
                }
                MotionEvent.ACTION_MOVE -> if (event.pointerCount >= 2) {
                    val dx = event.getX(0) - event.getX(1)
                    val dy = event.getY(0) - event.getY(1)
                    val currentDistance = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                    if (pinchDistance > 0f && currentDistance > 0f) {
                        zoom = (zoom * currentDistance / pinchDistance).coerceIn(0.45f, 5f)
                    }
                    val centerX = (event.getX(0) + event.getX(1)) * 0.5f
                    val centerY = (event.getY(0) + event.getY(1)) * 0.5f
                    panX += centerX - pinchCenterX
                    panY += centerY - pinchCenterY
                    pinchDistance = currentDistance
                    pinchCenterX = centerX
                    pinchCenterY = centerY
                    clampPan()
                } else {
                    val dx = event.x - lastX
                    val dy = event.y - lastY
                    yaw += dx * 0.008f
                    pitch = (pitch + dy * 0.004f).coerceIn(0.12f, 1.48f)
                    lastX = event.x
                    lastY = event.y
                }
                MotionEvent.ACTION_POINTER_UP -> {
                    pinchDistance = 0f
                    val remaining = if (event.actionIndex == 0) 1 else 0
                    lastX = event.getX(remaining)
                    lastY = event.getY(remaining)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> pinchDistance = 0f
            }
            true
        }
    ) {
        if (points.isEmpty() || result.triangles.isEmpty()) return@Canvas
        val validPoints = points.filter { it.easting.isFinite() && it.northing.isFinite() && it.elevation.isFinite() }
        if (validPoints.size < 3) return@Canvas
        val minX = validPoints.minOf { it.easting }
        val maxX = validPoints.maxOf { it.easting }
        val minY = validPoints.minOf { it.northing }
        val maxY = validPoints.maxOf { it.northing }
        val minZ = validPoints.minOf { it.elevation }
        val maxZ = validPoints.maxOf { it.elevation }
        val rangeX = (maxX - minX).takeIf { it > 0.0 } ?: 1.0
        val rangeY = (maxY - minY).takeIf { it > 0.0 } ?: 1.0
        val rangeXY = maxOf(rangeX, rangeY)
        val rangeZ = (maxZ - minZ).takeIf { it > rangeXY * 1e-8 } ?: rangeXY * 0.12
        val cosYaw = kotlin.math.cos(yaw)
        val sinYaw = kotlin.math.sin(yaw)
        val cosPitch = kotlin.math.cos(pitch)
        val sinPitch = kotlin.math.sin(pitch)

        val projected = points.map { point ->
            val x = ((point.easting - (minX + maxX) * 0.5) / rangeX).toFloat()
            val y = ((point.northing - (minY + maxY) * 0.5) / rangeY).toFloat()
            val z = ((point.elevation - (minZ + maxZ) * 0.5) / rangeZ).toFloat() * 0.65f
            val rotatedX = x * cosYaw - y * sinYaw
            val rotatedY = x * sinYaw + y * cosYaw
            Offset(rotatedX, rotatedY * sinPitch - z * cosPitch)
        }
        val minPX = projected.minOf { it.x }
        val maxPX = projected.maxOf { it.x }
        val minPY = projected.minOf { it.y }
        val maxPY = projected.maxOf { it.y }
        val spanX = (maxPX - minPX).takeIf { it > 1e-6f } ?: 1f
        val spanY = (maxPY - minPY).takeIf { it > 1e-6f } ?: 1f
        val margin = 30f
        val baseScale = minOf((size.width - margin * 2f) / spanX, (size.height - margin * 2f) / spanY)
        val scale = baseScale * zoom
        val boundedPanX = panX.coerceIn(-size.width * 0.45f, size.width * 0.45f)
        val boundedPanY = panY.coerceIn(-size.height * 0.45f, size.height * 0.45f)
        val offsetX = (size.width - spanX * scale) * 0.5f + boundedPanX
        val offsetY = (size.height - spanY * scale) * 0.5f + boundedPanY
        val screen = projected.map { p ->
            Offset(offsetX + (p.x - minPX) * scale, size.height - offsetY - (p.y - minPY) * scale)
        }

        result.triangles.forEach { face ->
            if (face.a !in screen.indices || face.b !in screen.indices || face.c !in screen.indices) return@forEach
            val a = screen[face.a]
            val b = screen[face.b]
            val c = screen[face.c]
            val path = Path().apply {
                moveTo(a.x, a.y)
                lineTo(b.x, b.y)
                lineTo(c.x, c.y)
                close()
            }
            val meanZ = (points[face.a].elevation + points[face.b].elevation + points[face.c].elevation) / 3.0
            val ratio = if (maxZ > minZ) ((meanZ - minZ) / (maxZ - minZ)).toFloat().coerceIn(0f, 1f) else 0.5f
            val faceColor = Color(0.10f + ratio * 0.12f, 0.20f + ratio * 0.24f, 0.25f + ratio * 0.30f, 0.82f)
            drawPath(path, faceColor)
            drawLine(Color(0xFF39C6B0), a, b, 1.4f)
            drawLine(Color(0xFF39C6B0), b, c, 1.4f)
            drawLine(Color(0xFF39C6B0), c, a, 1.4f)
        }
        screen.forEach { drawCircle(Color(0xFFE6B85C), 3.2f, it) }
    }
    Column(
        Modifier.align(Alignment.BottomEnd).padding(10.dp)
            .background(Panel.copy(alpha = 0.94f), RoundedCornerShape(8.dp))
    ) {
        IconButton(onClick = { zoom = (zoom * 1.25f).coerceAtMost(5f) }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Default.Add, contentDescription = "Zoom in 3D", tint = Accent)
        }
        IconButton(onClick = { zoom = (zoom / 1.25f).coerceAtLeast(0.45f) }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Default.Remove, contentDescription = "Zoom out 3D", tint = Accent)
        }
        IconButton(
            onClick = { yaw = 0f; pitch = 0.72f; zoom = 1f; panX = 0f; panY = 0f },
            modifier = Modifier.size(40.dp)
        ) {
            Icon(Icons.Default.CenterFocusStrong, contentDescription = "Reset 3D view", tint = Muted)
        }
    }
    }
}

@Composable
private fun CadViewport() {
    Canvas(Modifier.fillMaxSize()) {
        val step = 34f
        var x = 0f
        while (x < size.width) { drawLine(Color(0xFF1C2A34), Offset(x, 0f), Offset(x, size.height), 1f); x += step }
        var y = 0f
        while (y < size.height) { drawLine(Color(0xFF1C2A34), Offset(0f, y), Offset(size.width, y), 1f); y += step }
        val pts = listOf(
            Offset(size.width*.18f,size.height*.68f), Offset(size.width*.36f,size.height*.25f),
            Offset(size.width*.58f,size.height*.18f), Offset(size.width*.82f,size.height*.42f),
            Offset(size.width*.72f,size.height*.78f), Offset(size.width*.43f,size.height*.72f)
        )
        val edges = listOf(0 to 1,1 to 2,2 to 3,3 to 4,4 to 5,5 to 0,0 to 2,0 to 5,1 to 5,2 to 5,2 to 4,3 to 5)
        edges.forEach { (a,b) -> drawLine(Color(0xFF287E78),pts[a],pts[b],1.6f) }
        pts.forEachIndexed { i,p ->
            drawCircle(if (i==2) Accent else Color(0xFFE6B85C), 4.5f,p)
            drawCircle(Color(0xFF0B131A), 1.8f,p)
        }
        drawLine(Accent,Offset(18f,size.height-22f),Offset(70f,size.height-22f),2f)
        drawLine(Color(0xFFE6B85C),Offset(18f,size.height-22f),Offset(18f,size.height-65f),2f)
    }
}
