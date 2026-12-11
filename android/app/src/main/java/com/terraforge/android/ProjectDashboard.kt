package com.terraforge.android

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.terraforge.android.data.SurveyProjectEntity

private val DashboardBg = Color(0xFF101820)
private val DashboardPanel = Color(0xFF1A2732)
private val DashboardAccent = Color(0xFF39C6B0)
private val DashboardMuted = Color(0xFF91A4B3)
private val DashboardInk = Color(0xFFEAF1F5)

@Composable
internal fun ProjectDashboard(
    projects: List<SurveyProjectEntity>,
    persian: Boolean,
    onCreate: (String) -> Unit,
    onOpen: (SurveyProjectEntity) -> Unit,
    onRename: (SurveyProjectEntity, String) -> Unit,
    onDelete: (SurveyProjectEntity) -> Unit,
    onLanguageToggle: () -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<SurveyProjectEntity?>(null) }
    var deleting by remember { mutableStateOf<SurveyProjectEntity?>(null) }

    Column(Modifier.fillMaxSize().background(DashboardBg).verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("TERRAFORGE", color = DashboardAccent, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Text(if (persian) "محیط حرفه‌ای نقشه‌برداری" else "SURVEYING PROJECT ENVIRONMENT", color = DashboardMuted, fontSize = 10.sp, letterSpacing = 1.sp)
            }
            TextButton(onClick = onLanguageToggle) {
                Icon(Icons.Default.Language, null, tint = DashboardAccent)
                Spacer(Modifier.width(4.dp))
                Text(if (persian) "English" else "فارسی", color = DashboardAccent)
            }
        }
        Spacer(Modifier.height(30.dp))
        Text(if (persian) "پروژه‌های من" else "MY PROJECTS", color = DashboardInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            if (persian) "پروژه نقشه‌برداری موردنظر را باز کنید یا پروژه تازه بسازید."
            else "Open a surveying project or create a new workspace.",
            color = DashboardMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp)
        )
        Spacer(Modifier.height(18.dp))
        Card(
            modifier = Modifier.fillMaxWidth().clickable { showCreate = true },
            colors = CardDefaults.cardColors(containerColor = Color(0xFF173B39)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Add, null, tint = DashboardAccent, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (persian) "ایجاد پروژه جدید" else "CREATE NEW PROJECT", color = DashboardInk, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(if (persian) "فضای کاری مستقل با نقاط و داده‌های جداگانه" else "Independent workspace for points and survey data", color = DashboardMuted, fontSize = 10.sp)
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (persian) "فهرست پروژه‌ها" else "PROJECT LIBRARY", color = DashboardAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("${projects.size}", color = DashboardMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(8.dp))
        if (projects.isEmpty()) {
            Text(if (persian) "پروژه‌ای ثبت نشده است." else "No projects yet.", color = DashboardMuted, modifier = Modifier.padding(12.dp))
        }
        projects.forEach { project ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                colors = CardDefaults.cardColors(containerColor = DashboardPanel),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Folder, null, tint = DashboardAccent, modifier = Modifier.size(25.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f).clickable { onOpen(project) }) {
                        Text(project.name, color = DashboardInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text(
                            (if (persian) "آخرین تغییر: " else "Updated: ") + java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(project.updatedAt)),
                            color = DashboardMuted, fontSize = 9.sp
                        )
                    }
                    TextButton(onClick = { onOpen(project) }) { Text(if (persian) "بازکردن" else "OPEN", color = DashboardAccent, fontSize = 10.sp) }
                    IconButton(onClick = { editing = project }) { Icon(Icons.Default.Edit, null, tint = DashboardMuted) }
                    IconButton(onClick = { deleting = project }, enabled = projects.size > 1) { Icon(Icons.Default.Delete, null, tint = if (projects.size > 1) Color(0xFFE58B83) else DashboardMuted) }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            if (persian) "یادآوری: ابزارهای سطح، حجم و خروجی تا زمان پیاده‌سازی و آزمون مستقل، محاسبات آماده نقشه‌برداری محسوب نمی‌شوند."
            else "Note: surface, volume and export tools are not survey-ready until implemented and independently validated.",
            color = DashboardMuted, fontSize = 10.sp
        )
    }

    if (showCreate) ProjectNameDialog(
        title = if (persian) "پروژه جدید" else "NEW PROJECT",
        confirm = if (persian) "ایجاد" else "CREATE",
        persian = persian,
        onDismiss = { showCreate = false },
        onConfirm = { name -> onCreate(name); showCreate = false }
    )
    editing?.let { project ->
        ProjectNameDialog(
            title = if (persian) "تغییر نام پروژه" else "RENAME PROJECT",
            initial = project.name,
            confirm = if (persian) "ذخیره" else "SAVE",
            persian = persian,
            onDismiss = { editing = null },
            onConfirm = { name -> onRename(project, name); editing = null }
        )
    }
    deleting?.let { project ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            containerColor = DashboardPanel,
            title = { Text(if (persian) "حذف پروژه؟" else "DELETE PROJECT?", color = DashboardAccent) },
            text = { Text(if (persian) "تمام نقاط و داده‌های وابسته به «${project.name}» حذف می‌شوند. این عمل قابل بازگشت نیست." else "All points and related data in “${project.name}” will be deleted. This cannot be undone.", color = DashboardInk) },
            confirmButton = {
                TextButton(onClick = { onDelete(project); deleting = null }) { Text(if (persian) "حذف پروژه" else "DELETE", color = Color(0xFFE58B83)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(if (persian) "انصراف" else "CANCEL", color = DashboardMuted) } }
        )
    }
}

@Composable
private fun ProjectNameDialog(
    title: String,
    initial: String = "",
    confirm: String,
    persian: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(title, initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DashboardPanel,
        title = { Text(title, color = DashboardAccent) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(if (persian) "نام پروژه" else "Project name") }
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name.trim()) }, enabled = name.trim().isNotEmpty()) { Text(confirm, color = DashboardAccent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (persian) "انصراف" else "CANCEL", color = DashboardMuted) } }
    )
}
