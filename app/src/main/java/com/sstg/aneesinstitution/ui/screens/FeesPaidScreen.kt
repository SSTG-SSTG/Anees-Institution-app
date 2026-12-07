package com.sstg.aneesinstitution.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sstg.aneesinstitution.data.StudentEntity
import com.sstg.aneesinstitution.viewmodel.AneesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeesPaidScreen(
    viewModel: AneesViewModel,
    onBack: () -> Unit
) {
    val students by viewModel.students.collectAsState()

    // Extract all unique months from student payment histories
    val allMonths = students.flatMap { it.paymentHistory.keys + (if (it.isFeePaid && it.lastPaidMonth.isNotBlank()) listOf(it.lastPaidMonth) else emptyList()) }.distinct().sortedDescending()

    var selectedMonth by remember { mutableStateOf<String?>(null) }

    var studentToEdit by remember { mutableStateOf<Pair<StudentEntity, String>?>(null) }
    var editMethod by remember { mutableStateOf("Cash") }
    var editReceiptId by remember { mutableStateOf("") }

    var studentToDeletePayment by remember { mutableStateOf<Pair<StudentEntity, String>?>(null) }
    var snackbarMessage by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (selectedMonth == null) "Fees Paid History" else "Paid in $selectedMonth") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectedMonth != null) {
                            selectedMonth = null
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
            if (selectedMonth == null) {
                Text("Select a month to view paid students:", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                if (allMonths.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No fee payments recorded yet.")
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
                        items(allMonths) { month ->
                            val paidCount = students.count { it.paymentHistory.containsKey(month) }
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedMonth = month },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Month: $month", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("$paidCount Students Paid", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Default.ChevronRight, contentDescription = "Open")
                                }
                            }
                        }
                    }
                }
            } else {
                val month = selectedMonth!!
                val paidStudentsForMonth = students.filter { it.paymentHistory.containsKey(month) || (it.isFeePaid && it.lastPaidMonth == month) }

                Text("Students who paid in $month:", fontWeight = FontWeight.Bold, fontSize = 16.sp)

                if (paidStudentsForMonth.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No records found for $month.")
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                        items(paidStudentsForMonth) { student ->
                            val method = student.paymentHistory[month] ?: "Cash"
                            val rawReceipt = student.receiptHistory[month]
                            val receiptId = if (!rawReceipt.isNullOrBlank()) rawReceipt else String.format(java.util.Locale.US, "%05d", (10000 + (student.id * 31 + month.hashCode()).let { kotlin.math.abs(it) } % 90000))
                            val fee = viewModel.getClassFee(student.studentClass, student.board)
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(student.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Text("Class: ${student.studentClass} | ${student.board}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Receipt ID: #$receiptId", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text("Paid: ₹$fee", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Surface(
                                            color = if (method == "GPay") MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                            shape = MaterialTheme.shapes.small
                                        ) {
                                            Text(
                                                text = method,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        IconButton(onClick = {
                                            studentToEdit = Pair(student, month)
                                            editMethod = method
                                            editReceiptId = receiptId
                                        }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = {
                                            studentToDeletePayment = Pair(student, month)
                                        }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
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

    if (studentToEdit != null) {
        val (student, month) = studentToEdit!!
        val paymentOptions = listOf("Cash", "GPay")
        AlertDialog(
            onDismissRequest = { studentToEdit = null },
            title = { Text("Edit Payment Record ($month)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Student: ${student.name} (${student.studentClass})", fontWeight = FontWeight.Medium)

                    OutlinedTextField(
                        value = editReceiptId,
                        onValueChange = { editReceiptId = it },
                        label = { Text("Receipt ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Select Payment Method:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    paymentOptions.forEach { option ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editMethod = option }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = (editMethod == option),
                                onClick = { editMethod = option }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(option, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.editStudentPaymentRecord(student.id, month, editMethod, editReceiptId)
                        snackbarMessage = "Payment record updated for ${student.name}"
                        studentToEdit = null
                    }
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { studentToEdit = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (studentToDeletePayment != null) {
        val (student, month) = studentToDeletePayment!!
        AlertDialog(
            onDismissRequest = { studentToDeletePayment = null },
            title = { Text("Delete Payment Record") },
            text = { Text("Are you sure you want to delete payment record ($month) for ${student.name}? The student will revert to unpaid status for $month.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteStudentPaymentRecord(student.id, month)
                        snackbarMessage = "Payment record deleted for ${student.name}"
                        studentToDeletePayment = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { studentToDeletePayment = null }) {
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
