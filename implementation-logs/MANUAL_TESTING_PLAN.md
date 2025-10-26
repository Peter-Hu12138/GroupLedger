# Manual Testing Plan - Backend API Integration

## Test Environment Setup
- **API Base URL:** http://10.0.2.2:8000 (emulator)
- **Build Status:** ✅ Successful
- **Test Device:** Android Emulator

## Test Scenarios

### 1. User Authentication Flow

#### Test 1.1: New User Registration
**Steps:**
1. Open app → Navigate to Register screen
2. Enter username: `testuser1`, password: `testpass123`
3. Submit registration

**Expected Results:**
- ✅ Registration successful
- ✅ User ID stored in DataStore
- ✅ Username stored in DataStore
- ✅ Token stored in DataStore
- ✅ Navigated to main screen

**Verification:**
- Check DataStore values via logcat or debugging

#### Test 1.2: Existing User Login
**Steps:**
1. Logout (if logged in)
2. Navigate to Login screen
3. Enter username: `testuser1`, password: `testpass123`
4. Submit login

**Expected Results:**
- ✅ Login successful
- ✅ User ID extracted from response and stored
- ✅ Username extracted from response and stored
- ✅ Token stored in DataStore
- ✅ Navigated to main screen

**Verification:**
- Check API response includes `user: {id, username}`
- Verify DataStore contains user ID and username

---

### 2. Group Creation with User Search

#### Test 2.1: Search Users
**Steps:**
1. Navigate to "Add Group" screen
2. Enter group name: `Test Trip`
3. Click on "Search users to add..." field
4. Type: `alice`

**Expected Results:**
- ✅ Search results appear in real-time
- ✅ Shows users matching "alice" (e.g., `alice`, `alice123`)
- ✅ Loading indicator appears during search
- ✅ Results disappear when search field is cleared

**Verification:**
- API call to `GET /api/users/search/?q=alice` made
- Response displayed correctly

#### Test 2.2: Add Members to Group
**Steps:**
1. Search for `alice`
2. Click on `alice` in search results
3. Search for `bob`
4. Click on `bob` in search results

**Expected Results:**
- ✅ `alice` appears as selected chip at top
- ✅ `bob` appears as selected chip at top
- ✅ Selected users removed from search results
- ✅ "Selected Members (2)" counter updates
- ✅ Create Group button enabled

#### Test 2.3: Remove Member from Selection
**Steps:**
1. Click "X" icon on `bob` chip

**Expected Results:**
- ✅ `bob` removed from selected members
- ✅ "Selected Members (1)" counter updates
- ✅ `bob` can be added again from search

#### Test 2.4: Create Group
**Steps:**
1. With `alice` selected as member
2. Click "Create Group"

**Expected Results:**
- ✅ Loading indicator appears
- ✅ Group created successfully
- ✅ Navigated back to group list
- ✅ New group "Test Trip" appears in list
- ✅ Members shown correctly

**Verification:**
- API call to `POST /api/groups/` with `members: [alice's_id]`
- Group appears in list with correct member names

---

### 3. Member ID Display

#### Test 3.1: Group List Display
**Steps:**
1. Navigate to Groups tab
2. View all groups

**Expected Results:**
- ✅ All groups show member usernames
- ✅ No "undefined" or placeholder text
- ✅ Format: "Members: alice, bob, charlie"

#### Test 3.2: Group Detail Display
**Steps:**
1. Click on a group (e.g., "Test Trip")

**Expected Results:**
- ✅ Group details screen opens
- ✅ Members listed with usernames
- ✅ Expenses displayed (if any)

**Verification:**
- API response includes `members: [{id, username}]`
- UI displays usernames correctly

---

### 4. Expense Creation with Real Member IDs

#### Test 4.1: Load Group Members
**Steps:**
1. Navigate to a group detail
2. Click "Add Expense" button

**Expected Results:**
- ✅ Add Expense screen opens
- ✅ Member list loaded (visible in payer dropdown)
- ✅ Current user set as default payer
- ✅ All members available for selection

**Verification:**
- Check ViewModel: `_members.value` contains real user IDs (not 1000+)
- Verify IDs match backend response

#### Test 4.2: Create Equal Split Expense
**Steps:**
1. Enter description: `Dinner`
2. Enter amount: `100.00`
3. Select payer: `alice`
4. Select split type: `Equal (E)`
5. Submit

