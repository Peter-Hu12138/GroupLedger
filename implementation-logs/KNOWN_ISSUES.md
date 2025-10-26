# Known Issues and TODOs

## Critical Backend API Gaps

### ⚠️ 1. Missing Member ID Information
**Status:** CRITICAL - BLOCKS AddExpense functionality  
**Problem:** 
- `GET /api/groups/<id>/` returns only `member_names` (list of strings)
- `POST /api/expenses/` requires `payer_id` and `user_owed_id` (integers)
- **No way to map usernames to user IDs!**

**Required Backend Fix:**
Update `GET /api/groups/<id>/` response to include member objects with IDs:
```json
{
  "id": 1,
  "name": "Trip to NYC",
  "members": [
    {"id": 1, "username": "alice"},
    {"id": 2, "username": "bob"},
    {"id": 3, "username": "charlie"}
  ],
  "created_at": "...",
  "expenses": [...]
}
```

**Current Workaround:**
- Only allow the current logged-in user as payer (we store user ID during registration)
- For splits, we cannot reliably map member names to IDs
- This severely limits functionality

### ⚠️ 2. Login Doesn't Return User Info
**Status:** CRITICAL  
**Problem:**
- `POST /api/register/` returns `{"id": 1, "username": "alice"}` ✅
- `POST /api/login/` returns only `{"token": "..."}` ❌
- After login, app doesn't know the current user's ID or username

**Required Backend Fix:**
Update `POST /api/login/` to return user info:
```json
{
  "token": "a73hdbf92b718392bde981...",
  "user": {
    "id": 1,
    "username": "alice"
  }
}
```

**Alternative:** Add `GET /api/auth/me/` endpoint to fetch current user info

**Current Workaround:**
- Store user ID/username during registration
- Users who only log in (never registered in this app instance) won't have their ID stored locally

### ⚠️ 3. No User Search/Lookup Endpoint
**Status:** HIGH PRIORITY  
**Problem:**
- When creating a group, you pass `members: [2, 3]` (user IDs)
- No way to search for users by username to get their IDs
- Cannot add members to a group without manually knowing their user IDs

**Required Backend Fix:**
Add endpoint: `GET /api/users/search/?q=username`
Response:
```json
[
  {"id": 2, "username": "bob"},
  {"id": 3, "username": "charlie"}
]
```

## Critical Issues

### ~~1. Navigation Argument Type Casting~~ ✅ FIXED
**Status:** RESOLVED  
**Location:** All ViewModels receiving navigation arguments  
**Description:** Navigation arguments are passed as Strings but ViewModels were trying to cast them directly to Int, causing `ClassCastException: java.lang.String cannot be cast to java.lang.Number`.  
**Impact:** App crashed when navigating to GroupDetail, Balance, AddExpense, or ItineraryDetail screens.  
**Fix Applied:** Updated all affected ViewModels to use `savedStateHandle.get<String>("paramName").toInt()` instead of direct casting.

### 2. Member ID Mapping in AddExpense (Partially Addressed)
**Location**: `AddExpenseViewModel.kt`
**Problem**: Currently creating dummy user IDs when fetching group members:
```kotlin
val memberList = groupDetail.member_names.mapIndexed { index, name ->
    MemberInfo(index + 1, name)
}
```
**Impact**: When creating expenses, the user IDs won't match actual backend user IDs, causing API errors.

**Solution**: Backend should return member IDs along with names in the `BillGroupDetail` DTO:
```kotlin
data class BillGroupDetail(
    val id: Int,
    val name: String,
    val members: List<MemberWithId>,  // Change this
    val created_at: String,
    val expenses: List<Expense>
)

data class MemberWithId(
    val id: Int,
    val username: String
)
```

### 2. Missing User Search Endpoint
**Location**: `AddGroupScreen.kt`
**Problem**: Users must manually enter user IDs to add members to groups, which is not user-friendly.

**Solution**: 
1. Add a backend endpoint: `GET /api/users/search/?q=username`
2. Create a user search composable with autocomplete
3. Update `AddGroupViewModel` to use the search endpoint

