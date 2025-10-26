# Recent Fixes and Improvements Summary

## Session Date: October 25, 2025

### Critical Fixes Applied

#### 1. ✅ Navigation Argument Type Casting Crash (FIXED)
**Problem:** App crashed with `ClassCastException: java.lang.String cannot be cast to java.lang.Number` when navigating to detail screens.

**Root Cause:** Navigation Compose passes route arguments as Strings by default, but ViewModels were trying to cast them directly to Int.

**Files Fixed:**
- `GroupDetailViewModel.kt`
- `BalanceViewModel.kt`
- `AddExpenseViewModel.kt`
- `ItineraryDetailViewModel.kt`

**Solution:** Changed from `savedStateHandle["id"]` to `savedStateHandle.get<String>("id").toInt()`

---

#### 2. ✅ Compile Errors (FIXED)
**Problem:** Build failed with unresolved references to `stateIn` and missing Material icons.

**Files Fixed:**
- `AddExpenseViewModel.kt` - Fixed Flow.stateIn usage with proper imports
- `navigation/MainScreen.kt` - Replaced missing icons (AccountBalance, Map) with available ones (List, Place)

---

#### 3. ✅ User ID Storage and Member ID Mapping (PARTIALLY FIXED)
**Problem:** AddExpense feature couldn't create expenses because:
- Backend returns only `member_names` (strings) in group details
- Expense creation requires `payer_id` and `user_owed_id` (integers)
- No API endpoint to map usernames to user IDs

**Files Modified:**
- `PrefsRepository.kt` - Added storage for user ID and username
- `RegisterViewModel.kt` - Now saves user ID and username during registration
- `AddExpenseViewModel.kt` - Complete rewrite with workaround:
  - Loads current user ID from PrefsRepository
  - Uses real ID for current user when they're in the group
  - Validates that only current user can be payer (API limitation)
  - Uses placeholder IDs for other members (won't work for splits involving others)

**Current Limitations:**
- Equal splits work only if all members have valid IDs (currently only current user)
- Manual splits to other users will fail at backend (they have placeholder IDs)
- Users who only login (never registered in this app) won't have stored user IDs

---

### Critical Backend API Gaps Identified

#### ⚠️ Missing Member ID Information (CRITICAL)
**Issue:** `GET /api/groups/<id>/` returns only `member_names` but expense creation needs member IDs.

**Recommended Backend Fix:**
```json
{
  "id": 1,
  "name": "Trip to NYC",
  "members": [
    {"id": 1, "username": "alice"},
    {"id": 2, "username": "bob"}
  ],
  "created_at": "...",
  "expenses": [...]
}
```

#### ⚠️ Login Doesn't Return User Info (CRITICAL)
**Issue:** `POST /api/login/` returns only token, not user ID/username.

**Recommended Backend Fix:**
```json
{
  "token": "...",
  "user": {
    "id": 1,
    "username": "alice"
  }
}
```

**Alternative:** Add `GET /api/auth/me/` endpoint

#### ⚠️ No User Search Endpoint (HIGH PRIORITY)
**Issue:** No way to search users by username to get their IDs when creating groups.

**Recommended Backend Fix:**
Add `GET /api/users/search/?q=username` endpoint

---

### UI/UX Improvements Made

1. **GroupDetailScreen**
   - Added "View Balances" button
   - Improved expense list display with proper formatting
   - Added pull-to-refresh functionality
   - Shows payer, amount, description, and split type for each expense

2. **AddExpenseScreen**
   - Full implementation with description, amount, payer selection, split type selector
   - Equal split calculator with proper decimal formatting
   - Manual split editor
   - Input validation with user-friendly error messages
   - Success handling with navigation callback

3. **Navigation**
   - Added bottom navigation with Ledger and Itinerary tabs
   - Updated MainScreen to host bottom navigation
   - Proper navigation wiring for all new screens

---

### Files Created/Modified

**Created:**
- `features/ledger/balance/BalanceViewModel.kt`
- `features/ledger/balance/BalanceScreen.kt`
- `features/itinerary/list/ItineraryListViewModel.kt`
- `features/itinerary/list/ItineraryListScreen.kt`
- `features/itinerary/detail/ItineraryDetailViewModel.kt`
- `features/itinerary/detail/ItineraryDetailScreen.kt`
- `features/itinerary/generate/GenerateItineraryViewModel.kt`
- `features/itinerary/generate/GenerateItineraryScreen.kt`
- `navigation/MainScreen.kt`
- `IMPLEMENTATION_SUMMARY.md`
- `KNOWN_ISSUES.md`
- `README.md`

**Modified:**
- `data/api/AuthInterceptor.kt` - Exclude auth endpoints from token injection
- `data/repository/PrefsRepository.kt` - Added user ID/username storage
- `data/repository/ItineraryRepository.kt` - Added itinerary methods
- `features/auth/RegisterViewModel.kt` - Save user info on registration
- `features/ledger/add_expense/AddExpenseViewModel.kt` - Complete rewrite
- `features/ledger/add_expense/AddExpenseScreen.kt` - Full UI implementation
- `features/ledger/detail/GroupDetailViewModel.kt` - Fixed navigation args
- `features/ledger/detail/GroupDetailScreen.kt` - UI improvements
- `features/ledger/balance/BalanceViewModel.kt` - Fixed navigation args
- `features/itinerary/detail/ItineraryDetailViewModel.kt` - Fixed navigation args
- `navigation/AppNavHost.kt` - Added new routes
- `navigation/MainScreen.kt` - Bottom navigation host
- `MainActivity.kt` - Updated to use MainScreen

---

### Next Steps (Priority Order)

1. **HIGH**: Request backend team to fix the 3 critical API gaps documented above
2. **HIGH**: Test expense creation with real backend once API is fixed
3. **MEDIUM**: Add expense detail screen (view full split breakdown)
4. **MEDIUM**: Implement group edit/delete functionality
5. **MEDIUM**: Add itinerary item CRUD operations
6. **MEDIUM**: Implement expense date picker
7. **LOW**: Add receipt image upload with OCR
8. **LOW**: Add expense filters and search
9. **LOW**: Implement settlement suggestions
10. **LOW**: Add expense categories

---

### Testing Recommendations

1. **Register a new user** - Verify user ID and username are saved
2. **Create a group** - Check member display
3. **Navigate to GroupDetail** - Verify no crashes
4. **Try to add an expense** - Should work if you're in the group and you're the payer
5. **Test equal splits** - Verify calculations are correct
6. **Try manual splits** - Verify validation works
7. **View balances** - Check balance calculations
8. **Test all navigation flows** - Verify no crashes

---

### Known Limitations

1. **AddExpense only works if:**
   - User registered in this app instance (not just logged in)
   - User is a member of the group
   - User is the payer (cannot select other members as payer)
   - For equal splits, all members need valid IDs (currently only current user has one)

2. **Login users won't have user ID stored** - They need to re-register or backend needs to return user info on login

3. **Cannot create expenses for other payers** - API limitation until backend provides member IDs

---

### Build Status
✅ Compiles successfully (after fixes)
⚠️ Runtime functionality limited by backend API gaps
