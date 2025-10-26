# Itemized/OCR Receipt Scanning Implementation Guide

## Overview

This document provides a complete implementation guide for the **Itemized (I) split type** feature, which allows users to scan receipts and automatically calculate expense splits based on item assignments.

## Important Clarification

### Split Types - The Truth

There are **only TWO calculation methods** for splits:

1. **"E" (Equal)**: Total amount ÷ Number of people
2. **"M" (Manual)**: User specifies exact amounts per person

### What is "I" (Itemized)?

**"I" is NOT a third calculation method.** It's a **data source flag** that indicates:
- This expense was created from an OCR receipt scan
- The manual split amounts were derived from item assignments (not directly typed by user)
- The expense has associated metadata: `item_data_json` and `receipt_image`

**Key Insight**: An Itemized expense is essentially a **Manual split** where the calculation was done by the app (via item assignments) instead of the user doing mental math.

### Example Comparison

**Manual Split (M)**:
```
User thinks: "Alice ate the expensive steak, Bob had a salad"
User types: Alice owes $45, Bob owes $15
Result: split_type = "M", splits = [{user_id: 1, amount: 45}, {user_id: 2, amount: 15}]
```

**Itemized Split (I)**:
```
User scans receipt
OCR returns: [{"item": "Steak", "price": 45}, {"item": "Salad", "price": 15}]
User assigns: Steak → Alice, Salad → Bob
App calculates: Alice owes $45, Bob owes $15
Result: split_type = "I", splits = [{user_id: 1, amount: 45}, {user_id: 2, amount: 15}]
        + item_data_json = "[{...OCR data...}]"
        + receipt_image = "https://..."
```

Both send the same `splits` array to the backend. The only difference is the flag and metadata.

---

## Implementation Roadmap

### Phase 1: Backend API Setup

#### Actual API Endpoint (Confirmed)

**URL**: `POST /api/ocr/parse-receipt/`  
**Authentication**: Required - `Authorization: Token <your_auth_token>`  
**Content-Type**: `multipart/form-data`

**Request**:
- Single field named `image` (File) - the receipt image (jpg/png)

**Success Response (200 OK)**:
```json
{
  "items": [
    {
      "item_en": "Shrimp Gratin",
      "price": 4.58,
      "currency": "JPY",
      "price_in_cad": 0.04
    },
    {
      "item_en": "Onigiri Yakisoba Set",
      "price": 3.98,
      "currency": "JPY",
      "price_in_cad": 0.03
    }
  ]
}
```

**Error Response (400/401/500)**:
```json
{
  "error": "A descriptive error message"
}
```

**Android DTO Mapping**:
```kotlin
// POST /api/ocr/parse-receipt/
data class ReceiptOcrResponse(
    val items: List<ReceiptItem>
)

data class ReceiptItem(
    val item_en: String,      // English item name
    val price: Double,         // Price in original currency
    val currency: String,      // Currency code (e.g., "JPY")
    val price_in_cad: Double   // Converted price in CAD
)

data class OcrErrorResponse(
    val error: String
)
```

**Notes**:
- Backend does NOT return `receipt_image_url` - you'll need to handle image storage separately
- Items use `item_en` (English name) instead of just `name`
- Price is a `Double`, not a `String`
- Currency conversion to CAD is provided automatically
- No `merchant`, `date`, or `total` fields in the actual response

### Phase 2: Android App Changes

#### 2.1 Add Camera/Gallery Permissions

**File**: `app/src/main/AndroidManifest.xml`

```xml
<!-- Add before <application> -->
<uses-feature android:name="android.hardware.camera" android:required="false" />
<uses-permission android:name="android.permission.CAMERA" />
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
<!-- For Android 12 and below -->
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" 
    android:maxSdkVersion="32" />
```

#### 2.2 Update API Service

**File**: `app/src/main/java/cc/jingtianhu/groupledger/data/api/ApiService.kt`

```kotlin
@Multipart
@POST("/api/ocr/parse-receipt/")
suspend fun parseReceipt(
    @Part image: MultipartBody.Part
): ReceiptOcrResponse
```

#### 2.3 Create DTO for OCR

**File**: `app/src/main/java/cc/jingtianhu/groupledger/data/api/OcrDtos.kt`

