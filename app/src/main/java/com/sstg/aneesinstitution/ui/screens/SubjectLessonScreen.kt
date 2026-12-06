package com.sstg.aneesinstitution.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sstg.aneesinstitution.data.SubjectEntity
import com.sstg.aneesinstitution.viewmodel.AneesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectLessonScreen(
    viewModel: AneesViewModel,
    onBack: () -> Unit
) {
    val subjects by viewModel.subjects.collectAsState()
    val customGroupsMap by viewModel.customGroups.collectAsState()
    val customLessonsMap by viewModel.customLessons.collectAsState()
    val customQuestionsMap by viewModel.customQuestions.collectAsState()

    var step by remember { mutableStateOf(1) }

    var selectedBoard by remember { mutableStateOf("SB") }
    var selectedClass by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var selectedLesson by remember { mutableStateOf<String?>(null) }

    // Dialog states
    var showAddGroupDialog by remember { mutableStateOf(false) }
    var newGroupName by remember { mutableStateOf("") }

    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var newSubjectName by remember { mutableStateOf("") }

    var showAddLessonDialog by remember { mutableStateOf(false) }
    var newLessonName by remember { mutableStateOf("") }

    var showAddQuestionDialog by remember { mutableStateOf(false) }
    var newQuestionText by remember { mutableStateOf("") }

    var groupToDelete by remember { mutableStateOf<String?>(null) }
    var subjectToDelete by remember { mutableStateOf<SubjectEntity?>(null) }
    var lessonToDelete by remember { mutableStateOf<String?>(null) }
    var questionToDelete by remember { mutableStateOf<String?>(null) }

    val classOptions = listOf(
        "1st Standard", "2nd Standard", "3rd Standard", "4th Standard",
        "5th Standard", "6th Standard", "7th Standard", "8th Standard",
        "9th Standard", "10th Standard", "11th Standard", "12th Standard"
    )

    val isHigherSecondary = selectedClass == "11th Standard" || selectedClass == "12th Standard"
    val groupOptions = remember(customGroupsMap, subjects, selectedBoard, selectedClass) {
        viewModel.getCustomGroups(selectedBoard, selectedClass)
    }

    BackHandler {
        if (step > 1) {
            step -= 1
            if (step == 1) selectedClass = ""
            if (step == 2) {
                selectedGroup = ""
                selectedSubject = null
            }
            if (step == 3) selectedSubject = null
            if (step == 4) selectedLesson = null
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
                            step == 1 -> "Subject Management"
                            step == 2 -> "$selectedBoard Board - Select Class"
                            isHigherSecondary && step == 3 -> "$selectedClass ($selectedBoard) - Select Group"
                            isHigherSecondary && step == 4 -> "$selectedGroup ($selectedClass) - Subjects"
                            isHigherSecondary && step == 5 -> "${selectedSubject?.name} - Lessons"
                            isHigherSecondary -> "$selectedLesson - Questions"
                            // 1st to 10th
                            step == 3 -> "$selectedClass ($selectedBoard) - Subjects"
                            step == 4 -> "${selectedSubject?.name} - Lessons"
                            else -> "$selectedLesson - Questions"
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (step > 1) {
                            step -= 1
                            if (step == 1) selectedClass = ""
                            if (step == 2) {
                                selectedGroup = ""
                                selectedSubject = null
                            }
                            if (step == 3) selectedSubject = null
                            if (step == 4) selectedLesson = null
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
        floatingActionButton = {
            val groupStep = if (isHigherSecondary) 3 else -1
            val subjectStep = if (isHigherSecondary) 4 else 3
            val lessonStep = if (isHigherSecondary) 5 else 4
            val questionStep = if (isHigherSecondary) 6 else 5

            if (isHigherSecondary && step == groupStep) {
                FloatingActionButton(onClick = {
                    newGroupName = ""
                    showAddGroupDialog = true
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Group")
                }
            } else if (step == subjectStep) {
                FloatingActionButton(onClick = {
                    newSubjectName = ""
                    showAddSubjectDialog = true
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Subject")
                }
            } else if (step == lessonStep) {
                FloatingActionButton(onClick = {
                    newLessonName = ""
                    showAddLessonDialog = true
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Lesson")
                }
            } else if (step == questionStep) {
                FloatingActionButton(onClick = {
                    newQuestionText = ""
                    showAddQuestionDialog = true
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Question")
                }
            }
        }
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
                    // STEP 1: Board Selection (SB / CBSE)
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
                    // STEP 2: Class Selection Grid (1st to 12th)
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
                    if (isHigherSecondary) {
                        // STEP 3 (Higher Secondary): Group Selection
                        Text("Select Group for $selectedClass ($selectedBoard):", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                        if (groupOptions.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No groups created yet. Tap + below to add a group.")
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                                items(groupOptions) { gName ->
                                    Card(
                                        onClick = {
                                            selectedGroup = gName
                                            step = 4
                                        },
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
                                            Text(gName, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
                                            IconButton(onClick = {
                                                groupToDelete = gName
                                            }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete Group", tint = MaterialTheme.colorScheme.error)
                                            }
                                            Icon(Icons.Default.ChevronRight, contentDescription = "Open")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // STEP 3 (1st to 10th): Subject Selection
                        val classSubjects = subjects
                            .filter { it.board.equals(selectedBoard, ignoreCase = true) && it.classLevel.equals(selectedClass, ignoreCase = true) }
                            .distinctBy { "${it.board}_${it.classLevel}_${it.groupName}_${it.name.lowercase().trim()}" }

                        Text("Subjects for $selectedClass ($selectedBoard):", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                        if (classSubjects.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No subjects configured. Tap + to add a subject.")
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                                items(classSubjects) { subject ->
                                    Card(
                                        onClick = {
                                            selectedSubject = subject
                                            step = 4
                                        },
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
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(subject.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                                val lessonCount = viewModel.getCustomLessons(subject.id).size
                                                Text("$lessonCount Lessons configured", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Row {
                                                IconButton(onClick = { subjectToDelete = subject }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                                }
                                                Icon(Icons.Default.ChevronRight, contentDescription = "Open")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                4 -> {
                    if (isHigherSecondary) {
                        // STEP 4 (Higher Secondary): Subject Selection filtered by Group
                        val classSubjects = subjects
                            .filter {
                                it.board.equals(selectedBoard, ignoreCase = true) &&
                                        it.classLevel.equals(selectedClass, ignoreCase = true) &&
                                        it.groupName.equals(selectedGroup, ignoreCase = true)
                            }
                            .distinctBy { "${it.board}_${it.classLevel}_${it.groupName}_${it.name.lowercase().trim()}" }

                        Text("Subjects for $selectedGroup ($selectedClass - $selectedBoard):", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                        if (classSubjects.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No subjects in $selectedGroup. Tap + to add a subject.")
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
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(subject.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                                val lessonCount = viewModel.getCustomLessons(subject.id).size
                                                Text("$lessonCount Lessons configured", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Row {
                                                IconButton(onClick = { subjectToDelete = subject }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                                }
                                                Icon(Icons.Default.ChevronRight, contentDescription = "Open")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // STEP 4 (1st to 10th): Lesson Management inside Subject
                        val subject = selectedSubject!!
                        val lessons = viewModel.getCustomLessons(subject.id)

                        Text("Lessons for ${subject.name} ($selectedClass - $selectedBoard):", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                        if (lessons.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No lessons added yet. Tap + to add a lesson.")
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                                items(lessons) { lessonName ->
                                    Card(
                                        onClick = {
                                            selectedLesson = lessonName
                                            step = 5
                                        },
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
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(lessonName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                                val qCount = viewModel.getCustomQuestions(subject.id, lessonName).size
                                                Text("$qCount Questions configured", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Row {
                                                IconButton(onClick = { lessonToDelete = lessonName }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                                }
                                                Icon(Icons.Default.ChevronRight, contentDescription = "Open Questions")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                5 -> {
                    if (isHigherSecondary) {
                        // STEP 5 (Higher Secondary): Lesson Management inside Subject
                        val subject = selectedSubject!!
                        val lessons = viewModel.getCustomLessons(subject.id)

                        Text("Lessons for ${subject.name} ($selectedGroup - $selectedClass):", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                        if (lessons.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No lessons added yet. Tap + to add a lesson.")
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
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(lessonName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                                val qCount = viewModel.getCustomQuestions(subject.id, lessonName).size
                                                Text("$qCount Questions configured", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Row {
                                                IconButton(onClick = { lessonToDelete = lessonName }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                                }
                                                Icon(Icons.Default.ChevronRight, contentDescription = "Open Questions")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // STEP 5 (1st to 10th): Question Management inside Lesson
                        val subject = selectedSubject!!
                        val lessonName = selectedLesson!!
                        val questions = viewModel.getCustomQuestions(subject.id, lessonName)

                        Text("Questions for $lessonName (${subject.name}):", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                        if (questions.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No questions added yet. Tap + to add a question.")
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                                items(questions) { qText ->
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
                                            Text(qText, fontWeight = FontWeight.Medium, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                            IconButton(onClick = { questionToDelete = qText }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                6 -> {
                    // STEP 6 (Higher Secondary): Question Management inside Lesson
                    val subject = selectedSubject!!
                    val lessonName = selectedLesson!!
                    val questions = viewModel.getCustomQuestions(subject.id, lessonName)

                    Text("Questions for $lessonName (${subject.name} - $selectedGroup):", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                    if (questions.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No questions added yet. Tap + to add a question.")
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                            items(questions) { qText ->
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
                                        Text(qText, fontWeight = FontWeight.Medium, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                        IconButton(onClick = { questionToDelete = qText }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Add Group Dialog
        if (showAddGroupDialog) {
            AlertDialog(
                onDismissRequest = { showAddGroupDialog = false },
                title = { Text("Add Group to $selectedClass ($selectedBoard)") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newGroupName,
                            onValueChange = { newGroupName = it },
                            label = { Text("Group Name (e.g., Maths - Biology)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        if (newGroupName.isNotBlank()) {
                            viewModel.addCustomGroup(selectedBoard, selectedClass, newGroupName)
                            showAddGroupDialog = false
                        }
                    }) {
                        Text("Add")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddGroupDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Add Subject Dialog
        if (showAddSubjectDialog) {
            AlertDialog(
                onDismissRequest = { showAddSubjectDialog = false },
                title = { Text("Add Subject to $selectedGroup ($selectedClass)") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newSubjectName,
                            onValueChange = { newSubjectName = it },
                            label = { Text("Subject Name (e.g., Mathematics)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        if (newSubjectName.isNotBlank()) {
                            val groupVal = if (isHigherSecondary) selectedGroup else "General"
                            viewModel.addSubject(newSubjectName, selectedClass, selectedBoard, groupVal)
                            showAddSubjectDialog = false
                        }
                    }) {
                        Text("Add")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddSubjectDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Add Lesson Dialog
        if (showAddLessonDialog) {
            AlertDialog(
                onDismissRequest = { showAddLessonDialog = false },
                title = { Text("Add Lesson to ${selectedSubject?.name}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newLessonName,
                            onValueChange = { newLessonName = it },
                            label = { Text("Lesson Title (e.g., Lesson 1 - Calculus)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        if (newLessonName.isNotBlank() && selectedSubject != null) {
                            viewModel.addCustomLesson(selectedSubject!!.id, newLessonName)
                            showAddLessonDialog = false
                        }
                    }) {
                        Text("Add")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddLessonDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Add Question Dialog
        if (showAddQuestionDialog) {
            AlertDialog(
                onDismissRequest = { showAddQuestionDialog = false },
                title = { Text("Add Question to $selectedLesson") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newQuestionText,
                            onValueChange = { newQuestionText = it },
                            label = { Text("Question Title (e.g., 5 Mark - Theorem)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        if (newQuestionText.isNotBlank() && selectedSubject != null && selectedLesson != null) {
                            viewModel.addCustomQuestion(selectedSubject!!.id, selectedLesson!!, newQuestionText)
                            showAddQuestionDialog = false
                        }
                    }) {
                        Text("Add")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddQuestionDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Delete Group Confirmation Dialog
        if (groupToDelete != null) {
            AlertDialog(
                onDismissRequest = { groupToDelete = null },
                title = { Text("Confirm Delete") },
                text = { Text("Are you sure you want to delete group '$groupToDelete'?") },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            viewModel.deleteCustomGroup(selectedBoard, selectedClass, groupToDelete!!)
                            groupToDelete = null
                        }
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { groupToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Delete Subject Confirmation Dialog
        if (subjectToDelete != null) {
            AlertDialog(
                onDismissRequest = { subjectToDelete = null },
                title = { Text("Confirm Delete") },
                text = { Text("Are you sure you want to delete subject '${subjectToDelete!!.name}'?") },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            viewModel.deleteSubject(subjectToDelete!!)
                            subjectToDelete = null
                        }
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { subjectToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Delete Lesson Confirmation Dialog
        if (lessonToDelete != null) {
            AlertDialog(
                onDismissRequest = { lessonToDelete = null },
                title = { Text("Confirm Delete") },
                text = { Text("Are you sure you want to delete lesson '$lessonToDelete'?") },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            if (selectedSubject != null) {
                                viewModel.deleteCustomLesson(selectedSubject!!.id, lessonToDelete!!)
                            }
                            lessonToDelete = null
                        }
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { lessonToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Delete Question Confirmation Dialog
        if (questionToDelete != null) {
            AlertDialog(
                onDismissRequest = { questionToDelete = null },
                title = { Text("Confirm Delete") },
                text = { Text("Are you sure you want to delete question '$questionToDelete'?") },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            if (selectedSubject != null && selectedLesson != null) {
                                viewModel.deleteCustomQuestion(selectedSubject!!.id, selectedLesson!!, questionToDelete!!)
                            }
                            questionToDelete = null
                        }
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { questionToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
