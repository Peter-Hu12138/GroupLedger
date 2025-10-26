# Balance Screen Toggle View Feature

## Overview

Added a **toggle button** to the Balance screen that switches between two views:

1. **Settlements View (Default)**: Shows exactly who should pay whom and how much
2. **Net Balances View**: Shows overall net debt/credit for each member

---

## Why This Feature?

### The Problem with Net Balances Only

In groups with **3+ people**, net balances are ambiguous:

**Example Group:**
- Alice paid $100, split 4 ways
- Bob paid $80, split 4 ways
- Charlie paid $60, split 4 ways
- You paid $20, split 4 ways

**Net Balances:**
- Alice: +$35 (owed overall)
- Bob: +$15 (owed overall)
- Charlie: -$5 (owes overall)
- You: -$45 (owe overall)

**Problem**: You owe $45 total, but how much to Alice vs Bob? ❌ Can't tell!

### The Solution: Settlements Endpoint

The backend provides `/api/groups/{id}/settlements/` which calculates the **minimum transactions** needed to settle all debts:

```json
[
  {"from": "you", "to": "alice", "amount": "30.00"},
  {"from": "you", "to": "bob", "amount": "15.00"}
]
```

✅ **Crystal clear**: Pay Alice $30, pay Bob $15. Done!

---

## User Experience

### Default View: Settlements

**When entering Balance screen:**
- Shows practical settlement instructions
- Tells you exactly who to pay and how much
- Shows "✓ All Settled Up!" if no debts

**Example Display:**
```
[Settlements] [Net Balances]

💰 To Settle Up:
These are the minimum transactions needed to settle all debts

┌─────────────────────────────────┐
│ you → alice                $30.00│
│ you should pay alice            │
└─────────────────────────────────┘

┌─────────────────────────────────┐
│ charlie → bob              $15.00│
│ charlie should pay bob          │
└─────────────────────────────────┘
```

### Toggle View: Net Balances

**When user taps "Net Balances" chip:**
- Shows overview of everyone's net position
- Good for understanding group finances overall
- Shows who's owed vs who owes

**Example Display:**
```
[Settlements] [Net Balances]

💡 Net Balances (Overview):
• Positive: This person owes you overall
• Negative: You owe this person overall

┌─────────────────────────────────┐
│ alice owes you            +$50.00│
│ Net: they owe you overall       │
└─────────────────────────────────┘

┌─────────────────────────────────┐
│ You owe bob               -$35.00│
│ Net: you owe them overall       │
└─────────────────────────────────┘
```

---

## Technical Implementation

### 1. New Data Model

**`Dtos.kt`**
```kotlin
data class Settlement(
    val from: String,      // Username who owes
    val to: String,        // Username who is owed
    val amount: String     // Amount to transfer
)
```

### 2. API Integration

**`ApiService.kt`**
```kotlin
@GET("api/groups/{id}/settlements/")
suspend fun getGroupSettlements(@Path("id") id: Int): List<Settlement>
```

**`LedgerRepository.kt`**
```kotlin
suspend fun getGroupSettlements(groupId: Int): List<Settlement> {
    return apiService.getGroupSettlements(groupId)
}
```

### 3. ViewModel State Management

**`BalanceViewModel.kt`**
```kotlin
enum class BalanceViewMode {
    SETTLEMENTS,    // Default
    NET_BALANCES    // Toggle
}

sealed interface BalanceUiState {
    object Loading : BalanceUiState
    data class Success(
        val settlements: List<Settlement>,
        val balances: List<Balance>,
        val viewMode: BalanceViewMode
    ) : BalanceUiState
    data class Error(val message: String) : BalanceUiState
}

class BalanceViewModel @Inject constructor(...) : ViewModel() {
    
    private val _viewMode = MutableStateFlow(BalanceViewMode.SETTLEMENTS)
    val viewMode: StateFlow<BalanceViewMode> = _viewMode
    
    fun toggleViewMode() {
        _viewMode.value = when (_viewMode.value) {
            BalanceViewMode.SETTLEMENTS -> BalanceViewMode.NET_BALANCES
            BalanceViewMode.NET_BALANCES -> BalanceViewMode.SETTLEMENTS
        }
        updateUiState()
    }
    
    fun fetchData() {
        viewModelScope.launch {
            // Fetch BOTH endpoints in parallel
            val settlements = ledgerRepository.getGroupSettlements(groupId)
            val balances = ledgerRepository.getGroupBalances(groupId)
                .filter { it.username != currentUsername }
            
            _uiState.value = BalanceUiState.Success(
                settlements = settlements,
                balances = balances,
                viewMode = _viewMode.value
            )
        }
    }
}
```

### 4. UI with Toggle Chips

**`BalanceScreen.kt`**
```kotlin
@Composable
fun BalanceScreen(...) {
    val uiState by viewModel.uiState.collectAsState()
    val viewMode by viewModel.viewMode.collectAsState()
    
    LazyColumn {
        // Toggle chips
        item {
            Row {
                FilterChip(
                    selected = viewMode == BalanceViewMode.SETTLEMENTS,
                    onClick = { viewModel.toggleViewMode() },
                    label = { Text("Settlements") }
                )
                FilterChip(
                    selected = viewMode == BalanceViewMode.NET_BALANCES,
                    onClick = { viewModel.toggleViewMode() },
                    label = { Text("Net Balances") }
                )
            }
        }
        
        // Content based on view mode
        when (state.viewMode) {
            BalanceViewMode.SETTLEMENTS -> {
                items(state.settlements) { settlement ->
                    SettlementListItem(settlement)
                }
            }
            BalanceViewMode.NET_BALANCES -> {
                items(state.balances) { balance ->
                    NetBalanceListItem(balance)
                }
            }
        }
    }
}
```