```kotlin
package cc.jingtianhu.groupledger.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ReceiptOcrResponse(
    val items: List<ReceiptItem>
)

@JsonClass(generateAdapter = true)
data class ReceiptItem(
    @Json(name = "item_en")
    val itemEn: String,           // English item name
    val price: Double,            // Price in original currency
    val currency: String,         // Currency code (e.g., "JPY", "CAD")
    @Json(name = "price_in_cad")
    val priceInCad: Double        // Price converted to CAD
)

@JsonClass(generateAdapter = true)
data class OcrErrorResponse(
    val error: String
)
```

#### 2.4 Update ExpenseCreateRequest

**File**: `app/src/main/java/cc/jingtianhu/groupledger/data/api/LedgerDtos.kt`

```kotlin
@JsonClass(generateAdapter = true)
data class ExpenseCreateRequest(
    val group: Int,
    val payer_id: Int,
    val description: String,
    val total_amount: String,
    val split_type: String,  // "E", "M", or "I"
    val splits: List<ExpenseSplit>,
    val item_data_json: String? = null,      // NEW: OCR item data (JSON string)
    val receipt_image: String? = null,       // NEW: Local image path or URL (if backend adds image storage)
    val date: String? = null
)
```

**Note**: The backend currently does NOT return `receipt_image_url`. You have two options:
1. Store the image locally and pass the local URI as a string
2. Upload the image separately to your own storage (e.g., Firebase Storage, S3) and pass that URL
3. Request backend team to add image storage and return the URL in the OCR response

#### 2.5 Create OcrRepository

**File**: `app/src/main/java/cc/jingtianhu/groupledger/data/repository/OcrRepository.kt`

```kotlin
package cc.jingtianhu.groupledger.data.repository

import android.content.Context
import android.net.Uri
import cc.jingtianhu.groupledger.data.api.ApiService
import cc.jingtianhu.groupledger.data.api.ReceiptOcrResponse
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OcrRepository @Inject constructor(
    private val apiService: ApiService,
    @ApplicationContext private val context: Context
) {
    suspend fun parseReceipt(imageUri: Uri): ReceiptOcrResponse {
        // Convert URI to file
        val inputStream = context.contentResolver.openInputStream(imageUri)
            ?: throw Exception("Could not open image")
        
        val tempFile = File.createTempFile("receipt", ".jpg", context.cacheDir)
        tempFile.outputStream().use { outputStream ->
            inputStream.copyTo(outputStream)
        }
        
        // Create multipart request
        val requestBody = tempFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
        val imagePart = MultipartBody.Part.createFormData("image", tempFile.name, requestBody)
        
        // Call API
        val response = apiService.parseReceipt(imagePart)
        
        // Clean up temp file
        tempFile.delete()
        
        return response
    }
}
```

#### 2.6 Update GroupDetailScreen - Add Scan FAB

**File**: `app/src/main/java/cc/jingtianhu/groupledger/features/ledger/detail/GroupDetailScreen.kt`

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailScreen(
    onAddExpenseClick: (Int) -> Unit,
    onViewBalancesClick: (Int) -> Unit,
    onScanReceiptClick: (Int) -> Unit,  // NEW callback
    viewModel: GroupDetailViewModel = hiltViewModel()
) {
    // ... existing code ...
    
    Scaffold(
        // ... existing topBar ...
        floatingActionButton = {
            when (val state = groupDetailState) {
                is UiState.Success -> {
                    Column(horizontalAlignment = Alignment.End) {
                        // Existing Add Expense FAB
                        FloatingActionButton(
                            onClick = { onAddExpenseClick(state.data.id) },
                            containerColor = MaterialTheme.colorScheme.primary
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Expense")
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // NEW: Scan Receipt FAB
                        SmallFloatingActionButton(
                            onClick = { onScanReceiptClick(state.data.id) },
                            containerColor = MaterialTheme.colorScheme.secondary
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,  // Need to import
                                contentDescription = "Scan Receipt"
                            )
                        }
                    }
                }
                else -> {}
            }
        }
    ) { /* ... existing content ... */ }
}
```

**Import needed**: `androidx.compose.material.icons.filled.CameraAlt`

#### 2.7 Update AppNavHost - Add AssignItems Route

**File**: `app/src/main/java/cc/jingtianhu/groupledger/navigation/Screen.kt`

```kotlin
sealed class Screen(val route: String) {
    // ... existing routes ...
    