**Expected Results:**
- ✅ Expense created successfully
- ✅ Navigated back to group detail
- ✅ New expense appears in list
- ✅ Expense shows correct payer

**Verification:**
- API call includes real `payer_id` (not placeholder)
- Backend accepts the request

#### Test 4.3: Create Manual Split Expense
**Steps:**
1. Click "Add Expense"
2. Enter description: `Hotel`
3. Enter amount: `300.00`
4. Select split type: `Manual (M)`
5. Enter split amounts for each member:
   - alice: `150.00`
   - bob: `150.00`
6. Submit

**Expected Results:**
- ✅ Manual split fields appear
- ✅ All members shown with input fields
- ✅ Validation: splits must equal total
- ✅ Expense created successfully

**Verification:**
- API call includes real `user_owed_id` for each split (not placeholder)
- Backend accepts all splits

---

### 5. Balance Calculation

#### Test 5.1: View Balances
**Steps:**
1. Navigate to a group with expenses
2. Click "View Balances" or navigate to Balance screen

**Expected Results:**
- ✅ Balances calculated correctly
- ✅ Shows who owes whom
- ✅ Amounts match expected calculations

**Verification:**
- API uses real member IDs for calculations
- No ID mismatch errors

---

### 6. Edge Cases and Error Handling

#### Test 6.1: Search with No Results
**Steps:**
1. In Add Group screen
2. Search for: `nonexistentuser12345`

**Expected Results:**
- ✅ Empty search results
- ✅ No crash
- ✅ Can continue searching

#### Test 6.2: Create Group with No Members
**Steps:**
1. Enter group name
2. Don't select any members
3. Try to click "Create Group"

**Expected Results:**
- ✅ Button disabled
- ✅ Cannot submit without members

#### Test 6.3: Invalid Expense Amount
**Steps:**
1. In Add Expense screen
2. Enter invalid amount: `abc`
3. Try to submit

**Expected Results:**
- ✅ Validation error
- ✅ Cannot submit invalid data

---

## Regression Testing

### Areas to Verify Still Work
- ✅ Login/Register flows
- ✅ Group list auto-refresh
- ✅ Group detail auto-refresh
- ✅ Itinerary features
- ✅ Bottom navigation
- ✅ Pull-to-refresh

---

## API Verification Checklist

### Login Response Check
```json
// Expected response from POST /api/login/
{
  "token": "...",
  "user": {
    "id": 1,
    "username": "testuser1"
  }
}
```

### Group Detail Response Check
```json
// Expected response from GET /api/groups/<id>/
{
  "id": 1,
  "name": "Test Trip",
  "members": [
    {"id": 1, "username": "alice"},
    {"id": 2, "username": "bob"}
  ],
  "created_at": "...",
  "expenses": [...]
}
```

### User Search Response Check
```json
// Expected response from GET /api/users/search/?q=alice
[
  {"id": 1, "username": "alice"},
  {"id": 3, "username": "alice123"}
]
```

---

## Success Criteria
- ✅ All critical issues resolved
- ✅ No placeholder IDs (1000+) in any API calls
- ✅ User search works smoothly
- ✅ Member IDs match between frontend and backend
- ✅ No crashes during normal workflows
- ✅ All expenses created with real user IDs

---

## Known Non-Critical Issues
- Deprecation warnings (LocalLifecycleOwner, Icons)
- These are cosmetic and don't affect functionality

---

## Testing Status
- [ ] 1.1: New User Registration
- [ ] 1.2: Existing User Login
- [ ] 2.1: Search Users
- [ ] 2.2: Add Members to Group
- [ ] 2.3: Remove Member from Selection
- [ ] 2.4: Create Group
- [ ] 3.1: Group List Display
- [ ] 3.2: Group Detail Display
- [ ] 4.1: Load Group Members
- [ ] 4.2: Create Equal Split Expense
- [ ] 4.3: Create Manual Split Expense
- [ ] 5.1: View Balances
- [ ] 6.1: Search with No Results
- [ ] 6.2: Create Group with No Members
- [ ] 6.3: Invalid Expense Amount

**Last Updated:** 2024-01-XX  
**Tester:** _____________  
**Build Version:** Latest (with backend API updates)