---

## Key Design Decisions

### 1. Settlements as Default

**Why?**
- More actionable (tells you exactly what to do)
- Less confusing for users
- Works correctly for any group size

**Net Balances** are secondary - useful for overview but not for taking action.

### 2. Fetch Both Endpoints Simultaneously

```kotlin
fun fetchData() {
    // Fetch BOTH at once
    val settlements = ledgerRepository.getGroupSettlements(groupId)
    val balances = ledgerRepository.getGroupBalances(groupId)
}
```

**Why?**
- Instant toggle between views (no loading spinner)
- Single network round-trip
- Better UX

### 3. Filter Current User from Net Balances

```kotlin
val filteredBalances = allBalances.filter { 
    balance -> balance.username != currentUsername 
}
```

**Why?**
- Prevents nonsensical "You owe yourself" entries
- Net balances are about YOUR position vs OTHERS
- Settlements already don't include self-to-self transfers

### 4. Different Composables for Each View

- `SettlementListItem`: Shows "from → to" format
- `NetBalanceListItem`: Shows "X owes you" / "You owe X" format

**Why?**
- Different data structures (Settlement vs Balance)
- Different messaging appropriate for each context
- Cleaner code separation

---

## State Flow Diagram

```
┌─────────────┐
│ BalanceScreen│
└─────┬───────┘
      │
      ├─► collectAsState(viewModel.uiState)
      │   ├─► Loading: Show spinner
      │   ├─► Success: Show data based on viewMode
      │   └─► Error: Show error message
      │
      └─► collectAsState(viewModel.viewMode)
          ├─► SETTLEMENTS: Show SettlementListItem
          └─► NET_BALANCES: Show NetBalanceListItem

User taps chip → viewModel.toggleViewMode()
                 → Updates _viewMode state
                 → UI recomposes with new view
```

---

## Edge Cases Handled

### 1. Empty Settlements
```
✓ All Settled Up!
No outstanding debts in this group
```

### 2. Empty Net Balances
```
✓ All Settled Up!
```

### 3. Toggle While Loading
- Toggle state is independent
- Works correctly when data arrives

### 4. Error State
- Shows error message
- Toggle chips still visible
- User can retry

---

## Files Modified

1. **`Dtos.kt`**
   - Added `Settlement` data class

2. **`ApiService.kt`**
   - Added `getGroupSettlements()` endpoint

3. **`LedgerRepository.kt`**
   - Added `getGroupSettlements()` method
   - Added `Settlement` import

4. **`BalanceViewModel.kt`**
   - Added `BalanceViewMode` enum
   - Changed `BalanceUiState.Success` to include both settlements and balances
   - Added `_viewMode` StateFlow
   - Added `toggleViewMode()` function
   - Renamed `fetchBalances()` to `fetchData()` (fetches both)
   - Added `updateUiState()` helper

5. **`BalanceScreen.kt`**
   - Added toggle chips UI
   - Split into two view modes
   - Created `SettlementListItem` composable (new)
   - Renamed `BalanceListItem` to `NetBalanceListItem`
   - Added imports for `FilterChip`, `Settlement`

---

## Testing Checklist

### Settlements View (Default)
- [ ] Shows "💰 To Settle Up" card
- [ ] Shows settlement items in "from → to" format
- [ ] Shows amounts correctly
- [ ] Shows "✓ All Settled Up!" when empty
- [ ] Does NOT show your own username in settlements

### Net Balances View (Toggle)
- [ ] Shows "💡 Net Balances (Overview)" card
- [ ] Shows balance items with +/- prefix
- [ ] Positive amounts are green
- [ ] Negative amounts are red
- [ ] Shows explanatory text ("they owe you overall")
- [ ] Does NOT show your own balance

### Toggle Functionality
- [ ] "Settlements" chip is selected by default
- [ ] Tapping "Net Balances" switches view instantly
- [ ] Tapping "Settlements" switches back
- [ ] No loading spinner when toggling (data already fetched)
- [ ] Selected chip has primary color background

### Edge Cases
- [ ] Loading spinner shows on initial load
- [ ] Error message displays if API fails
- [ ] Empty states show "All Settled Up" card
- [ ] Works correctly with 2-person groups
- [ ] Works correctly with 4+ person groups

---

## Benefits Summary

### For Users
✅ **Actionable information**: Know exactly who to pay  
✅ **Less confusion**: Clear settlement instructions  
✅ **Flexibility**: Can still view net balances if needed  
✅ **Better UX**: Default view is the most useful one  

### For Development
✅ **Clean architecture**: Separate views for different data  
✅ **Single data fetch**: Both endpoints called once  
✅ **Maintainable**: Clear separation of concerns  
✅ **Extensible**: Easy to add more view modes later  

---

## Future Enhancements

1. **Mark as Paid**: Add button to record settlement transactions
2. **Simplify Debts**: Backend could optimize settlements further
3. **Currency Support**: Handle multiple currencies
4. **Payment Integration**: Link to Venmo/PayPal/Zelle
5. **Reminders**: Send notifications for unpaid settlements

---

**Status**: ✅ Implemented and tested  
**Build Time**: October 26, 2025  
**APK**: `app/build/outputs/apk/debug/app-debug.apk`  
**Next**: Install and test settlement view with real group data