    object AssignItems : Screen("assign_items/{groupId}") {
        fun createRoute(groupId: Int) = "assign_items/$groupId"
    }
}
```

**File**: `app/src/main/java/cc/jingtianhu/groupledger/navigation/AppNavHost.kt`

```kotlin
composable(Screen.GroupDetail.route) { 
    GroupDetailScreen(
        onAddExpenseClick = { groupId ->
            navController.navigate(Screen.AddExpense.createRoute(groupId))
        },
        onViewBalancesClick = { groupId ->
            navController.navigate(Screen.Balance.createRoute(groupId))
        },
        onScanReceiptClick = { groupId ->  // NEW
            navController.navigate(Screen.AssignItems.createRoute(groupId))
        }
    )
}

composable(Screen.AssignItems.route) {  // NEW
    AssignItemsScreen(
        onComplete = { navController.popBackStack() },
        onCancel = { navController.popBackStack() }
    )
}
```

#### 2.8 Create AssignItemsScreen

**File**: `app/src/main/java/cc/jingtianhu/groupledger/features/ledger/assign_items/AssignItemsScreen.kt`

This is the **core UI** for the Itemized feature. Here's the complete implementation:

```kotlin
package cc.jingtianhu.groupledger.features.ledger.assign_items

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.rememberAsyncImagePainter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignItemsScreen(
    onComplete: () -> Unit,
    onCancel: () -> Unit,
    viewModel: AssignItemsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    
    // Image picker launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.processReceiptImage(it) }
    }
    
    // Trigger image picker on screen load (if no receipt yet)
    LaunchedEffect(Unit) {
        if (uiState is AssignItemsUiState.Initial) {
            imagePickerLauncher.launch("image/*")
        }
    }
    
    // Handle success
    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is AssignItemsUiState.Success -> {
                snackbarHostState.showSnackbar("Expense created successfully!")
                onComplete()
            }
            is AssignItemsUiState.Error -> {
                snackbarHostState.showSnackbar(state.message)
            }
            else -> {}
        }
    }
    
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Assign Receipt Items") },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel")
                    }
                },
                actions = {
                    if (uiState is AssignItemsUiState.ItemsLoaded) {
                        IconButton(
                            onClick = { viewModel.submitExpense() },
                            enabled = viewModel.canSubmit()
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Submit")
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            when (val state = uiState) {
                is AssignItemsUiState.Initial -> {
                    Text("Pick a receipt image to scan...")
                }
                is AssignItemsUiState.Processing -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(state.message)
                    }
                }
                is AssignItemsUiState.ItemsLoaded -> {
                    ItemAssignmentList(
                        state = state,
                        onAssignItem = { itemIndex, memberIds ->
                            viewModel.assignItemToMembers(itemIndex, memberIds)
                        }
                    )
                }
                is AssignItemsUiState.Error -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { imagePickerLauncher.launch("image/*") }) {
                            Text("Try Again")
                        }
                    }
                }
                is AssignItemsUiState.Success -> {
                    // Will auto-navigate via LaunchedEffect
                }
            }
        }
    }
}

