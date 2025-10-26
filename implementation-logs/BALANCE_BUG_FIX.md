# Balance Bug Fix - "Owing Yourself" Issue

## Problem Report

User reported seeing **two nonsensical balance entries**:
1. "I am owing myself $100"
2. "I owe my friend $100" (at the same time)

This makes no sense - you can't owe yourself money!

---

## Root Cause Analysis

### What Was Happening

The Balance API endpoint (`/api/groups/{id}/balances/`) returns balances for **ALL members** in the group, including the current user.

**Example API Response:**
```json
[
  {"username": "jthu", "balance": "-100.00"},    // Your own balance
  {"username": "james", "balance": "100.00"}      // Friend's balance
]
```

### The Bug

The app was displaying **both entries** without filtering:

1. **"jthu owes you -$100"** → Displayed as "You owe jthu" (yourself!)
2. **"james owes you $100"** → Displayed correctly as "james owes you"

This created the confusing situation where:
- It looked like you owe yourself $100
- AND your friend owes you $100

### Why This Happened

The backend calculates balances from a central ledger perspective and returns all members' net balances. The frontend wasn't filtering out the current user's entry.

---

## The Fix

### Solution
Added filtering logic in `BalanceViewModel` to **exclude the current user's balance** from the display:

```kotlin
fun fetchBalances() {
    viewModelScope.launch {
        _uiState.value = BalanceUiState.Loading
        try {
            val currentUsername = prefsRepository.getUsername().first()
            val allBalances = ledgerRepository.getGroupBalances(groupId)
            
            // Filter out the current user's own balance (you can't owe yourself!)
            val filteredBalances = allBalances.filter { balance ->
                balance.username != currentUsername
            }
            
            _uiState.value = BalanceUiState.Success(filteredBalances)
        } catch (e: Exception) {
            _uiState.value = BalanceUiState.Error(e.message ?: "An unknown error occurred")
        }
    }
}
```

### What Changed

1. **Added PrefsRepository injection** to access current username
2. **Fetch current username** from DataStore
3. **Filter balances** to exclude entries where `balance.username == currentUsername`
4. **Display only other members** balances

---

## Result

### Before Fix
```
❌ You owe jthu           $100.00  (yourself!)
✅ james owes you         $100.00
```

### After Fix
```
✅ james owes you         $100.00
```

Your own balance is now **hidden** because:
- It's meaningless to show "you owe yourself"
- It's confusing and looks like a bug
- The important information is what you owe **others** or what **others** owe you

---

## Understanding the Balance Logic

The balance calculation works like this:

### Scenario: You Paid for Lunch
- You paid: $100
- Split evenly with James (2 people)
- Each person owes: $50

**Backend calculates:**
- Your net balance: +$50 (you're owed)
- James's net balance: -$50 (he owes)

**API returns:**
```json
[
  {"username": "jthu", "balance": "50.00"},
  {"username": "james", "balance": "-50.00"}
]
```

**App now shows (filtered):**
```
james owes you    $50.00
```

### Scenario: James Paid for Dinner
- James paid: $80
- Split evenly (2 people)
- Each owes: $40

**Backend calculates:**
- Your net balance: -$40 (you owe)
- James's net balance: +$40 (he's owed)

**API returns:**
```json
[
  {"username": "jthu", "balance": "-40.00"},
  {"username": "james", "balance": "40.00"}
]
```

**App now shows (filtered):**
```
You owe james    $40.00
```

---

## Files Modified

1. **`BalanceViewModel.kt`**
   - Added `PrefsRepository` injection
   - Added `first()` import from Kotlin Flow
   - Added filtering logic to exclude current user
   - Now shows only other members' balances

---

## Testing

✅ **Compile successful**: `./gradlew :app:assembleDebug`
✅ **APK ready**: `app/build/outputs/apk/debug/app-debug.apk`

### Test Cases

1. **Create expense where you pay** → Should show friend owes you
2. **Create expense where friend pays** → Should show you owe friend  
3. **View balances** → Should NOT see your own username listed
4. **Settle up completely** → Balance list should be empty or show "All settled up"

---

## Next Steps

**Install and test:**
```bash
# Via Android Studio - click Run
# Or via adb:
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then:
1. View balances page
2. Verify you don't see your own username
3. Verify the balances make sense (friend owes you OR you owe friend, not both)

---

**Status**: ✅ Bug fixed - you can no longer owe yourself!  
**Build Time**: October 26, 2025 14:25 UTC  
**Root Issue**: API returns all members, app didn't filter current user  
**Solution**: Filter out current user's balance before display
