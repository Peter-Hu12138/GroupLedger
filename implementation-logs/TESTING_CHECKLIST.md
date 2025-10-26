# Manual Testing Checklist

**Date**: October 26, 2025  
**Purpose**: Verify all bug fixes and API contract changes work correctly end-to-end

## Prerequisites

### Backend Status
- ✅ Backend API is running at `http://10.0.2.2:8000` (Android emulator localhost)
- ✅ Backend provides complete API responses:
  - Login returns `{token, user: {id, username}}`
  - Groups return `members: [{id, username}]`
  - User search endpoint available: `GET /api/users/search/?q=query`
  - Expense creation accepts: `payer: Int, date: String, splits: [{user_owed: Int, amount_owed: String}]`
  - Expense response returns: `payer: Int, payer_username: String, splits_read: [{user_owed, user_owed_username, amount_owed}]`

### App Build
```bash
./gradlew assembleDebug
# Result: BUILD SUCCESSFUL in 28s
```

---

## Test Scenario 1: Authentication Flow

### 1.1 User Registration
- [x] Open app → Register screen
- [x] Enter username: `testuser1`
- [x] Enter password: `password123`
- [x] Tap "Register"
- [x] **Expected**: Successfully registers and navigates to main screen
- [x] **Verify**: DataStore saved token, user ID, username
- [x] **Check logs**: Look for successful API response

### 1.2 User Login
- [ ] Logout (if logout button exists) or clear app data
- [ ] Open app → Login screen
- [ ] Enter username: `testuser1`
- [ ] Enter password: `password123`
- [ ] Tap "Login"
- [ ] **Expected**: Successfully logs in and navigates to main screen
- [ ] **Verify**: Response includes `user: {id: X, username: "testuser1"}`
- [ ] **Check**: User ID and username saved to DataStore

---

## Test Scenario 2: Group Creation with User Search

### 2.1 Create Group with Search
- [ ] Navigate to "Groups" tab
- [ ] Tap "Add Group" FAB
- [ ] Enter group name: `Weekend Trip`
- [ ] **User Search Test**:
  - [ ] Type `test` in search field
  - [ ] **Expected**: Dropdown shows matching users
  - [ ] **Verify**: Each result shows `username (ID: X)`
  - [ ] Select a user from dropdown
  - [ ] **Expected**: User added to "Selected Members" list
  - [ ] **Verify**: Shows user's username and ID
- [ ] Tap "Create Group"
- [ ] **Expected**: Group created successfully
- [ ] **Verify**: Navigates back to group list

### 2.2 View Group List with Member Display
- [ ] On Groups tab, view the created group
- [ ] **Expected**: Shows group name and member usernames (e.g., "testuser1, testuser2")
- [ ] **Verify**: Uses `Member` objects with proper IDs (not "member_X")
- [ ] Tap on the group to open details

### 2.3 Auto-Refresh Test
- [ ] From group detail, navigate back to group list
- [ ] **Expected**: Group list refreshes automatically when screen resumes
- [ ] **Verify**: `DisposableEffect` triggers refresh on `ON_RESUME`

---

## Test Scenario 3: Expense Creation (Critical Fix)

### 3.1 Add Expense - Current User as Payer
- [ ] Open a group with multiple members
- [ ] Tap "Add Expense" FAB
- [ ] Enter description: `Dinner`
- [ ] Enter total amount: `100.00`
- [ ] **Payer Selection**:
  - [ ] Open "Paid by" dropdown
  - [ ] **Expected**: Shows all group members (not restricted to current user)
  - [ ] Select current user as payer
- [ ] **Split Type**: Select "Equal"
- [ ] **Expected**: Shows calculated splits for all members
- [ ] Tap "Submit"
- [ ] **Expected**: 
  - Success message appears
  - Navigates back to group detail
  - Group detail auto-refreshes (expense appears immediately)

### 3.2 Add Expense - Other Member as Payer (Critical Test)
- [ ] Tap "Add Expense" FAB again
- [ ] Enter description: `Groceries`
- [ ] Enter total amount: `50.00`
- [ ] **Payer Selection**:
  - [ ] Select a DIFFERENT member (not current user) as payer
  - [ ] **Expected**: No error! (artificial restriction removed)
- [ ] **Split Type**: Select "Manual"
- [ ] Manually enter split amounts for each member
- [ ] Tap "Submit"
- [ ] **Expected**: 
  - Expense created successfully
  - No "only you can be payer" error
  - API validates group membership (backend responsibility)

### 3.3 Verify Expense Display
- [ ] View group detail screen
- [ ] **For each expense, verify**:
  - [ ] Shows correct description
  - [ ] Shows correct amount
  - [ ] Shows `payer_username` (e.g., "testuser1") - NOT null or "Unknown"
  - [ ] Shows correct date
- [ ] **Check console/logs**:
  - [ ] No deserialization errors
  - [ ] No "required value 'payer' missing" errors
  - [ ] Response correctly parsed with `payer: Int, payer_username: String`

### 3.4 Race Condition Test
- [ ] Create a NEW group with members
- [ ] Immediately tap "Add Expense" FAB (fast navigation)
- [ ] **Payer Dropdown**:
  - [ ] **Expected**: Shows actual member usernames (not empty)
  - [ ] **Expected**: Payer value appears after "$" symbol
  - [ ] **Verify**: No race condition - members loaded before payer selection

---

## Test Scenario 4: API Request/Response Validation

### 4.1 Expense Creation Request (Check with Network Inspector)
```json
POST /api/groups/{id}/expenses/
{
  "description": "Test Expense",
  "total_amount": "100.00",
  "split_type": "E",
  "payer": 1,              // ✅ Field name "payer" (not "payer_id")
  "date": "2025-10-26",    // ✅ Date auto-generated
  "splits": [
    {
      "user_owed": 1,      // ✅ Field name "user_owed" (not "user_owed_id")
      "amount_owed": "50.00"
    }
  ]
}
```

