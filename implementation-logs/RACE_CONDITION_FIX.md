# Race Condition Fix - Payer Value Issue

## Problem Description
The user reported: "payer value was missing after $ everytime i try to create expenses"

## Root Cause
There was a **race condition** in the `AddExpenseViewModel` initialization:

```kotlin
// BEFORE (PROBLEMATIC):
init {
    loadCurrentUser()      // Launch async
    fetchGroupMembers()    // Launch async (parallel)
}

private fun loadCurrentUser() {
    viewModelScope.launch {
        _currentUserId.value = prefsRepository.getUserId().first()
        _currentUsername.value = prefsRepository.getUsername().first()
    }
}

private fun fetchGroupMembers() {
    viewModelScope.launch {
        // Problem: currentUsername might still be null here!
        val currentUsername = _currentUsername.value
        val currentUserMember = memberList.find { it.username == currentUsername }
        // If currentUsername is null, this won't match, so no payer is set
    }
}
```

### What Was Happening
1. `init` block launches TWO coroutines in parallel
2. `loadCurrentUser()` starts loading username from DataStore (async operation)
3. `fetchGroupMembers()` starts loading members from API (async operation)
4. `fetchGroupMembers()` tries to access `_currentUsername.value` **before** it's loaded
5. Since `_currentUsername.value` is still `null`, it can't find the current user in the member list
6. No payer is set as default (`_selectedPayer.value` remains `null`)
7. UI shows empty/missing payer value

## Solution
Changed the initialization to be **sequential** instead of parallel:

```kotlin
// AFTER (FIXED):
init {
    viewModelScope.launch {
        // Load current user FIRST, then fetch group members
        loadCurrentUser()       // Await completion
        fetchGroupMembers()     // Then execute
    }
}

private suspend fun loadCurrentUser() {  // Now suspend function
    _currentUserId.value = prefsRepository.getUserId().first()
    _currentUsername.value = prefsRepository.getUsername().first()
}

private suspend fun fetchGroupMembers() {  // Now suspend function
    try {
        val groupDetail = ledgerRepository.getGroupDetail(groupId)
        val currentUsername = _currentUsername.value  // Now guaranteed to be loaded
        
        val memberList = groupDetail.members.map { member ->
            MemberInfo(member.id, member.username)
        }
        
        _members.value = memberList
        
        // Set current user as default payer (now works correctly!)
        val currentUserMember = memberList.find { it.username == currentUsername }
        if (currentUserMember != null) {
            _selectedPayer.value = currentUserMember  // ✅ Payer is set!
        } else if (memberList.isNotEmpty()) {
            _selectedPayer.value = memberList.first()
        }
        
        _manualSplits.value = memberList.map { SplitInfo(it, "0.00") }
    } catch (e: Exception) {
        _uiState.value = AddExpenseUiState.Error("Failed to load members: ${e.message}")
    }
}
```

## Key Changes
1. ✅ Wrapped both calls in a single `viewModelScope.launch { }`
2. ✅ Changed `loadCurrentUser()` from `private fun` to `private suspend fun`
3. ✅ Changed `fetchGroupMembers()` from `private fun` to `private suspend fun`
4. ✅ Removed nested `viewModelScope.launch` from both functions
5. ✅ Made execution sequential: load user info → then load members

## Benefits
- **Guaranteed Order**: Current user info is always loaded before trying to use it
- **No Race Condition**: Functions execute sequentially, not in parallel
- **Deterministic**: Payer is always set correctly on screen load
- **Better UX**: User sees their username as the default payer immediately

## Verification Steps
1. ✅ Build successful (31s, 43 tasks)
2. ✅ No compilation errors
3. ⏳ Manual test: Navigate to AddExpense screen → verify payer shows current username
4. ⏳ Manual test: Change payer → create expense → verify it works

## Other Files Verified (All Correct)
- ✅ `LoginViewModel.kt` - Saves user info from login response
- ✅ `RegisterViewModel.kt` - Saves user info from register response
- ✅ `Dtos.kt` - All DTOs updated with Member objects
- ✅ `ApiService.kt` - User search endpoint added
- ✅ `UserRepository.kt` - User search functionality exists
- ✅ `GroupListScreen.kt` - Uses `members.joinToString { it.username }`
- ✅ `GroupDetailScreen.kt` - Uses `members.joinToString { it.username }`
- ✅ `AddGroupViewModel.kt` - Has user search functionality
- ✅ `AddGroupScreen.kt` - Professional user search UI

## Timeline
- **Issue Reported**: User mentioned payer value was missing
- **Root Cause Identified**: Race condition in ViewModel initialization
- **Fix Applied**: Sequential execution in single coroutine scope
- **Build Status**: ✅ Successful
- **Next Step**: Manual testing to confirm fix

## Technical Lesson
**Coroutine Best Practice**: When you have dependencies between async operations (A must complete before B starts), wrap them in a single coroutine scope and make them `suspend` functions, rather than launching separate coroutines in parallel.

```kotlin
// ❌ BAD (race condition)
init {
    launch { loadA() }
    launch { useA() }  // Might run before loadA() completes!
}

// ✅ GOOD (sequential)
init {
    launch {
        loadA()   // Wait for completion
        useA()    // Then use it
    }
}
```
