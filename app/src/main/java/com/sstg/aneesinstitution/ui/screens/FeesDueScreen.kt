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

fun getEarliestUnpaidMonth(student: StudentEntity): String? {
    val calendar = Calendar.getInstance()
    val currentYear = calendar.get(Calendar.YEAR)
    val currentMonth = calendar.get(Calendar.MONTH) + 1

    val dateStr = if (student.admissionDate.length >= 10) student.admissionDate else student.joiningDate
    var startYear = currentYear
    var startMonth = currentMonth

    if (dateStr.length >= 10) {
        val parts = dateStr.replace("/", "-").split("-")
        if (parts.size >= 2) {
            startYear = parts[0].toIntOrNull() ?: currentYear
            startMonth = parts[1].toIntOrNull() ?: currentMonth
        }
    }

    var yr = startYear
    var mo = startMonth

    while (yr < currentYear || (yr == currentYear && mo <= currentMonth)) {
        val mKey = String.format(java.util.Locale.US, "%04d-%02d", yr, mo)
        val isPaidForMKey = student.paymentHistory.containsKey(mKey) ||
                (student.isFeePaid && student.lastPaidMonth == mKey)

        if (!isPaidForMKey) {
            return mKey
        }

        if (mo == 12) {
            yr++
            mo = 1
        } else {
            mo++
        }
    }

    return null
}

fun formatDueMonthName(monthKey: String): String {
    try {
        val parts = monthKey.split("-")
        if (parts.size == 2) {
            val yr = parts[0].toInt()
            val mo = parts[1].toInt()
            val cal = Calendar.getInstance()
            cal.set(Calendar.YEAR, yr)
            cal.set(Calendar.MONTH, mo - 1)
            val monthName = cal.getDisplayName(Calendar.MONTH, Calendar.LONG, java.util.Locale.US) ?: ""
            if (monthName.isNotBlank()) return "$monthName $yr"
        }
    } catch (_: Exception) {}
    return monthKey
}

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
    var studentToMarkPaidWithMonth by remember { mutableStateOf<Pair<StudentEntity, String>?>(null) }
    var selectedPaymentMethod by remember { mutableStateOf("Cash") }
    var generatedReceiptId by remember { mutableStateOf("") }
    var snackbarMessage by remember { mutableStateOf("") }

    LaunchedEffect(studentToMarkPaidWithMonth) {
        if (studentToMarkPaidWithMonth != null) {
            generatedReceiptId = String.format(java.util.Locale.US, "%05d", (10000..99999).random())
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }

    val calendar = Calendar.getInstance()
    val currentYear = calendar.get(Calendar.YEAR)
    val currentMonth = calendar.get(Calendar.MONTH) + 1
    val currentDay = calendar.get(Calendar.DAY_OF_MONTH)
    val currentMonthKey = String.format(java.util.Locale.US, "%04d-%02d", currentYear, currentMonth)

    // Filter unpaid students sequentially starting from their joining/admission month up to current month
    val unpaidStudentsWithMonth = students.mapNotNull { student ->
        val dueMonthKey = getEarliestUnpaidMonth(student) ?: return@mapNotNull null

        var admDay = 1
        val dateStr = if (student.admissionDate.length >= 10) student.admissionDate else student.joiningDate
        if (dateStr.length >= 10) {
            val parts = dateStr.replace("/", "-").split("-")
            if (parts.size >= 3) {
                admDay = parts[2].toIntOrNull() ?: 1
            }
        }

        if (dueMonthKey < currentMonthKey) {
            // Overdue from a previous month! Show immediately regardless of current day of month
            Pair(student, dueMonthKey)
        } else {
            // Current month due! Show only if current day of month >= student's admission day of month
            if (currentDay >= admDay) {
                Pair(student, dueMonthKey)
            } else {
                null
            }
        }
    }

    val filteredStudents = unpaidStudentsWithMonth.filter { (s, _) ->
        if (searchQuery.isBlank()) true
        else s.name.contains(searchQuery, true) ||
             s.studentClass.contains(searchQuery, true) ||
             s.school.contains(searchQuery, true) ||
             s.parentName.contains(searchQuery, true)
    }

    val unpaidReportText = buildString {
        append("ANEES INSTITUTION\n")
        append("FEES DUE REPORT\n\n")
        if (unpaidStudentsWithMonth.isEmpty()) {
            append("All students have paid their fees!")
        } else {
            unpaidStudentsWithMonth.forEachIndexed { index, (s, dueMonthKey) ->
                val fee = viewModel.getClassFee(s.studentClass, s.board)
                val mName = formatDueMonthName(dueMonthKey)
                append("${index + 1}. ${s.name} (${s.studentClass}) - Due ($mName): ₹$fee\n")
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Fees Due") },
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
                        Text("${unpaidStudentsWithMonth.size}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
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

            if (unpaidStudentsWithMonth.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Fantastic! No pending fees.", fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                }
            } else if (filteredStudents.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No unpaid students match your search.", fontWeight = FontWeight.Medium)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(filteredStudents) { (student, dueMonthKey) ->
                        val fee = viewModel.getClassFee(student.studentClass, student.board)
                        FeeDueItemCard(
                            student = student,
                            dueMonthKey = dueMonthKey,
                            feeAmount = fee,
                            onMarkPaid = { studentToMarkPaidWithMonth = Pair(student, dueMonthKey) },
                            onWhatsAppReminder = {
                                val dueMonthName = formatDueMonthName(dueMonthKey)
                                val msg = "Dear Parent, this is a gentle reminder from Anees Institution that tuition fee of ₹$fee for ${student.name} (${student.studentClass}) for $dueMonthName is due. Kindly clear the dues. Thank you!"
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

    if (studentToMarkPaidWithMonth != null) {
        val (student, dueMonthKey) = studentToMarkPaidWithMonth!!
        val dueMonthName = formatDueMonthName(dueMonthKey)
        val paymentOptions = listOf("Cash", "GPay")

        AlertDialog(
            onDismissRequest = { studentToMarkPaidWithMonth = null },
            title = { Text("Mark Fee as Paid") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Mark $dueMonthName fee as paid for ${student.name}:", fontWeight = FontWeight.Medium)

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
                        viewModel.updateStudentFeeStatusForMonth(student.id, dueMonthKey, true, selectedPaymentMethod, generatedReceiptId)
                        snackbarMessage = "Fee ($dueMonthName) marked as paid for ${student.name}"
                        studentToMarkPaidWithMonth = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    Text("Confirm Payment")
                }
            },
            dismissButton = {
                TextButton(onClick = { studentToMarkPaidWithMonth = null }) {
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
    dueMonthKey: String,
    feeAmount: Double,
    onMarkPaid: () -> Unit,
    onWhatsAppReminder: () -> Unit
) {
    val dueMonthName = formatDueMonthName(dueMonthKey)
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
