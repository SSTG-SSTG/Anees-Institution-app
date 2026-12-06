package com.sstg.aneesinstitution.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
fun StudentManagementScreen(
    viewModel: AneesViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val students by viewModel.students.collectAsState()
    val subjects by viewModel.subjects.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<StudentEntity?>(null) }

    var studentToDelete by remember { mutableStateOf<StudentEntity?>(null) }
    var studentToEditConfirmation by remember { mutableStateOf<StudentEntity?>(null) }

    val snackbarMessageState = remember { mutableStateOf("") }
    var snackbarMessage by snackbarMessageState
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.fetchAllCloudData()
    }

    // Form fields
    var name by remember { mutableStateOf("") }
    var studentClass by remember { mutableStateOf("10th Standard") }
    var school by remember { mutableStateOf("Government Higher Secondary School — Kinathukadavu") }
    var parentName by remember { mutableStateOf("") }
    var parentPhone by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Male") }
    var medium by remember { mutableStateOf("English Medium") }
    var board by remember { mutableStateOf("SB") }
    var groupName by remember { mutableStateOf("None") }
    var admissionDate by remember { mutableStateOf("2026-09-27") }
    var notes by remember { mutableStateOf("") }

    var classExpanded by remember { mutableStateOf(false) }
    var schoolExpanded by remember { mutableStateOf(false) }
    var genderExpanded by remember { mutableStateOf(false) }
    var mediumExpanded by remember { mutableStateOf(false) }
    var boardExpanded by remember { mutableStateOf(false) }
    var groupExpanded by remember { mutableStateOf(false) }

    val classOptions = listOf(
        "1st Standard", "2nd Standard", "3rd Standard", "4th Standard",
        "5th Standard", "6th Standard", "7th Standard", "8th Standard",
        "9th Standard", "10th Standard", "11th Standard", "12th Standard"
    )

    val schoolOptions = listOf(
        "Government Higher Secondary School — Kinathukadavu",
        "Kids Park Matric. Hr. Sec. School — Nallattipalayam",
        "Noyyal Public School, Kinathukadavu, Coimbatore — Muthur",
        "Vivek Vidyalaya Matriculation Higher Secondary school — Solavampalayam",
        "Vivek Vidya Mandir[CBSE] School — Solavampalayam",
        "Akshaya Academy Matriculation Hr. Sec. School — Senguttaipalayam",
        "BKB Matriculation School — Solavampalayam",
        "Vidyarpana Home School — Muthur",
        "Adharsh Vidhyalaya Educational Institute — Kodangipalayam",
        "Kothavadi School — Kothavadi",
        "St. Mary's Nursery School — Singarampalayam",
        "TELC Girls Higher Secondary School — Kinathukadavu",
        "GHSS Vadachithur — Vadachithur",
        "GHSS Kaliannanpudur — Kovilpalayam",
        "Tutorial"
    )

    val genderOptions = listOf("Male", "Female", "Other")
    val mediumOptions = listOf("English Medium", "Tamil Medium")
    val boardOptions = listOf("SB", "CBSE")

    // Dynamically retrieve groups created in Subject Management
    val groupOptions = subjects
        .filter { it.classLevel.contains("11th") || it.classLevel.contains("12th") }
        .map { it.groupName }
        .distinct()
        .ifEmpty { listOf("Maths - Biology", "Computer Science - Maths", "Commerce - Accountancy") }

    val filteredStudents = students.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
                it.studentClass.contains(searchQuery, ignoreCase = true) ||
                it.school.contains(searchQuery, ignoreCase = true) ||
                it.parentName.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Student Management") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
            FloatingActionButton(onClick = {
                editingStudent = null
                name = ""
                studentClass = "10th Standard"
                school = schoolOptions[0]
                parentName = ""
                parentPhone = ""
                gender = "Male"
                medium = "English Medium"
                board = "SB"
                groupName = groupOptions.firstOrNull() ?: "Maths - Biology"
                admissionDate = "2026-09-27"
                notes = ""
                showDialog = true
            }) {
                Icon(Icons.Default.Add, contentDescription = "Add Student")
            }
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
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search by name, class, school, parent...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            if (filteredStudents.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No students added. Tap + to add a student.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                    items(filteredStudents) { student ->
                        StudentItemCard(
                            student = student,
                            onEdit = { studentToEditConfirmation = student },
                            onDelete = { studentToDelete = student }
                        )
                    }
                }
            }
        }

        // Add / Edit Dialog
        if (showDialog) {
            AlertDialog(
                onDismissRequest = { showDialog = false },
                title = { Text(if (editingStudent == null) "Add New Student" else "Edit Student Details") },
                text = {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Student Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                        // Gender Dropdown
                        ExposedDropdownMenuBox(
                            expanded = genderExpanded,
                            onExpandedChange = { genderExpanded = !genderExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = gender,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Gender") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderExpanded) },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = genderExpanded,
                                onDismissRequest = { genderExpanded = false }
                            ) {
                                genderOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option) },
                                        onClick = {
                                            gender = option
                                            genderExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Class Dropdown
                        ExposedDropdownMenuBox(
                            expanded = classExpanded,
                            onExpandedChange = { classExpanded = !classExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = studentClass,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Class (1st to 12th)") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = classExpanded,
                                onDismissRequest = { classExpanded = false }
                            ) {
                                classOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option) },
                                        onClick = {
                                            studentClass = option
                                            classExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Board Dropdown (SB or CBSE)
                        ExposedDropdownMenuBox(
                            expanded = boardExpanded,
                            onExpandedChange = { boardExpanded = !boardExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = board,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Board (SB / CBSE)") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = boardExpanded) },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = boardExpanded,
                                onDismissRequest = { boardExpanded = false }
                            ) {
                                boardOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option) },
                                        onClick = {
                                            board = option
                                            boardExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Group Dropdown (Visible only for 11th and 12th Standard) - Populated dynamically from Subject Management
                        if (studentClass == "11th Standard" || studentClass == "12th Standard") {
                            ExposedDropdownMenuBox(
                                expanded = groupExpanded,
                                onExpandedChange = { groupExpanded = !groupExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = groupName,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Higher Secondary Group") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = groupExpanded) },
                                    modifier = Modifier
                                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = groupExpanded,
                                    onDismissRequest = { groupExpanded = false }
                                ) {
                                    groupOptions.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option) },
                                            onClick = {
                                                groupName = option
                                                groupExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Medium Dropdown (Tamil / English)
                        ExposedDropdownMenuBox(
                            expanded = mediumExpanded,
                            onExpandedChange = { mediumExpanded = !mediumExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = medium,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Medium of Instruction") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = mediumExpanded) },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = mediumExpanded,
                                onDismissRequest = { mediumExpanded = false }
                            ) {
                                mediumOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option) },
                                        onClick = {
                                            medium = option
                                            mediumExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // School Dropdown
                        ExposedDropdownMenuBox(
                            expanded = schoolExpanded,
                            onExpandedChange = { schoolExpanded = !schoolExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = school,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("School") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = schoolExpanded) },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = schoolExpanded,
                                onDismissRequest = { schoolExpanded = false }
                            ) {
                                schoolOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option, fontSize = 13.sp) },
                                        onClick = {
                                            school = option
                                            schoolExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(value = parentName, onValueChange = { parentName = it }, label = { Text("Parent Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = parentPhone, onValueChange = { parentPhone = it }, label = { Text("Parent Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                        // Admission Date Picker Field
                        OutlinedTextField(
                            value = admissionDate,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Admission Date") },
                            trailingIcon = {
                                IconButton(onClick = {
                                    val calendar = Calendar.getInstance()
                                    DatePickerDialog(
                                        context,
                                        { _, y, m, d ->
                                            admissionDate = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                                        },
                                        calendar.get(Calendar.YEAR),
                                        calendar.get(Calendar.MONTH),
                                        calendar.get(Calendar.DAY_OF_MONTH)
                                    ).show()
                                }) {
                                    Icon(Icons.Default.DateRange, contentDescription = "Select Admission Date")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (Optional)") }, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        if (name.isNotBlank()) {
                            val finalGroup = if (studentClass == "11th Standard" || studentClass == "12th Standard") groupName else "None"
                            if (editingStudent == null) {
                                viewModel.addStudent(
                                    name = name,
                                    studentClass = studentClass,
                                    school = school,
                                    parentName = parentName,
                                    parentPhone = parentPhone,
                                    joiningDate = admissionDate,
                                    gender = gender,
                                    medium = medium,
                                    board = board,
                                    groupName = finalGroup,
                                    admissionDate = admissionDate,
                                    notes = notes
                                )
                            } else {
                                viewModel.updateStudent(
                                    editingStudent!!.copy(
                                        name = name,
                                        studentClass = studentClass,
                                        school = school,
                                        parentName = parentName,
                                        parentPhone = parentPhone,
                                        gender = gender,
                                        medium = medium,
                                        board = board,
                                        groupName = finalGroup,
                                        admissionDate = admissionDate,
                                        notes = notes
                                    )
                                )
                            }
                            showDialog = false
                            editingStudent = null
                        }
                    }) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showDialog = false
                        editingStudent = null
                    }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Edit Confirmation Dialog
        if (studentToEditConfirmation != null) {
            AlertDialog(
                onDismissRequest = { studentToEditConfirmation = null },
                title = { Text("Confirm Edit") },
                text = { Text("Are you sure you want to edit details for ${studentToEditConfirmation!!.name}?") },
                confirmButton = {
                    Button(onClick = {
                        val s = studentToEditConfirmation!!
                        editingStudent = s
                        name = s.name
                        studentClass = s.studentClass
                        school = s.school
                        parentName = s.parentName
                        parentPhone = s.parentPhone
                        gender = s.gender
                        medium = s.medium
                        board = if (s.board.isNotBlank()) s.board else "SB"
                        groupName = if (s.groupName.isNotBlank()) s.groupName else (groupOptions.firstOrNull() ?: "Maths - Biology")
                        admissionDate = s.admissionDate
                        notes = s.notes
                        studentToEditConfirmation = null
                        showDialog = true
                    }) {
                        Text("Yes, Edit")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { studentToEditConfirmation = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Delete Confirmation Dialog
        if (studentToDelete != null) {
            AlertDialog(
                onDismissRequest = { studentToDelete = null },
                title = { Text("Confirm Delete") },
                text = { Text("Are you sure you want to delete ${studentToDelete!!.name}?") },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            viewModel.deleteStudent(studentToDelete!!)
                            studentToDelete = null
                        }
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { studentToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }

    if (snackbarMessage.isNotBlank()) {
        LaunchedEffect(snackbarMessage) {
            snackbarHostState.showSnackbar(snackbarMessage)
            snackbarMessage = ""
        }
    }
}

@Composable
fun StudentItemCard(student: StudentEntity, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${student.name} (${student.gender})", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Class: ${student.studentClass} | ${student.board} | ${student.medium}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (student.studentClass == "11th Standard" || student.studentClass == "12th Standard") {
                    Text("Group: ${student.groupName}", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                }
                Text("School: ${student.school}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Parent: ${student.parentName} (${student.parentPhone})", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Admission Date: ${student.admissionDate}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
