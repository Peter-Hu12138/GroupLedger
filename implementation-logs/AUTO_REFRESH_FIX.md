# Auto-Refresh Implementation

## Problem
After creating or updating data (e.g., creating a group, adding an expense), the UI did not automatically refresh to show the new data. Users had to manually navigate away and back, or restart the app to see changes.

## Solution
Implemented lifecycle-aware auto-refresh using `DisposableEffect` and `LifecycleEventObserver` to detect when screens resume and trigger data refresh automatically.

## Implementation Details

### 1. GroupListScreen
**File**: `app/src/main/java/cc/jingtianhu/groupledger/features/ledger/list/GroupListScreen.kt`

**Changes**:
- Added `DisposableEffect` that observes lifecycle events
- Triggers `viewModel.refresh()` when screen resumes (ON_RESUME event)
- This refreshes the group list after returning from AddGroupScreen

**ViewModel Changes** (`GroupListViewModel.kt`):
- Renamed private `getGroups()` to public `refresh()` method
- Now callable from the screen to trigger manual refresh

### 2. GroupDetailScreen
**File**: `app/src/main/java/cc/jingtianhu/groupledger/features/ledger/detail/GroupDetailScreen.kt`

**Changes**:
- Added `DisposableEffect` with lifecycle observer
- Triggers `viewModel.refresh()` on screen resume
- Refreshes group details and expense list after returning from AddExpenseScreen
- Already had pull-to-refresh functionality, now also has automatic refresh

**ViewModel**: Already had public `refresh()` method from previous implementation

### 3. ItineraryListScreen
**File**: `app/src/main/java/cc/jingtianhu/groupledger/features/itinerary/list/ItineraryListScreen.kt`

**Changes**:
- Added `DisposableEffect` with lifecycle observer
- Triggers `viewModel.fetchItineraries()` on screen resume
- Refreshes itinerary list after returning from GenerateItineraryScreen

**ViewModel**: Already had public `fetchItineraries()` method

## Code Pattern

The following pattern was applied to all three screens:

```kotlin
val lifecycleOwner = LocalLifecycleOwner.current

// Refresh data when screen becomes visible
DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
            viewModel.refresh() // or fetchData()
        }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
        lifecycleOwner.lifecycle.removeObserver(observer)
    }
}
```

## Required Imports

Added to each screen:
```kotlin
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
```

## User Experience

### Before Fix:
1. User creates a group → navigates back
2. Group list shows old data ❌
3. User must manually pull-to-refresh or restart app

### After Fix:
1. User creates a group → navigates back
2. Group list automatically refreshes ✅
3. New group appears immediately

## Note
Build warnings about `LocalLifecycleOwner` deprecation are expected - the newer API is in `androidx.lifecycle.compose` package but doesn't affect functionality.

## Testing
- Create a new group → verify it appears in list immediately
- Add an expense → verify it appears in group detail immediately
- Generate an itinerary → verify it appears in itinerary list immediately

## Future Improvements
1. Consider migrating to `androidx.lifecycle.compose.LocalLifecycleOwner` to resolve deprecation warnings
2. Add refresh throttling to prevent excessive API calls
3. Implement optimistic UI updates for instant feedback before API confirmation
