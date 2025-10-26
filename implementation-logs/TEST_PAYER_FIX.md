# Quick Test Checklist - Race Condition Fix

## Issue Fixed
✅ **Payer value was missing when creating expenses**

## Root Cause
Race condition: `fetchGroupMembers()` was trying to access `currentUsername` before `loadCurrentUser()` completed.

## Fix Applied
Made initialization sequential instead of parallel in `AddExpenseViewModel`.

---

## Testing Checklist

### Test 1: Verify Payer Shows After Login
1. [ ] Start app
2. [ ] Login with existing user
3. [ ] Navigate to any group
4. [ ] Click "Add Expense"
5. [ ] **VERIFY**: Payer dropdown shows your username (not "Select payer")
6. [ ] **VERIFY**: Your username is pre-selected

### Test 2: Verify Payer Shows After Registration
1. [ ] Logout
2. [ ] Register new user
3. [ ] Navigate to a group (or create one)
4. [ ] Click "Add Expense"
5. [ ] **VERIFY**: Payer dropdown shows your username
6. [ ] **VERIFY**: Your username is pre-selected

### Test 3: Create Expense with Equal Split
1. [ ] In Add Expense screen
2. [ ] Verify your username is shown as payer
3. [ ] Enter description: "Test Expense"
4. [ ] Enter amount: "100.00"
5. [ ] Keep split type as "Equal (E)"
6. [ ] Click Submit
7. [ ] **VERIFY**: Expense created successfully
8. [ ] **VERIFY**: Expense shows in group detail

### Test 4: Create Expense with Manual Split
1. [ ] In Add Expense screen
2. [ ] Verify your username is shown as payer
3. [ ] Enter description: "Manual Test"
4. [ ] Enter amount: "150.00"
5. [ ] Change split type to "Manual (M)"
6. [ ] Enter manual splits that sum to 150
7. [ ] Click Submit
8. [ ] **VERIFY**: Expense created successfully

### Test 5: Change Payer Selection
1. [ ] In Add Expense screen
2. [ ] Click on payer dropdown
3. [ ] **VERIFY**: All group members shown
4. [ ] Select different member
5. [ ] **VERIFY**: Selected member shown in dropdown
6. [ ] Note: You'll get validation error (only you can be payer per API)

---

## Expected Behavior

### ✅ CORRECT (After Fix)
- Payer dropdown immediately shows your username
- Your username is pre-selected as default payer
- No blank/empty payer field
- UI is ready to use immediately

### ❌ WRONG (Before Fix)
- Payer dropdown shows "Select payer" or blank
- No default payer selected
- User has to manually select payer every time
- Inconsistent behavior (sometimes works, sometimes doesn't)

---

## Build Status
✅ **BUILD SUCCESSFUL** (31s, 43 tasks)

---

## Files Modified
- `AddExpenseViewModel.kt` - Fixed race condition in initialization

## Files Verified (No Changes Needed)
- `LoginViewModel.kt` ✅
- `RegisterViewModel.kt` ✅
- `Dtos.kt` ✅
- `ApiService.kt` ✅
- `UserRepository.kt` ✅
- `GroupListScreen.kt` ✅
- `GroupDetailScreen.kt` ✅
- `AddGroupViewModel.kt` ✅
- `AddGroupScreen.kt` ✅

---

## If Issue Persists

### Debug Steps
1. Check Logcat for any exceptions
2. Verify user info is saved in DataStore:
   - Look for "Saved user ID: X" in logs
   - Look for "Saved username: Y" in logs
3. Check if group members are loading correctly
4. Verify API response includes member IDs

### Possible Additional Issues
- Backend not returning member IDs → Check `BillGroupDetail` response
- User not logged in → Verify token is saved
- DataStore not persisting → Check device storage permissions

---

## Success Criteria
✅ Payer shows current username immediately on screen load  
✅ No blank or "Select payer" shown  
✅ Expense creation works with pre-selected payer  
✅ No race condition errors in Logcat

---

**Testing Priority**: HIGH  
**Expected Test Duration**: 5-10 minutes  
**Last Updated**: 2024-10-25