## Medium Priority Issues

### 3. No Refresh After Adding Expense
**Location**: `AddExpenseScreen.kt` → `GroupDetailScreen.kt`
**Problem**: After adding an expense, the GroupDetail screen doesn't automatically refresh.

**Current Workaround**: User can manually pull-to-refresh.

**Better Solution**: 
```kotlin
// In AddExpenseScreen, after success:
viewModel.createExpense {
    // Trigger refresh in parent screen
    onExpenseAdded()
}
```

### 4. Itemized/OCR Receipt Scanning Not Implemented
**Location**: New feature - requires multiple components
**Problem**: The "I" (Itemized) split type is not implemented. This is NOT a third calculation method - it's a data source flag for expenses created from OCR scans.

**Current State**: Only direct expense entry is supported (Manual "M" and Equal "E" splits).

**Clarification**:
- **"E" (Equal)**: Total ÷ N people
- **"M" (Manual)**: User manually enters each person's amount (e.g., Alice owes $10.50, Bob owes $20.10)
- **"I" (Itemized)**: Flag indicating expense was created from OCR scan - the calculation is still "Manual", but the amounts are derived from item assignments instead of direct user input

**Implementation Plan**:
1. **New UI Flow**:
   - Add "Scan Receipt" FAB to `GroupDetailScreen`
   - Open camera/gallery to capture receipt image
   
2. **OCR Integration**:
   - Create `OcrRepository` with `parseReceipt(imageUri)` function
   - Call `POST /api/ocr/parse-receipt/` endpoint
   - Receive back `Receipt` JSON with items list
   
3. **New Screen - AssignItemsScreen.kt**:
   - Display all items from OCR result (item name, price)
   - For each item, allow user to assign to one or multiple members
   - If assigned to multiple members, split the item price equally among them
   - Show running total of how much each member owes
   
4. **Expense Submission**:
   - Calculate final totals for each member based on assigned items
   - Create `ExpenseCreateRequest` with:
     - `split_type: "I"` (the key flag!)
     - `splits: [...]` with manually calculated amounts per person
     - `item_data_json: "..."` (original OCR JSON)
     - `receipt_image: "..."` (image URL from OCR response)
   - Backend receives this as a "Manual" split with itemized metadata

**Required Components**:
- `AssignItemsScreen.kt` + `AssignItemsViewModel.kt`
- `OcrRepository.kt`
- Update `ApiService.kt` with OCR endpoint
- Add camera/gallery permissions to manifest
- Item assignment dialog/UI component

### 5. Expense Date Not Captured
**Location**: `AddExpenseScreen.kt`
**Problem**: The expense `date` field exists in the DTO but is not captured in the UI. Backend likely auto-sets it.

**Enhancement**: Add a date picker to allow backdated expenses.

### 6. Receipt Image Upload Not Implemented
**Location**: Throughout expense flow
**Problem**: `receipt_image` field exists in DTO but no UI to upload images.

**Solution**: 
1. Add image picker
2. Upload to backend
3. Display in expense detail

## Low Priority / Nice to Have

### 7. No Expense Detail Screen
**Problem**: Tapping an expense in GroupDetail doesn't show detailed splits.

**Enhancement**: Create `ExpenseDetailScreen` to show:
- All splits with amounts
- Receipt image
- Edit/delete options

### 8. No Group Edit/Delete
**Problem**: Once created, groups cannot be edited or deleted.

**Enhancement**: Add edit/delete options in GroupDetail screen.

### 9. No Itinerary Item CRUD
**Problem**: Can't manually add/edit/delete itinerary items after generation.

**Enhancement**: Add buttons to modify generated itineraries.

### 10. No Logout Function
**Problem**: No way for users to logout.

**Solution**: Add logout button that:
```kotlin
suspend fun logout() {
    prefsRepository.clearToken()
    // Navigate back to login
}
```

### 11. No Empty State Images
**Problem**: Empty states just show text.

