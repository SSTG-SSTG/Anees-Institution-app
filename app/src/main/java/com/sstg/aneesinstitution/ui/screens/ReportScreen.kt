package com.sstg.aneesinstitution.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sstg.aneesinstitution.data.StudentEntity
import com.sstg.aneesinstitution.viewmodel.AneesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    viewModel: AneesViewModel,
    onBack: () -> Unit
) {
    val clipboardManager: ClipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val students by viewModel.students.collectAsState()
    val subjects by viewModel.subjects.collectAsState()
    val attendanceHistory by viewModel.attendanceHistory.collectAsState()

    var selectedStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    var snackbarMessage by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }

    val filteredStudents = students.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
                it.studentClass.contains(searchQuery, ignoreCase = true) ||
                it.school.contains(searchQuery, ignoreCase = true)
    }

    // Compute attendance stats for selected student
    val studentAttendanceStats = remember(selectedStudent, attendanceHistory) {
        if (selectedStudent == null) Triple(0, 0, 0)
        else {
            val studentId = selectedStudent!!.id
            var total = 0
            var present = 0
            var absent = 0
            for ((_, dayMap) in attendanceHistory) {
                val status = dayMap[studentId]
                if (status != null && status != "Leave") {
                    total++
                    if (status == "Present") present++
                    else if (status == "Absent") absent++
                }
            }
            Triple(total, present, absent)
        }
    }

    // Filter subjects for selected student
    val studentSubjects = remember(selectedStudent, subjects) {
        if (selectedStudent == null) emptyList()
        else {
            val student = selectedStudent!!
            subjects.filter { sub ->
                sub.board.equals(student.board, ignoreCase = true) &&
                        sub.classLevel.equals(student.studentClass, ignoreCase = true)
            }.distinctBy { it.name }
        }
    }

    val reportText = buildString {
        if (selectedStudent != null) {
            val s = selectedStudent!!
            append("ANEES INSTITUTION\n")
            append("STUDENT PROGRESS & ATTENDANCE REPORT\n\n")
            append("Student: ${s.name}\n")
            append("Class: ${s.studentClass} | Board: ${s.board}\n")
            append("School: ${s.school}\n\n")

            val (total, present, absent) = studentAttendanceStats
            val pct = if (total > 0) (present.toFloat() / total * 100).toInt() else 0
            append("ATTENDANCE SUMMARY\n")
            append("Total Classes: $total\n")
            append("Present: $present\n")
            append("Absent: $absent\n")
            append("Attendance Rate: $pct%\n\n")

            append("STUDY & QUESTION PROGRESS\n")
            if (studentSubjects.isEmpty()) {
                append("No subjects configured.\n")
            } else {
                studentSubjects.forEach { subj ->
                    append("\n--- ${subj.name} ---\n")
                    val lessons = viewModel.getCustomLessons(subj.id)
                    lessons.forEach { lesson ->
                        append("Lesson: $lesson\n")
                        val questions = viewModel.getCustomQuestions(subj.id, lesson)
                        questions.forEach { qText ->
                            val done = viewModel.getQuestionProgress(s.id, subj.id, lesson, qText)
                            val status = if (done) "Completed ✅" else "Pending ❌"
                            append("  - $qText: $status\n")
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (selectedStudent == null) "Student Reports & Copy" else "Report: ${selectedStudent?.name}") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectedStudent != null) {
                            selectedStudent = null
                        } else {
                            onBack()
                        }
                    }) {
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (selectedStudent == null) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search student to generate report...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text("Select a student:", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                if (filteredStudents.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No students found.")
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                        items(filteredStudents) { student ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedStudent = student },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(student.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Text("Class: ${student.studentClass} | ${student.board}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("School: ${student.school}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Default.ChevronRight, contentDescription = "View Report")
                                }
                            }
                        }
                    }
                }
            } else {
                // DETAILED REPORT PREVIEW & COPY ACTIONS
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("Preview of Student Report:", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(
                            text = reportText,
                            modifier = Modifier.padding(16.dp),
                            fontSize = 13.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(reportText))
                            snackbarMessage = "Report copied to clipboard!"
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Copy Report")
                    }

                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, reportText)
                                type = "text/plain"
                            }
                            val shareIntent = Intent.createChooser(sendIntent, "Share Report via WhatsApp")
                            context.startActivity(shareIntent)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Share via WhatsApp")
                    }
                }
            }
        }
    }

    if (snackbarMessage.isNotBlank()) {
        LaunchedEffect(snackbarMessage) {
            snackbarHostState.showSnackbar(snackbarMessage)
            snackbarMessage = ""
        }
    }
}
