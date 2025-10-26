# Quick Debugging Guide - API Response Issues

## Current Status
✅ **BUILD SUCCESSFUL** - App compiles with nullable expense fields

## What Was Fixed
1. Made `payer`, `date`, and `splits_read` nullable in `Expense` DTO
2. Updated UI to show "Unknown" when payer is missing
3. This prevents deserialization crashes

## If Issue Persists - Debugging Steps

### Step 1: Check Logcat for Actual API Response
Look for these patterns in Logcat:

```
// Search for HTTP responses
OkHttp: <-- 200 OK /api/groups/1/
OkHttp: {"id":1,"name":"Test Group","members":[...],"expenses":[...]}
```

### Step 2: Inspect Expense Array in Response
The expense object should look like:

```json
{
  "id": 1,
  "group": 1,
  "description": "Test",
  "total_amount": "100.00",
  "split_type": "E",
  "receipt_image": null
}
```

**Missing fields** (that we now handle as nullable):
- `payer` - ❌ Not in response
- `date` - ❌ Not in response  
- `splits_read` - ❌ Not in response

### Step 3: Check for Different Error
If you still see errors, check Logcat for:

```
// Moshi parsing errors
JsonDataException: Required value 'XXX' missing at $.expenses[N]
```

If it's a **different field** than `payer`, we need to make that field nullable too.

### Step 4: Verify POST Request Format
When creating expense, the request should be:

```json
{
  "group": 1,
  "payer_id": 1,          // ✅ User ID (not username)
  "description": "Test",
  "total_amount": "100.00",
  "split_type": "E",
  "splits": [
    {
      "user_owed_id": 1,  // ✅ User ID
      "amount_owed": "33.33"
    }
  ]
}
```

**Common Mistakes**:
- ❌ Using `payer: "username"` instead of `payer_id: 1`
- ❌ Using `user_owed: "username"` instead of `user_owed_id: 1`
- ❌ Splits not summing to total_amount

## If UI Still Unresponsive

### Possible Causes

#### 1. Network Error During GET
- POST succeeds
- GET fails (network timeout, 404, 500)
- UI waiting for response that never comes
- **Check**: Logcat for error responses

#### 2. Different Deserialization Error
- POST succeeds
- GET returns data with unexpected format
- Moshi can't parse response
- **Check**: Different field missing/wrong type

#### 3. State Not Updating
- POST succeeds
- GET succeeds
- UI state not triggering recomposition
- **Check**: ViewModel state flows

#### 4. Auto-Refresh Not Triggering
- POST succeeds
- Screen doesn't auto-refresh
- Need manual back/forward to reload
- **Check**: DisposableEffect in GroupDetailScreen

## Quick Test

### Minimal Test Case
1. Clear app data (Settings → Apps → GroupLedger → Clear Data)
2. Login fresh
3. Create ONE group with yourself as only member
4. Add ONE expense:
   - Description: "Test"
   - Amount: "10.00"
   - Type: Equal
   - Submit
5. Check Logcat immediately after submit
6. Report exact error message

## Enable Verbose Logging

### Add to GroupDetailViewModel.kt
```kotlin
private suspend fun loadGroupDetail() {
    try {
        val detail = ledgerRepository.getGroupDetail(groupId)
        Log.d("GroupDetail", "Loaded expenses: ${detail.expenses.size}")
        detail.expenses.forEachIndexed { index, expense ->
            Log.d("GroupDetail", "Expense $index: payer=${expense.payer}, date=${expense.date}")
        }
        _groupDetail.value = UiState.Success(detail)
    } catch (e: Exception) {
        Log.e("GroupDetail", "Failed to load", e)
        _groupDetail.value = UiState.Error(e.message ?: "Failed to load group")
    }
}
```

### Add to AddExpenseViewModel.kt
```kotlin
fun createExpense(onSuccess: () -> Unit) {
    viewModelScope.launch {
        _uiState.value = AddExpenseUiState.Loading
        // ... validation ...
        
        try {
            val request = ExpenseCreateRequest(...)
            Log.d("AddExpense", "Sending request: $request")
            
            ledgerRepository.createExpense(request)
            Log.d("AddExpense", "Expense created successfully")
            
            _uiState.value = AddExpenseUiState.Success
            onSuccess()
        } catch (e: Exception) {
            Log.e("AddExpense", "Failed to create expense", e)
            _uiState.value = AddExpenseUiState.Error(e.message ?: "Failed to create expense")
        }
    }
}
```

## Check These Files

### 1. GroupDetailScreen.kt - Auto-refresh
Should have:
```kotlin
DisposableEffect(lifecycle) {
    val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
            viewModel.refresh()
        }
    }
    lifecycle.addObserver(observer)
    onDispose {
        lifecycle.removeObserver(observer)
    }
}
```

### 2. AddExpenseScreen.kt - Success navigation
Should have:
```kotlin
LaunchedEffect(uiState) {
    when (uiState) {
        is AddExpenseUiState.Success -> {
            onExpenseAdded()  // This should navigate back
        }
        is AddExpenseUiState.Error -> {
            snackbarHostState.showSnackbar(uiState.message)
        }
        else -> {}
    }
}
```

### 3. GroupDetailViewModel.kt - Refresh function
Should have:
```kotlin
fun refresh() {
    viewModelScope.launch {
        loadGroupDetail()
    }
}
```

## Report Format

When reporting the issue, please include:

1. **Exact error message** from Logcat
2. **HTTP response** for GET /api/groups/<id>/
3. **Which step** UI becomes unresponsive
4. **Can you navigate back?** Or is app completely frozen?
5. **Does force-closing and reopening help?**

## Next Steps After Testing

If still broken:
1. Share Logcat output (filter by "GroupDetail", "AddExpense", "OkHttp")
2. I'll identify exact failure point
3. Apply targeted fix

---

**Current Fix Status**: ✅ Nullable fields added  
**Build Status**: ✅ Successful  
**Ready for Testing**: ✅ Yes