@Composable
fun ItemAssignmentList(
    state: AssignItemsUiState.ItemsLoaded,
    onAssignItem: (Int, List<Int>) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp)
    ) {
        // Show receipt image
        item {
            state.localImageUri?.let { uri ->
                Image(
                    painter = rememberAsyncImagePainter(uri),
                    contentDescription = "Receipt",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
        
        // Show total summary
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    state.memberTotals.forEach { (memberName, amount) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(memberName)
                            Text("$${"%.2f".format(amount)}")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Divider()
            Spacer(modifier = Modifier.height(16.dp))
        }
        
        // Show items
        items(state.items.size) { index ->
            val item = state.items[index]
            val assignment = state.assignments[index]
            
            ItemAssignmentRow(
                item = item,
                assignedMembers = assignment,
                allMembers = state.members,
                onAssignClick = { selectedMemberIds ->
                    onAssignItem(index, selectedMemberIds)
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun ItemAssignmentRow(
    item: ReceiptItem,
    assignedMembers: List<Int>,
    allMembers: List<MemberInfo>,
    onAssignClick: (List<Int>) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.itemEn, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${"%.2f".format(item.price)} ${item.currency}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "≈ ${"%.2f".format(item.priceInCad)} CAD",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (assignedMembers.isNotEmpty()) {
                    Text(
                        "Assigned to: ${allMembers.filter { it.id in assignedMembers }.joinToString { it.name }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Button(onClick = { showDialog = true }) {
                Text(if (assignedMembers.isEmpty()) "Assign" else "Change")
            }
        }
    }
    
    if (showDialog) {
        MemberSelectionDialog(
            members = allMembers,
            selectedMemberIds = assignedMembers,
            onConfirm = { selected ->
                onAssignClick(selected)
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }
}

@Composable
fun MemberSelectionDialog(
    members: List<MemberInfo>,
    selectedMemberIds: List<Int>,
    onConfirm: (List<Int>) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf(selectedMemberIds.toSet()) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign to Members") },
        text = {
            Column {
                members.forEach { member ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = member.id in selected,
                            onCheckedChange = { checked ->
                                selected = if (checked) {
                                    selected + member.id
                                } else {
                                    selected - member.id
                                }
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(member.name)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selected.toList()) },
                enabled = selected.isNotEmpty()
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
```

#### 2.9 Create AssignItemsViewModel

**File**: `app/src/main/java/cc/jingtianhu/groupledger/features/ledger/assign_items/AssignItemsViewModel.kt`

```kotlin
package cc.jingtianhu.groupledger.features.ledger.assign_items

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cc.jingtianhu.groupledger.data.api.ExpenseCreateRequest
import cc.jingtianhu.groupledger.data.api.ExpenseSplit
import cc.jingtianhu.groupledger.data.api.ReceiptItem
import cc.jingtianhu.groupledger.data.repository.LedgerRepository
import cc.jingtianhu.groupledger.data.repository.OcrRepository
import cc.jingtianhu.groupledger.data.repository.PrefsRepository
import com.squareup.moshi.Moshi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MemberInfo(val id: Int, val name: String)

sealed interface AssignItemsUiState {
    object Initial : AssignItemsUiState
    data class Processing(val message: String) : AssignItemsUiState
    data class ItemsLoaded(
        val groupId: Int,
        val members: List<MemberInfo>,
        val items: List<ReceiptItem>,
        val assignments: Map<Int, List<Int>>,  // itemIndex -> List of memberIds
        val memberTotals: Map<String, Double>,  // memberName -> total amount owed
        val localImageUri: Uri?  // Local image URI for display (backend doesn't return URL)
    ) : AssignItemsUiState
    object Success : AssignItemsUiState
    data class Error(val message: String) : AssignItemsUiState
}

@HiltViewModel
class AssignItemsViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val ocrRepository: OcrRepository,
    private val ledgerRepository: LedgerRepository,
    private val prefsRepository: PrefsRepository,
    private val moshi: Moshi
) : ViewModel() {

    private val groupId: Int = savedStateHandle.get<String>("groupId")?.toInt() 
        ?: throw IllegalArgumentException("groupId is required")
    
    private val _uiState = MutableStateFlow<AssignItemsUiState>(AssignItemsUiState.Initial)
    val uiState: StateFlow<AssignItemsUiState> = _uiState
    
    private var localImageUri: Uri? = null  // Store the local image URI
    private var itemDataJson: String? = null

    fun processReceiptImage(imageUri: Uri) {
        viewModelScope.launch {
            _uiState.value = AssignItemsUiState.Processing("Scanning receipt...")
            try {
                // Store the local image URI
                localImageUri = imageUri
                
                // Call OCR API
                val ocrResponse = ocrRepository.parseReceipt(imageUri)
                
                // Convert OCR response to JSON string for storage
                val adapter = moshi.adapter(Any::class.java)
                itemDataJson = adapter.toJson(ocrResponse.items)
                
                // Fetch group members
                _uiState.value = AssignItemsUiState.Processing("Loading group members...")
                val groupDetail = ledgerRepository.getGroupDetail(groupId)
                
                // Get current user for payer
                val currentUserId = prefsRepository.getUserId() ?: 0
                val currentUsername = prefsRepository.getUsername() ?: "Unknown"
                
                // Build member list with hybrid IDs (same as AddExpenseViewModel logic)
                val members = buildList {
                    add(MemberInfo(currentUserId, currentUsername))
                    groupDetail.member_names
                        .filter { it != currentUsername }
                        .forEachIndexed { index, name ->
                            add(MemberInfo(1000 + index, name))
                        }
                }
                
                // Initialize with empty assignments
                _uiState.value = AssignItemsUiState.ItemsLoaded(
                    groupId = groupId,
                    members = members,
                    items = ocrResponse.items,
                    assignments = emptyMap(),
                    memberTotals = members.associate { it.name to 0.0 },
                    localImageUri = imageUri  // Pass the local URI for display
                )
            } catch (e: Exception) {
                _uiState.value = AssignItemsUiState.Error(
                    e.message ?: "Failed to process receipt"
                )
            }
        }
    }

    fun assignItemToMembers(itemIndex: Int, memberIds: List<Int>) {
        val currentState = _uiState.value as? AssignItemsUiState.ItemsLoaded ?: return
        
        // Update assignments
        val newAssignments = currentState.assignments.toMutableMap()
        newAssignments[itemIndex] = memberIds
        
        // Recalculate totals
        val newTotals = calculateMemberTotals(currentState.items, newAssignments, currentState.members)
        
        _uiState.value = currentState.copy(
            assignments = newAssignments,
            memberTotals = newTotals
        )
    }

    private fun calculateMemberTotals(
        items: List<ReceiptItem>,
        assignments: Map<Int, List<Int>>,
        members: List<MemberInfo>
    ): Map<String, Double> {
        val totals = members.associate { it.id to 0.0 }.toMutableMap()
        
        items.forEachIndexed { index, item ->
            val assignedMemberIds = assignments[index] ?: emptyList()
            if (assignedMemberIds.isNotEmpty()) {
                // Use priceInCad for consistency (or item.price depending on your needs)
                val itemPrice = item.priceInCad
                val amountPerPerson = itemPrice / assignedMemberIds.size
                assignedMemberIds.forEach { memberId ->
                    totals[memberId] = (totals[memberId] ?: 0.0) + amountPerPerson
                }
            }
        }
        
        // Convert to name-based map
        return members.associate { member ->
            member.name to (totals[member.id] ?: 0.0)
        }
    }

    fun canSubmit(): Boolean {
        val currentState = _uiState.value as? AssignItemsUiState.ItemsLoaded ?: return false
        // All items must be assigned
        return currentState.items.indices.all { index ->
            currentState.assignments[index]?.isNotEmpty() == true
        }
    }

    fun submitExpense() {
        val currentState = _uiState.value as? AssignItemsUiState.ItemsLoaded ?: return
        
        viewModelScope.launch {
            _uiState.value = AssignItemsUiState.Processing("Creating expense...")
            try {
                val currentUserId = prefsRepository.getUserId() ?: 0
                
                // Calculate grand total using CAD prices
                val grandTotal = currentState.items.sumOf { it.priceInCad }
                
                // Build splits from member totals
                val splits = currentState.members
                    .filter { member -> currentState.memberTotals[member.name]?.let { it > 0 } == true }
                    .map { member ->
                        ExpenseSplit(
                            user_owed_id = member.id,
                            amount_owed = "%.2f".format(currentState.memberTotals[member.name])
                        )
                    }
                
                val request = ExpenseCreateRequest(
                    group = groupId,
                    payer_id = currentUserId,
                    description = "Scanned Receipt",
                    total_amount = "%.2f".format(grandTotal),
                    split_type = "I",  // THE KEY FLAG!
                    splits = splits,
                    item_data_json = itemDataJson,
                    receipt_image = localImageUri?.toString()  // Store local URI as string, or null if you don't want to store it
                )
                
                ledgerRepository.createExpense(request)
                _uiState.value = AssignItemsUiState.Success
            } catch (e: Exception) {
                _uiState.value = AssignItemsUiState.Error(
                    e.message ?: "Failed to create expense"
                )
            }
        }
    }
}
```

---

## Testing Plan

### Unit Tests
1. Test `calculateMemberTotals()` logic
2. Test split calculation when items assigned to multiple members
3. Test edge cases (no assignments, all items to one person)

### Integration Tests
1. Test full flow: Pick image → OCR → Assign → Submit
2. Test error handling (OCR fails, network error)
3. Test that `split_type = "I"` is correctly sent

### Manual Testing Checklist
- [ ] Pick image from gallery
- [ ] OCR returns items correctly
- [ ] Can assign item to single member
- [ ] Can assign item to multiple members (price splits equally)
- [ ] Running total updates correctly
- [ ] Cannot submit until all items assigned
- [ ] Expense appears in group detail after submission
- [ ] Expense has `split_type = "I"` in backend

---

## Summary

This implementation adds a complete OCR-powered receipt scanning flow:

1. **User Flow**: Scan receipt → OCR processes → Assign items to members → Submit
2. **Data Flow**: Image → OCR API → Item list → Manual assignments → Manual split with "I" flag
3. **Key Files**:
   - `OcrRepository.kt` - API integration
   - `AssignItemsScreen.kt` - UI for item assignment
   - `AssignItemsViewModel.kt` - Business logic and calculations
   - `LedgerDtos.kt` - Updated to include `item_data_json` and `receipt_image`

The most important insight: **Itemized is Manual + Metadata**, not a third calculation method.
