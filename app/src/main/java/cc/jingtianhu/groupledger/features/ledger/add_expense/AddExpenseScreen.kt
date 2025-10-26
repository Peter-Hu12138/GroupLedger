package cc.jingtianhu.groupledger.features.ledger.add_expense

import android.Manifest
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import cc.jingtianhu.groupledger.features.ledger.item_assignment.ItemAssignmentScreen
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun AddExpenseScreen(
    onExpenseAdded: () -> Unit,
    viewModel: AddExpenseViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val description by viewModel.description.collectAsState()
    val totalAmount by viewModel.totalAmount.collectAsState()
    val selectedPayer by viewModel.selectedPayer.collectAsState()
    val splitType by viewModel.splitType.collectAsState()
    val members by viewModel.members.collectAsState()
    val calculatedSplits by viewModel.calculatedSplits.collectAsState()
    val manualSplits by viewModel.manualSplits.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    
    // OCR state
    var showItemAssignment by remember { mutableStateOf(false) }
    var ocrItems by remember { mutableStateOf<List<cc.jingtianhu.groupledger.data.api.ReceiptItem>>(emptyList()) }
    
    // Camera/Gallery launchers
    val cameraImageUri = remember { mutableStateOf<Uri?>(null) }
    
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && cameraImageUri.value != null) {
            viewModel.scanReceipt(cameraImageUri.value!!)
        }
    }
    
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.scanReceipt(it) }
    }
    
    // Permission handling
    val permissionState = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.CAMERA,
            Manifest.permission.READ_MEDIA_IMAGES
        )
    )
    
    var showImageSourceDialog by remember { mutableStateOf(false) }

    // Handle UI state changes
    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is AddExpenseUiState.Success -> {
                onExpenseAdded()
            }
            is AddExpenseUiState.Error -> {
                snackbarHostState.showSnackbar(state.message)
                viewModel.clearError()
            }
            is AddExpenseUiState.OcrSuccess -> {
                ocrItems = state.items
                showItemAssignment = true
            }
            else -> {}
        }
    }
    
    // Show item assignment screen
    if (showItemAssignment && ocrItems.isNotEmpty()) {
        ItemAssignmentScreen(
            items = ocrItems,
            members = members,
            onAssignmentsComplete = { assignments ->
                viewModel.applyOcrResults(assignments)
                showItemAssignment = false
                ocrItems = emptyList()
            },
            onBack = {
                showItemAssignment = false
                ocrItems = emptyList()
                viewModel.clearError()
            }
        )
        return
    }
    
    // Image source dialog
    if (showImageSourceDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showImageSourceDialog = false },
            title = { Text("Choose Image Source") },
            text = {
                Column {
                    OutlinedButton(
                        onClick = {
                            showImageSourceDialog = false
                            if (permissionState.allPermissionsGranted) {
                                val imageFile = File(context.cacheDir, "images")
                                imageFile.mkdirs()
                                val file = File(imageFile, "receipt_${System.currentTimeMillis()}.jpg")
                                cameraImageUri.value = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                                cameraLauncher.launch(cameraImageUri.value)
                            } else {
                                permissionState.launchMultiplePermissionRequest()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("📷 Take Photo")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            showImageSourceDialog = false
                            galleryLauncher.launch("image/*")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🖼️ Choose from Gallery")
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showImageSourceDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { TopAppBar(title = { Text("Add Expense") }) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // OCR Scan Button
                item {
                    OutlinedButton(
                        onClick = { showImageSourceDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = uiState !is AddExpenseUiState.Loading
                    ) {
                        Text("📷 Scan Receipt with OCR")
                    }
                }

                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { viewModel.setDescription(it) },
                        label = { Text("Description") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = uiState !is AddExpenseUiState.Loading
                    )
                }

                item {
                    OutlinedTextField(
                        value = totalAmount,
                        onValueChange = { viewModel.setTotalAmount(it) },
                        label = { Text("Total Amount") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        enabled = uiState !is AddExpenseUiState.Loading
                    )
                }

                item {
                    Text("Paid by:", style = MaterialTheme.typography.titleMedium)
                    PayerDropdown(
                        members = members,
                        selectedPayer = selectedPayer,
                        onPayerSelected = { viewModel.setSelectedPayer(it) },
                        enabled = uiState !is AddExpenseUiState.Loading
                    )
                }

                item {
                    Text("Split Type:", style = MaterialTheme.typography.titleMedium)
                    SplitTypeSelector(
                        selectedType = splitType,
                        onTypeSelected = { viewModel.setSplitType(it) },
                        enabled = uiState !is AddExpenseUiState.Loading
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Split Details:", style = MaterialTheme.typography.titleMedium)
                }

                when (splitType) {
                    "E" -> {
                        items(calculatedSplits) { split ->
                            SplitDisplayItem(split)
                        }
                    }
                    "M" -> {
                        items(manualSplits) { split ->
                            ManualSplitItem(
                                split = split,
                                onAmountChanged = { member, amount ->
                                    viewModel.updateManualSplit(member, amount)
                                },
                                enabled = uiState !is AddExpenseUiState.Loading
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.createExpense(onExpenseAdded) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = uiState !is AddExpenseUiState.Loading
                    ) {
                        Text("Create Expense")
                    }
                }
            }

            if (uiState is AddExpenseUiState.Loading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
fun PayerDropdown(
    members: List<MemberInfo>,
    selectedPayer: MemberInfo?,
    onPayerSelected: (MemberInfo) -> Unit,
    enabled: Boolean
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        OutlinedTextField(
            value = selectedPayer?.username ?: "Select payer",
            onValueChange = {},
            readOnly = true,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { if (enabled) expanded = true },
            enabled = enabled,
            trailingIcon = {
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            members.forEach { member ->
                DropdownMenuItem(
                    text = { Text(member.username) },
                    onClick = {
                        onPayerSelected(member)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun SplitTypeSelector(
    selectedType: String,
    onTypeSelected: (String) -> Unit,
    enabled: Boolean
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = selectedType == "E",
                onClick = { if (enabled) onTypeSelected("E") },
                enabled = enabled
            )
            Text("Split Evenly", modifier = Modifier.clickable(enabled = enabled) { if (enabled) onTypeSelected("E") })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = selectedType == "M",
                onClick = { if (enabled) onTypeSelected("M") },
                enabled = enabled
            )
            Text("Manual Split", modifier = Modifier.clickable(enabled = enabled) { if (enabled) onTypeSelected("M") })
        }
    }
}

@Composable
fun SplitDisplayItem(split: SplitInfo) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(split.member.username)
            Text("$${String.format("%.2f", split.amount.toDoubleOrNull() ?: 0.0)}")
        }
    }
}

@Composable
fun ManualSplitItem(
    split: SplitInfo,
    onAmountChanged: (MemberInfo, String) -> Unit,
    enabled: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                split.member.username,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = split.amount,
                onValueChange = { onAmountChanged(split.member, it) },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                enabled = enabled,
                singleLine = true
            )
        }
    }
}
