package com.sstg.aneesinstitution.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sstg.aneesinstitution.data.StudentEntity
import com.sstg.aneesinstitution.data.SubjectEntity
import com.sstg.aneesinstitution.viewmodel.AneesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerScreen(
    viewModel: AneesViewModel,
    onBack: () -> Unit
) {
    val students by viewModel.students.collectAsState()
    val subjects by viewModel.subjects.collectAsState()

    var step by remember { mutableStateOf(1) }

    var selectedBoard by remember { mutableStateOf("SB") }
    var selectedClass by remember { mutableStateOf("") }
    var selectedStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var selectedGroup by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var selectedLesson by remember { mutableStateOf<String?>(null) }

    var snackbarMessage by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }

    val classOptions = listOf(
        "1st Standard", "2nd Standard", "3rd Standard", "4th Standard",
        "5th Standard", "6th Standard", "7th Standard", "8th Standard",
        "9th Standard", "10th Standard", "11th Standard", "12th Standard"
    )

    val isHigherSecondary = selectedClass == "11th Standard" || selectedClass == "12th Standard"

    BackHandler {
        if (step > 1) {
            step -= 1
            if (step == 1) selectedBoard = "SB"
            if (step == 2) selectedClass = ""
            if (step == 3) selectedStudent = null
            if (step == 4) selectedSubject = null
            if (step == 5) selectedLesson = null
        } else {
            onBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            step == 1 -> "Question Manager - Select Board"
                            step == 2 -> "$selectedBoard - Select Class"
                            step == 3 -> "Select Student ($selectedClass)"
                            step == 4 -> "Select Subject (${selectedStudent?.name})"
                            step == 5 -> "${selectedSubject?.name} - Select Lesson"
                            else -> "$selectedLesson - Questions"
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (step > 1) {
                            step -= 1
                            if (step == 1) selectedBoard = "SB"
                            if (step == 2) selectedClass = ""
                            if (step == 3) selectedStudent = null
                            if (step == 4) selectedSubject = null
                            if (step == 5) selectedLesson = null
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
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
            when (step) {
                1 -> {
                    // STEP 1: Select Board (SB / CBSE)
                    Text("Select Board:", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Card(
                            onClick = {
                                selectedBoard = "SB"
                                step = 2
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(100.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("State Board (SB)", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        Card(
                            onClick = {
                                selectedBoard = "CBSE"
                                step = 2
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(100.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("CBSE Board", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            }
                        }
                    }
                }
                2 -> {
                    // STEP 2: Class Selection Grid
                    Text("Select Class for $selectedBoard:", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(classOptions) { className ->
                            Card(
                                onClick = {
                                    selectedClass = className
                                    step = 3
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(75.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(className, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                3 -> {
                    // STEP 3: Student Selection matching class and board
                    val classStudents = students.filter {
                        it.studentClass.equals(selectedClass, ignoreCase = true) &&
                                it.board.equals(selectedBoard, ignoreCase = true)
                    }

                    Text("Students in $selectedClass ($selectedBoard):", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                    if (classStudents.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No students found in $selectedClass ($selectedBoard). Please add students in Student Management.")
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                            items(classStudents) { student ->
                                Card(
                                    onClick = {
                                        selectedStudent = student
                                        selectedGroup = student.groupName // Auto-detect group from student profile!
                                        step = 4
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(student.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Text("School: ${student.school} ${if (isHigherSecondary) "• Group: ${student.groupName}" else ""}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                4 -> {
                    // STEP 4: Subject Selection (Auto-filtered by group for higher secondary, or class for 1st-10th)
                    val classSubjects = if (isHigherSecondary) {
                        subjects.filter {
                            it.board.equals(selectedBoard, ignoreCase = true) &&
                                    it.classLevel.equals(selectedClass, ignoreCase = true) &&
                                    it.groupName.equals(selectedGroup, ignoreCase = true)
                        }
                    } else {
                        subjects.filter {
                            it.classLevel.equals(selectedClass, ignoreCase = true) &&
                                    it.board.equals(selectedBoard, ignoreCase = true)
                        }
                    }

                    Text("Select Subject for ${selectedStudent?.name} ${if (isHigherSecondary) "($selectedGroup)" else ""}:", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                    if (classSubjects.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No subjects found for ${if (isHigherSecondary) selectedGroup else selectedClass}. Configure them in Subject Management.")
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                            items(classSubjects) { subject ->
                                Card(
                                    onClick = {
                                        selectedSubject = subject
                                        step = 5
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(subject.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                        Text("Class: ${subject.classLevel} ${if (isHigherSecondary) "• Group: ${subject.groupName}" else ""}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                5 -> {
                    // STEP 5: Lesson Selection
                    val subject = selectedSubject!!
                    val lessons = viewModel.getCustomLessons(subject.id)

                    Text("Select Lesson for ${subject.name}:", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                    if (lessons.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No lessons configured. Add lessons in Subject Management.")
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                            items(lessons) { lessonName ->
                                Card(
                                    onClick = {
                                        selectedLesson = lessonName
                                        step = 6
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(lessonName, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                                        val qCount = viewModel.getCustomQuestions(subject.id, lessonName).size
                                        Text("$qCount Questions", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                6 -> {
                    // STEP 6: Question Checkboxes
                    val student = selectedStudent!!
                    val subject = selectedSubject!!
                    val lessonName = selectedLesson!!
                    val questions = viewModel.getCustomQuestions(subject.id, lessonName)

                    Text("Progress: $lessonName (${subject.name} - ${student.name})", fontWeight = FontWeight.Bold, fontSize = 15.sp)

                    if (questions.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No questions configured for this lesson. Add questions in Subject Management.")
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
                            items(questions) { qText ->
                                val isCompleted = viewModel.getQuestionProgress(student.id, subject.id, lessonName, qText)
                                var checked by remember(student.id, subject.id, lessonName, qText) { mutableStateOf(isCompleted) }

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(qText, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = {
                                                checked = it
                                                viewModel.saveQuestionProgress(student.id, subject.id, lessonName, qText, checked)
                                                snackbarMessage = "Progress saved!"
                                            }
                                        )
                                    }
                                }
                            }
                        }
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
