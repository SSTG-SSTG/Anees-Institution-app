package com.sstg.aneesinstitution.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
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
    var selectedPaymentMethod by remember { mutableStateOf("Cash") }
    var generatedReceiptId by remember { mutableStateOf("") }
    var snackbarMessage by remember { mutableStateOf("") }

    LaunchedEffect(studentToMarkPaid) {
        if (studentToMarkPaid != null) {
            generatedReceiptId = String.format(java.util.Locale.US, "%05d", (10000..99999).random())
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }

    val calendar = Calendar.getInstance()
    val currentYear = calendar.get(Calendar.YEAR)
    val currentMonth = calendar.get(Calendar.MONTH) + 1
    val currentDay = calendar.get(Calendar.DAY_OF_MONTH)
    val currentMonthKey = String.format(java.util.Locale.US, "%04d-%02d", currentYear, currentMonth)

    val prevCal = Calendar.getInstance()
    prevCal.add(Calendar.MONTH, -1)
    val previousMonthKey = String.format(java.util.Locale.US, "%04d-%02d", prevCal.get(Calendar.YEAR), prevCal.get(Calendar.MONTH) + 1)

    // Filter unpaid students whose fee due date (admission day of month) has arrived or who have overdue pending fees
    val unpaidStudents = students.filter { student ->
        // 1. Check if student has already paid for current month
        val isPaidForCurrentMonth = student.paymentHistory.containsKey(currentMonthKey) ||
                (student.isFeePaid && student.lastPaidMonth == currentMonthKey)
        if (isPaidForCurrentMonth) return@filter false

        // Extract admission day of month
        var admDay = 1
        if (student.admissionDate.length >= 10) {
            val parts = student.admissionDate.split("-")
            if (parts.size >= 3) {
                admDay = parts[2].toIntOrNull() ?: 1
            }
        } else if (student.joiningDate.length >= 10) {
            val parts = student.joiningDate.split("-")
            if (parts.size >= 3) {
                admDay = parts[2].toIntOrNull() ?: 1
            }
        }

        // 2. Check if student has paid for previous month
        val hasPaidPreviousMonth = student.paymentHistory.containsKey(previousMonthKey) ||
                (student.isFeePaid && student.lastPaidMonth >= previousMonthKey)

        // If overdue from previous months, show immediately as pending
        if (!hasPaidPreviousMonth) {
            return@filter true
        }

        // 3. For current month, show only if today's day of month >= student's admission day of month
        currentDay >= admDay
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
        val paymentOptions = listOf("Cash", "GPay")
        AlertDialog(
            onDismissRequest = { studentToMarkPaid = null },
            title = { Text("Mark Fee as Paid") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Mark current month fee as paid for ${studentToMarkPaid!!.name}:", fontWeight = FontWeight.Medium)

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Receipt ID:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("#$generatedReceiptId", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Text("Select Payment Method:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    paymentOptions.forEach { method ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPaymentMethod = method }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = (selectedPaymentMethod == method),
                                onClick = { selectedPaymentMethod = method }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(method, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateStudentFeeStatus(studentToMarkPaid!!.id, true, selectedPaymentMethod, generatedReceiptId)
                        snackbarMessage = "Fee marked as paid (Receipt #$generatedReceiptId) for ${studentToMarkPaid!!.name}"
                        studentToMarkPaid = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    Text("Confirm Payment")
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

fun getDueMonthName(student: StudentEntity): String {
    val calendar = Calendar.getInstance()
    var targetYear = calendar.get(Calendar.YEAR)
    var targetMonth = calendar.get(Calendar.MONTH) + 1

    val lastPaid = student.lastPaidMonth.replace("/", "-")
    if (lastPaid.length >= 7) {
        val parts = lastPaid.split("-")
        if (parts.size >= 2) {
            val yr = parts[0].toIntOrNull()
            val mo = parts[1].toIntOrNull()
            if (yr != null && mo != null) {
                if (mo == 12) {
                    targetYear = yr + 1
                    targetMonth = 1
                } else {
                    targetYear = yr
                    targetMonth = mo + 1
                }
            }
        }
    }

    val cal = Calendar.getInstance()
    cal.set(Calendar.YEAR, targetYear)
    cal.set(Calendar.MONTH, targetMonth - 1)
    val monthName = cal.getDisplayName(Calendar.MONTH, Calendar.LONG, java.util.Locale.US) ?: ""
    return if (monthName.isNotBlank()) "$monthName $targetYear" else "Current Month"
}

@Composable
fun FeeDueItemCard(
    student: StudentEntity,
    feeAmount: Double,
    onMarkPaid: () -> Unit,
    onWhatsAppReminder: () -> Unit
) {
    val dueMonthName = getDueMonthName(student)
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
            Text("Due Month : $dueMonthName", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)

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
