package com.sstg.aneesinstitution.ui.screens

import android.app.DatePickerDialog
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sstg.aneesinstitution.data.StudentEntity
import com.sstg.aneesinstitution.viewmodel.AneesViewModel
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    viewModel: AneesViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val students by viewModel.students.collectAsState()
    val attendanceHistory by viewModel.attendanceHistory.collectAsState()
    val leaveReasons by viewModel.leaveReasons.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    
    val calendar = Calendar.getInstance()
    val todayStr = String.format(Locale.US, "%04d-%02d-%02d", calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.DAY_OF_MONTH))
    var selectedDate by remember { mutableStateOf(todayStr) }

    // Map of studentId to status for current marking date
    val attendanceMap = remember { mutableStateMapOf<Long, String>() }
    var saveMessage by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }

    // Selected date for editing in History tab
    var editingDate by remember { mutableStateOf<String?>(null) }
    val editAttendanceMap = remember { mutableStateMapOf<Long, String>() }

    // Selected date for editing leave reason in History tab
    var editingLeaveDate by remember { mutableStateOf<String?>(null) }
    var editingLeaveReasonInput by remember { mutableStateOf("") }

    // Delete confirmation for history date
    var dateToDelete by remember { mutableStateOf<String?>(null) }

    // Leave reason dialog state
    var showLeaveDialog by remember { mutableStateOf(false) }
    var currentLeaveReasonInput by remember { mutableStateOf("") }

    // Selected Year and Month in History tab
    var selectedHistoryYear by remember { mutableStateOf<String?>(null) }
    var selectedHistoryMonth by remember { mutableStateOf<String?>(null) }

    val groupedAttendanceByYearAndMonth = remember(attendanceHistory) {
        attendanceHistory.entries
            .groupBy { entry ->
                val cleanDate = entry.key.replace("/", "-")
                val parts = cleanDate.split("-")
                if (parts.isNotEmpty() && parts[0].length == 4) parts[0] else "Other"
            }
            .mapValues { yearEntry ->
                yearEntry.value
                    .groupBy { entry ->
                        val cleanDate = entry.key.replace("/", "-")
                        val parts = cleanDate.split("-")
                        if (parts.size >= 2) {
                            val yr = parts[0].padStart(4, '0')
                            val mo = parts[1].padStart(2, '0')
                            "$yr-$mo"
                        } else "Other"
                    }
                    .mapValues { monthEntry ->
                        monthEntry.value.sortedByDescending { it.key.replace("/", "-") }
                    }
                    .toSortedMap(compareByDescending { it })
            }
            .toSortedMap(compareByDescending { it })
    }

    fun formatMonthTitle(monthKey: String): String {
        try {
            val parts = monthKey.split("-")
            if (parts.size == 2) {
                val year = parts[0].toInt()
                val month = parts[1].toInt()
                val cal = Calendar.getInstance()
                cal.set(Calendar.YEAR, year)
                cal.set(Calendar.MONTH, month - 1)
                val monthName = cal.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.US) ?: "Month $month"
                return "$monthName $year"
            }
        } catch (_: Exception) {}
        return monthKey
    }

    BackHandler(enabled = selectedTab == 1 && (selectedHistoryMonth != null || selectedHistoryYear != null)) {
        if (selectedHistoryMonth != null) {
            selectedHistoryMonth = null
        } else if (selectedHistoryYear != null) {
            selectedHistoryYear = null
        }
    }

    // Initialize default status as Present for all students whenever date or student list changes
    LaunchedEffect(students, selectedDate) {
        students.forEach { student ->
            attendanceMap[student.id] = "Present"
        }
    }

    val currentLeaveReason = leaveReasons[selectedDate] ?: ""

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Attendance Management") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Mark Attendance", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Attendance History", fontWeight = FontWeight.Bold) }
                )
            }

            when (selectedTab) {
                0 -> {
                    // TAB 1: Mark Attendance
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    val cal = Calendar.getInstance()
                                    DatePickerDialog(
                                        context,
                                        { _, year, month, dayOfMonth ->
                                            selectedDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                                        },
                                        cal.get(Calendar.YEAR),
                                        cal.get(Calendar.MONTH),
                                        cal.get(Calendar.DAY_OF_MONTH)
                                    ).show()
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(38.dp)
                            ) {
                                Text(selectedDate, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            Button(
                                onClick = {
                                    currentLeaveReasonInput = currentLeaveReason
                                    showLeaveDialog = true
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(38.dp)
                            ) {
                                Text(if (currentLeaveReason.isBlank()) "Add Leave Reason" else "Edit Leave Reason", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (currentLeaveReason.isNotBlank()) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Holiday / Leave Reason:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                                    Text(currentLeaveReason, color = MaterialTheme.colorScheme.onErrorContainer)
                                }
                            }
                        }

                        if (students.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No students available. Please add students first.")
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                items(students) { student ->
                                    val status = attendanceMap[student.id] ?: "Present"
                                    AttendanceRow8020(
                                        student = student,
                                        currentStatus = status,
                                        onStatusChange = { newStatus ->
                                            attendanceMap[student.id] = newStatus
                                        }
                                    )
                                }
                            }

                            // Enter Attendance Button at bottom
                            Button(
                                onClick = {
                                    if (students.isEmpty()) {
                                        saveMessage = "Error: Student list is empty. Please wait for students to load from cloud."
                                        return@Button
                                    }
                                    val dateMap = mutableMapOf<Long, String>()
                                    students.forEach { student ->
                                        val st = attendanceMap[student.id] ?: "Present"
                                        dateMap[student.id] = st
                                    }
                                    viewModel.markAttendanceForDate(selectedDate, dateMap) { success, errorMsg ->
                                        if (success) {
                                            students.forEach { student ->
                                                attendanceMap[student.id] = "Present"
                                            }
                                            saveMessage = "Attendance for $selectedDate successfully saved to Cloud!"
                                        } else {
                                            saveMessage = "Cloud sync failed: $errorMsg"
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Text("Enter Attendance", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                1 -> {
                    // TAB 2: History & Edit (3-Level Structure: Year -> Month -> Day)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (selectedHistoryYear == null) {
                            // LEVEL 1: Year Boxes View
                            Text("Yearly Attendance History:", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                            if (groupedAttendanceByYearAndMonth.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("No attendance history recorded yet.")
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(groupedAttendanceByYearAndMonth.entries.toList()) { (yearKey, monthsMap) ->
                                        val totalMonths = monthsMap.size

                                        var totalPresent = 0
                                        var totalAbsent = 0
                                        var totalLeave = 0

                                        monthsMap.values.forEach { daysList ->
                                            daysList.forEach { entry ->
                                                val dKey = entry.key
                                                val r = leaveReasons[dKey] ?: leaveReasons[dKey.replace("/", "-")] ?: leaveReasons[dKey.replace("-", "/")]
                                                if (r.isNullOrBlank()) {
                                                    val map = entry.value
                                                    totalPresent += map.values.count { it.equals("Present", true) || it.equals("P", true) }
                                                    totalAbsent += map.values.count { it.equals("Absent", true) }
                                                    totalLeave += map.values.count { it.equals("Leave", true) }
                                                }
                                            }
                                        }

                                        val totalValid = totalPresent + totalAbsent
                                        val yearPct = if (totalValid > 0) ((totalPresent.toFloat() / totalValid) * 100).toInt() else 0

                                        Card(
                                            onClick = { selectedHistoryYear = yearKey },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("$yearKey Attendance", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                                    Surface(
                                                        shape = MaterialTheme.shapes.small,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                                    ) {
                                                        Text(
                                                            text = "$yearPct%",
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 14.sp,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("$totalMonths Month${if (totalMonths > 1) "s" else ""} Recorded", fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                                                    Text("Tap to view months ›", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                                }

                                                HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f))

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("Present: $totalPresent", fontSize = 12.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                                                    Text("Absent: $totalAbsent", fontSize = 12.sp, color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
                                                    Text("Leave: $totalLeave", fontSize = 12.sp, color = Color(0xFFEF6C00), fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (selectedHistoryMonth == null) {
                            // LEVEL 2: Month Boxes View for Selected Year
                            val yearKey = selectedHistoryYear!!
                            val monthsMap = groupedAttendanceByYearAndMonth[yearKey] ?: emptyMap()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = { selectedHistoryYear = null },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Back to Years", fontWeight = FontWeight.Bold)
                                }
                                Text("$yearKey Months", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                            }

                            if (monthsMap.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("No attendance history recorded for $yearKey.")
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(monthsMap.entries.toList()) { (monthKey, daysList) ->
                                        val monthTitle = formatMonthTitle(monthKey)
                                        val daysCount = daysList.size

                                        var totalPresent = 0
                                        var totalAbsent = 0
                                        var totalLeave = 0

                                        daysList.forEach { entry ->
                                            val dKey = entry.key
                                            val r = leaveReasons[dKey] ?: leaveReasons[dKey.replace("/", "-")] ?: leaveReasons[dKey.replace("-", "/")]
                                            if (r.isNullOrBlank()) {
                                                val map = entry.value
                                                totalPresent += map.values.count { it.equals("Present", true) || it.equals("P", true) }
                                                totalAbsent += map.values.count { it.equals("Absent", true) }
                                                totalLeave += map.values.count { it.equals("Leave", true) }
                                            }
                                        }

                                        val totalValid = totalPresent + totalAbsent
                                        val monthPct = if (totalValid > 0) ((totalPresent.toFloat() / totalValid) * 100).toInt() else 0

                                        Card(
                                            onClick = { selectedHistoryMonth = monthKey },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(monthTitle, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                                    Surface(
                                                        shape = MaterialTheme.shapes.small,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                                    ) {
                                                        Text(
                                                            text = "$monthPct%",
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 14.sp,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("$daysCount Day${if (daysCount > 1) "s" else ""} Recorded", fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                                                    Text("Tap to view days ›", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                                }

                                                HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f))

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("Present: $totalPresent", fontSize = 12.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                                                    Text("Absent: $totalAbsent", fontSize = 12.sp, color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
                                                    Text("Leave: $totalLeave", fontSize = 12.sp, color = Color(0xFFEF6C00), fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // LEVEL 3: Day-wise view for selected month
                            val yearKey = selectedHistoryYear!!
                            val monthKey = selectedHistoryMonth!!
                            val monthsMap = groupedAttendanceByYearAndMonth[yearKey]
                            val currentMonthDays = monthsMap?.get(monthKey) ?: emptyList()
                            val monthTitle = formatMonthTitle(monthKey)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = { selectedHistoryMonth = null },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Back to Months", fontWeight = FontWeight.Bold)
                                }
                                Text(monthTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                            }

                            if (currentMonthDays.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("No attendance records for $monthTitle.")
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(currentMonthDays) { entry ->
                                        val date = entry.key
                                        val map = entry.value
                                        val reason = leaveReasons[date] ?: leaveReasons[date.replace("/", "-")] ?: leaveReasons[date.replace("-", "/")]
                                        val isLeaveDate = !reason.isNullOrBlank()

                                        val presentCount = map.values.count { it.equals("Present", true) || it.equals("P", true) }
                                        val absentCount = map.values.count { it.equals("Absent", true) }
                                        val leaveCount = map.values.count { it.equals("Leave", true) }

                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("Date: $date", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                                    Row {
                                                        if (!isLeaveDate) {
                                                            IconButton(onClick = {
                                                                val absentStudents = students.filter { map[it.id] == "Absent" }
                                                                val textToCopy = buildString {
                                                                    append("Date: $date\n")
                                                                    append("Today Absentees:\n")
                                                                    if (absentStudents.isEmpty()) {
                                                                        append("None")
                                                                    } else {
                                                                        absentStudents.forEachIndexed { index, student ->
                                                                            append("${index + 1}. ${student.name} (${student.studentClass})\n")
                                                                        }
                                                                    }
                                                                }
                                                                val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                                                val clipData = android.content.ClipData.newPlainText("Absentees", textToCopy)
                                                                clipboardManager.setPrimaryClip(clipData)
                                                                saveMessage = "Absentees copied to clipboard!"
                                                            }) {
                                                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Absentees", tint = MaterialTheme.colorScheme.secondary)
                                                            }
                                                        }
                                                        IconButton(onClick = {
                                                            if (isLeaveDate) {
                                                                editingLeaveDate = date
                                                                editingLeaveReasonInput = reason ?: ""
                                                            } else {
                                                                editingDate = date
                                                                editAttendanceMap.clear()
                                                                editAttendanceMap.putAll(map)
                                                            }
                                                        }) {
                                                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                                                        }
                                                        IconButton(onClick = { dateToDelete = date }) {
                                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                                        }
                                                    }
                                                }

                                                if (isLeaveDate) {
                                                    Card(
                                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Column(modifier = Modifier.padding(10.dp)) {
                                                            Text("Holiday / Leave Reason:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 13.sp)
                                                            Text(reason!!, color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 14.sp)
                                                        }
                                                    }
                                                } else {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text("Present: $presentCount", fontSize = 13.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                                                        Text("Absent: $absentCount", fontSize = 13.sp, color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
                                                        Text("Leave: $leaveCount", fontSize = 13.sp, color = Color(0xFFEF6C00), fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit Student Attendance Dialog
    if (editingDate != null) {
        AlertDialog(
            onDismissRequest = { editingDate = null },
            title = { Text("Edit Attendance for $editingDate") },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    items(students) { student ->
                        val currentSt = editAttendanceMap[student.id] ?: "Present"
                        AttendanceRow8020(
                            student = student,
                            currentStatus = currentSt,
                            onStatusChange = { newSt ->
                                editAttendanceMap[student.id] = newSt
                            }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.markAttendanceForDate(editingDate!!, editAttendanceMap) { success, _ ->
                        if (success) saveMessage = "Attendance updated successfully!"
                    }
                    editingDate = null
                }) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingDate = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Edit Leave Reason Dialog (for history items)
    if (editingLeaveDate != null) {
        AlertDialog(
            onDismissRequest = { editingLeaveDate = null },
            title = { Text("Edit Leave / Holiday Reason for $editingLeaveDate") },
            text = {
                OutlinedTextField(
                    value = editingLeaveReasonInput,
                    onValueChange = { editingLeaveReasonInput = it },
                    label = { Text("Reason (e.g., Gandhi Jayanti Holiday)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.setLeaveReason(editingLeaveDate!!, editingLeaveReasonInput)
                    saveMessage = "Leave reason updated for $editingLeaveDate"
                    editingLeaveDate = null
                }) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingLeaveDate = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Attendance Confirmation Dialog
    if (dateToDelete != null) {
        AlertDialog(
            onDismissRequest = { dateToDelete = null },
            title = { Text("Confirm Delete") },
            text = { Text("Are you sure you want to delete attendance record for $dateToDelete?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.deleteAttendanceForDate(dateToDelete!!) { success, _ ->
                            if (success) saveMessage = "Attendance record deleted."
                        }
                        dateToDelete = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { dateToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Leave Reason Dialog (Mark Attendance tab)
    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("Set Leave / Holiday Reason for $selectedDate") },
            text = {
                OutlinedTextField(
                    value = currentLeaveReasonInput,
                    onValueChange = { currentLeaveReasonInput = it },
                    label = { Text("Reason (e.g., Gandhi Jayanti Holiday)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.setLeaveReason(selectedDate, currentLeaveReasonInput)
                    showLeaveDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (saveMessage.isNotBlank()) {
        LaunchedEffect(saveMessage) {
            snackbarHostState.showSnackbar(saveMessage)
            saveMessage = ""
        }
    }
}

@Composable
fun AttendanceRow8020(
    student: StudentEntity,
    currentStatus: String,
    onStatusChange: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column {
                Text(student.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                val isHigherSec = student.studentClass.contains("11th", true) || student.studentClass.contains("12th", true)
                val hasValidGroup = student.groupName.isNotBlank() && !student.groupName.equals("None", true) && !student.groupName.equals("General", true)
                val displayText = if (isHigherSec && hasValidGroup) "Class: ${student.studentClass} (${student.groupName})" else "Class: ${student.studentClass}"
                Text(displayText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Present", "Absent", "Leave").forEach { status ->
                    val isSelected = currentStatus == status
                    val containerColor = when (status) {
                        "Present" -> if (isSelected) Color(0xFF2E7D32) else Color(0xFFE8F5E9)
                        "Absent" -> if (isSelected) Color(0xFFC62828) else Color(0xFFFFEBEE)
                        else -> if (isSelected) Color(0xFFEF6C00) else Color(0xFFFFF3E0)
                    }
                    val contentColor = if (isSelected) Color.White else Color.Black

                    Button(
                        onClick = { onStatusChange(status) },
                        colors = ButtonDefaults.buttonColors(containerColor = containerColor),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(status, fontSize = 12.sp, color = contentColor, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
