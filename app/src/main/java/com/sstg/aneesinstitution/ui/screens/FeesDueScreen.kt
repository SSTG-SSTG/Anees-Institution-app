package com.sstg.aneesinstitution.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sstg.aneesinstitution.data.StudentEntity
import com.sstg.aneesinstitution.viewmodel.AneesViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeesDueScreen(
    viewModel: AneesViewModel,
    onBack: () -> Unit,
    onNavigateToClassFees: () -> Unit
) {
    val clipboardManager: ClipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val students by viewModel.students.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var studentToMarkPaid by remember { mutableStateOf<StudentEntity?>(null) }
    var snackbarMessage by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }

    val calendar = Calendar.getInstance()
    val currentYear = calendar.get(Calendar.YEAR)
    val currentMonth = calendar.get(Calendar.MONTH) + 1
    val currentDay = calendar.get(Calendar.DAY_OF_MONTH)

    // Filter unpaid students whose exact admission day of the month has arrived
    val unpaidStudents = students.filter { student ->
        if (student.isFeePaid) return@filter false
        val admDate = student.admissionDate
        if (admDate.length >= 10) {
            try {
                val parts = admDate.split("-")
                val admYear = parts[0].toInt()
                val admMonth = parts[1].toInt()
                val admDay = parts[2].toInt()

                if (currentYear < admYear || (currentYear == admYear && currentMonth < admMonth)) {
                    false // Future admission month
                } else {
                    currentDay >= admDay
                }
            } catch (_: Exception) {
                true
            }
        } else {
            true
        }
    }

    val filteredStudents = unpaidStudents.filter { s ->
        if (searchQuery.isBlank()) true
        else s.name.contains(searchQuery, true) ||
             s.studentClass.contains(searchQuery, true) ||
             s.school.contains(searchQuery, true) ||
             s.parentName.contains(searchQuery, true)
    }

    val unpaidReportText = buildString {
        append("ANEES INSTITUTION\n")
        append("CURRENT MONTH FEES DUE REPORT\n\n")
        if (unpaidStudents.isEmpty()) {
            append("All students have paid their fees!")
        } else {
            unpaidStudents.forEachIndexed { index, s ->
                val fee = viewModel.getClassFee(s.studentClass, s.board)
                append("${index + 1}. ${s.name} (${s.studentClass}) - Due: ₹$fee\n")
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Fees Due (Current Month)") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToClassFees) {
                        Icon(Icons.Default.Settings, contentDescription = "Class Fee Settings")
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
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Total Unpaid Students", fontSize = 13.sp, color = MaterialTheme.colorScheme.onErrorContainer)
                        Text("${unpaidStudents.size}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                    Button(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(unpaidReportText))
                            snackbarMessage = "Unpaid list copied to clipboard!"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy List")
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search unpaid student by name, class, school...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (unpaidStudents.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Fantastic! No pending fees for the current month.", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                }
            } else if (filteredStudents.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No unpaid students match your search.", fontWeight = FontWeight.Medium)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(filteredStudents) { student ->
                        val fee = viewModel.getClassFee(student.studentClass, student.board)
                        FeeDueItemCard(
                            student = student,
                            feeAmount = fee,
                            onMarkPaid = { studentToMarkPaid = student },
                            onWhatsAppReminder = {
                                val msg = "Dear Parent, this is a gentle reminder from Anees Institution that tuition fee of ₹$fee for ${student.name} (${student.studentClass}) is due for this month. Kindly clear the dues. Thank you!"
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, msg)
                                    type = "text/plain"
                                }
                                val shareIntent = Intent.createChooser(sendIntent, null)
                                context.startActivity(shareIntent)
                            }
                        )
                    }
                }
            }
        }
    }

    if (studentToMarkPaid != null) {
        AlertDialog(
            onDismissRequest = { studentToMarkPaid = null },
            title = { Text("Mark Fee as Paid") },
            text = { Text("Mark current month fee as paid for ${studentToMarkPaid!!.name}?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateStudentFeeStatus(studentToMarkPaid!!.id, true)
                    snackbarMessage = "Fee marked as paid for ${studentToMarkPaid!!.name}"
                    studentToMarkPaid = null
                }) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { studentToMarkPaid = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (snackbarMessage.isNotBlank()) {
        LaunchedEffect(snackbarMessage) {
            snackbarHostState.showSnackbar(snackbarMessage)
            snackbarMessage = ""
        }
    }
}

@Composable
fun FeeDueItemCard(
    student: StudentEntity,
    feeAmount: Double,
    onMarkPaid: () -> Unit,
    onWhatsAppReminder: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(student.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("Due: ₹$feeAmount", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.error)
            }
            Text("Class: ${student.studentClass} | ${student.board} | School: ${student.school}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Parent: ${student.parentName} (${student.parentPhone})", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Admission Date: ${student.admissionDate}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onWhatsAppReminder, contentPadding = PaddingValues(0.dp)) {
                    Text("WhatsApp Reminder", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                }

                Button(
                    onClick = onMarkPaid,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("Mark as Paid", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