**Enhancement**: Add illustrations for empty states (e.g., Lottie animations).

### 12. No Loading Skeletons
**Problem**: Shows simple CircularProgressIndicator.

**Enhancement**: Add shimmer loading skeletons for better UX.

## Input Validation Issues

### 13. Weak Password Requirements
**Location**: `RegisterScreen.kt`
**Problem**: No password strength requirements.

**Solution**: Add validation for:
- Minimum length
- Contains uppercase, lowercase, numbers
- No common passwords

### 14. No Email Validation
**Problem**: If username is email-based, no validation exists.

**Solution**: Add email regex validation.

### 15. Decimal Input Can Break
**Location**: Multiple amount fields
**Problem**: Users can enter invalid decimals like "12..34" or multiple decimal points.

**Solution**: Use proper input filters or validation regex.

## Performance Concerns

### 16. No Pagination
**Problem**: All lists (groups, expenses, itineraries) load everything at once.

**Impact**: Will be slow with large datasets.

**Solution**: Implement pagination with paging3 library.

### 17. No Image Caching
**Problem**: Receipt images (when implemented) won't be cached.

**Solution**: Use Coil library as mentioned in blueprint.

### 18. Blocking UI on Network Calls
**Problem**: Some operations might block UI thread.

**Verification Needed**: Ensure all suspend functions are called from viewModelScope.

## Security Concerns

### 19. Token Storage
**Issue**: Tokens stored in DataStore Preferences (unencrypted).

**Production Fix**: Use EncryptedSharedPreferences or Keystore for token storage.

### 20. No Certificate Pinning
**Issue**: App doesn't verify server certificates.

**Production Fix**: Implement SSL pinning in OkHttp.

### 21. Cleartext Traffic Enabled
**Location**: `AndroidManifest.xml`
```xml
android:usesCleartextTraffic="true"
```
**Issue**: Allows HTTP connections (needed for localhost development).

**Production Fix**: Remove for production, enforce HTTPS only.

## Testing Gaps

### 22. No Unit Tests
**Issue**: No unit tests exist for ViewModels or Repositories.

### 23. No Instrumentation Tests
**Issue**: No UI tests exist.

### 24. No API Error Handling Tests
**Issue**: Unknown behavior when API returns 400, 401, 500, etc.

## Potential Race Conditions

### 25. Multiple Rapid Clicks
**Location**: All buttons
**Problem**: No debouncing on button clicks.

**Solution**: Add click debouncing or disable buttons while loading.

### 26. Concurrent API Calls
**Problem**: Multiple screens might fetch same data simultaneously.

**Solution**: Implement proper caching with Flow/StateFlow.

## Build Configuration Issues

### 27. Debug Configuration Only
**Problem**: No release build type configuration with ProGuard rules.

**Solution**: Configure release build with:
- ProGuard/R8 rules
- Signing configuration
- Obfuscation

### 28. Missing Version Management
**Problem**: Dependency versions hardcoded in build.gradle.kts.

**Better**: Already uses version catalog (libs.versions.toml) for some, but Hilt and other deps are hardcoded.

## Documentation Gaps

### 29. No API Documentation Reference
**Problem**: No link or documentation for backend API.

**Solution**: Add API documentation or OpenAPI/Swagger link.

### 30. No Architecture Diagram
**Enhancement**: Add architecture diagram showing data flow.

## Recommended Fixes Priority

### High Priority (Fix Now):
1. Member ID mapping (#1)
2. Token security (#19)
3. Input validation (#13, #14, #15)
4. Logout function (#10)

### Medium Priority (Fix Before Beta):
5. User search (#2)
6. Expense refresh (#3)
7. No pagination (#16)
8. Button debouncing (#25)

### Low Priority (Polish):
9. All "Nice to Have" items
10. Empty states and loading skeletons
11. Comprehensive testing

## How to Track These Issues

Consider using GitHub Issues or a project management tool to track these bugs and enhancements. Each issue above should become a separate ticket with:
- Description
- Priority
- Acceptance criteria
- Estimated effort