### 4.2 Expense Response (Check in Logs)
```json
{
  "id": 1,
  "description": "Test Expense",
  "total_amount": "100.00",
  "payer": 1,                    // ✅ Int (user ID)
  "payer_username": "testuser1", // ✅ String for display
  "date": "2025-10-26",          // ✅ Required field
  "splits_read": [               // ✅ Array of objects (not strings)
    {
      "user_owed": 1,
      "user_owed_username": "testuser1",
      "amount_owed": "50.00"
    }
  ]
}
```

---

## Test Scenario 5: Edge Cases

### 5.1 Empty States
- [ ] View group list when no groups exist
- [ ] **Expected**: Shows "No groups found" message
- [ ] Create group, then view group detail with no expenses
- [ ] **Expected**: Shows empty state message

### 5.2 Error Handling
- [ ] Try to create expense with invalid amount (e.g., "abc")
- [ ] **Expected**: Shows validation error
- [ ] Try to create expense with manual splits that don't sum to total
- [ ] **Expected**: Shows error message
- [ ] Try operations without internet
- [ ] **Expected**: Shows appropriate error messages

### 5.3 Pull-to-Refresh
- [ ] On group list, pull down to refresh
- [ ] **Expected**: Shows loading indicator, refreshes data
- [ ] On group detail, pull down to refresh
- [ ] **Expected**: Shows loading indicator, refreshes expenses

---

## Test Scenario 6: Navigation & Auto-Refresh

### 6.1 Group List Auto-Refresh
- [ ] View group list
- [ ] Navigate to another tab, then back to Groups
- [ ] **Expected**: Group list auto-refreshes on resume

### 6.2 Group Detail Auto-Refresh (Issue #3 Fix)
- [ ] Open a group detail
- [ ] Tap "Add Expense"
- [ ] Create an expense
- [ ] **Expected**: Returns to group detail
- [ ] **Expected**: Group detail auto-refreshes (new expense visible immediately)
- [ ] **Verify**: No need to manually refresh

---

## Known Issues to Monitor

### Fixed Issues (Should Work Now)
- ✅ **API Contract Mismatches**: All field names corrected
- ✅ **Race Condition**: Sequential initialization prevents missing payer value
- ✅ **Payer Restriction**: Any member can be payer (not just current user)
- ✅ **Auto-Refresh**: Group detail refreshes after adding expense
- ✅ **Member Display**: Shows actual usernames from Member objects

### Remaining Issues (Document if Found)
- ⚠️ **OCR/Itemized Scanning**: Not implemented (Issue #4)
- ⚠️ **Expense Date Picker**: Not implemented (uses current date)
- ⚠️ **Receipt Image Upload**: Not implemented
- ⚠️ **Logout Function**: Not implemented

---

## Testing Tools

### Check Logs (via Android Studio Logcat)
```bash
# Filter by app package
adb logcat | grep "cc.jingtianhu.groupledger"

# Or in Android Studio:
# View → Tool Windows → Logcat
# Filter: "package:cc.jingtianhu.groupledger"
```

### Network Inspection (via Android Studio)
1. Open Android Studio
2. View → Tool Windows → App Inspection
3. Select "Network Inspector"
4. Perform actions in app
5. View request/response details

### Check DataStore Values
```bash
# Connect to device/emulator
adb shell

# Navigate to app data
cd /data/data/cc.jingtianhu.groupledger/files/datastore

# List files
ls -la

# Copy to PC for inspection (if needed)
adb pull /data/data/cc.jingtianhu.groupledger/files/datastore/preferences.pb
```

---

## Expected Results Summary

✅ **Authentication**:
- Login/Register saves user ID and username
- Token stored in DataStore

✅ **Group Management**:
- User search returns real users
- Groups created with real member IDs
- Member display shows usernames (not "member_X")

✅ **Expense Creation**:
- Any group member can be payer (restriction removed)
- Request uses correct field names: `payer`, `user_owed`, `date`
- No race condition (payer value always present)
- Response correctly parsed: `payer` (Int), `payer_username` (String)

✅ **Auto-Refresh**:
- Group list refreshes on resume
- Group detail refreshes after adding expense (Issue #3 fixed)

✅ **Error Handling**:
- No deserialization errors
- No "required value 'payer' missing" errors
- Appropriate error messages for validation failures

---

## Reporting Issues

If you encounter any issues during testing, please document:

1. **What you did** (exact steps)
2. **What you expected** (based on this checklist)
3. **What actually happened** (error messages, wrong behavior)
4. **Logs** (from Logcat or Network Inspector)
5. **Screenshots** (if UI issue)

Use this format:
```
## Issue: [Brief Description]
**Test Scenario**: [e.g., Test Scenario 3.2]
**Steps**: 
1. ...
2. ...
**Expected**: ...
**Actual**: ...
**Logs**: ...
```

---

## Next Steps After Testing

Based on test results:

1. ✅ **All tests pass**: Update KNOWN_ISSUES.md to mark resolved issues
2. ⚠️ **Some tests fail**: Fix identified issues
3. 🆕 **New issues found**: Document in KNOWN_ISSUES.md
4. 📋 **Ready for next phase**: Consider implementing Issue #4 (OCR) or other features

---

**Last Updated**: October 26, 2025  
**Related Documentation**:
- `API_CONTRACT_FIX_COMPLETE.md` - Complete technical details of API fixes
- `RACE_CONDITION_FIX.md` - Details of race condition fix
- `BACKEND_API_UPDATE_SUMMARY.md` - Backend API changes
- `KNOWN_ISSUES.md` - All known issues and their status
