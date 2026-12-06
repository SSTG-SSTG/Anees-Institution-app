package com.sstg.aneesinstitution.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sstg.aneesinstitution.viewmodel.AneesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassFeeSettingsScreen(
    viewModel: AneesViewModel,
    onBack: () -> Unit
) {
    val classFees by viewModel.classFees.collectAsState()
    val cbseIncrement by viewModel.cbseFeeIncrement.collectAsState()

    var editingClass by remember { mutableStateOf<String?>(null) }
    var feeInput by remember { mutableStateOf("") }

    var showCbseDialog by remember { mutableStateOf(false) }
    var cbseInput by remember { mutableStateOf("") }

    var snackbarMessage by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }

    val classOptions = listOf(
        "1st Standard", "2nd Standard", "3rd Standard", "4th Standard",
        "5th Standard", "6th Standard", "7th Standard", "8th Standard",
        "9th Standard", "10th Standard", "11th Standard", "12th Standard"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Class-Wise Fee Settings") },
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Tap any class to update its default State Board (SB) monthly fee:", fontWeight = FontWeight.Bold, fontSize = 15.sp)

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(classOptions) { className ->
                    val sbFee = classFees[className] ?: 500.0
                    val cbseFee = sbFee + cbseIncrement
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editingClass = className
                                feeInput = sbFee.toString()
                            },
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
                                Text(className, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("SB Fee: ₹$sbFee  |  CBSE Fee: ₹$cbseFee", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // CBSE Extra Increment Box at the Bottom
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        cbseInput = cbseIncrement.toString()
                        showCbseDialog = true
                    },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("CBSE Extra Fee Increment", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text("Added automatically over SB Fee for CBSE students", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("+₹$cbseIncrement", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Default.Settings, contentDescription = "Edit CBSE Increment", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Edit Class SB Fee Dialog
        if (editingClass != null) {
            AlertDialog(
                onDismissRequest = { editingClass = null },
                title = { Text("Update SB Fee for $editingClass") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Enter new State Board base monthly fee amount:")
                        OutlinedTextField(
                            value = feeInput,
                            onValueChange = { feeInput = it },
                            label = { Text("Amount (₹)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val amount = feeInput.toDoubleOrNull()
                        if (amount != null && amount >= 0) {
                            val targetClass = editingClass!!
                            viewModel.setClassFee(targetClass, amount) { success, errorMsg ->
                                snackbarMessage = if (success) {
                                    "SB Fee for $targetClass updated to ₹$amount & synced to Cloud!"
                                } else {
                                    "Cloud sync error: $errorMsg"
                                }
                            }
                            editingClass = null
                        }
                    }) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingClass = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Edit CBSE Increment Dialog
        if (showCbseDialog) {
            AlertDialog(
                onDismissRequest = { showCbseDialog = false },
                title = { Text("Update CBSE Extra Fee Increment") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Enter extra amount to add for CBSE students over SB fee:")
                        OutlinedTextField(
                            value = cbseInput,
                            onValueChange = { cbseInput = it },
                            label = { Text("Extra Amount (₹)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val amount = cbseInput.toDoubleOrNull()
                        if (amount != null && amount >= 0) {
                            viewModel.setCbseFeeIncrement(amount) { success, errorMsg ->
                                snackbarMessage = if (success) {
                                    "CBSE increment updated to +₹$amount & synced to Cloud!"
                                } else {
                                    "Cloud sync error: $errorMsg"
                                }
                            }
                            showCbseDialog = false
                        }
                    }) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCbseDialog = false }) {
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
