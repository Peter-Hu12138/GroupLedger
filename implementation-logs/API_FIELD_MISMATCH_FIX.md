# API Response Field Mismatches - Fixed

**Date**: October 26, 2025

## Issues Found

### 1. Itinerary List - Missing `owner` field
**Error**: `"required value 'owner' missing at $[1]"`

**Root Cause**: The list endpoint (`GET /api/itineraries/`) returns a simplified structure without the `owner`, `owner_username`, and `updated_at` fields, but the DTO required them.

**Fix**: Made these fields nullable in `Itinerary` DTO:
```kotlin
data class Itinerary(
    val id: Int,
    val owner: Int? = null,              // Nullable
    val owner_username: String? = null,  // Nullable
    val title: String,
    val region: String,
    val created_at: String,
    val updated_at: String? = null,      // Nullable
    val items: List<Any>? = null,
    val ai_generated_data: AiGeneratedData?
)
```

### 2. Expense Creation - Missing `payer` and `splits_read` fields
**Error**: `"required value 'payer' missing at $"`

**Root Cause**: The POST response when creating an expense returns:
```json
{
  "id": 7,
  "group": 2,
  "description": "idk",
  "total_amount": "10.00",
  "date": "2025-10-26T12:08:20.882040Z",
  "split_type": "E",
  "receipt_image": null,
  "item_data_json": null
}
```

But the `Expense` DTO expected:
- `payer` (or `payer_id`)
- `payer_username`
- `splits_read`

These fields are only returned in GET responses, not in POST responses.

**Fix**: Made these fields nullable in `Expense` DTO:
```kotlin
data class Expense(
    val id: Int,
    val group: Int,
    val description: String,
    val total_amount: String,
    val payer: Int?,                      // Nullable: Not in POST response
    val payer_username: String?,          // Nullable: Not in POST response
    val date: String,
    val split_type: String,
    val receipt_image: String?,
    val item_data_json: String?,
    val splits_read: List<ExpenseSplitRead>?  // Nullable: Not in POST response
)
```

### 3. UI Display - Null Safety
**Fix**: Updated GroupDetailScreen to handle nullable `payer_username`:
```kotlin
Text(
    "Paid by ${expense.payer_username ?: "Unknown"}",  // Safe navigation with fallback
    style = MaterialTheme.typography.bodySmall
)
```

## Why Different Responses?

### POST /api/expenses/ (Create)
Returns minimal info:
- ✅ id, group, description, total_amount, date, split_type
- ❌ payer, payer_username, splits_read (not included)

### GET /api/groups/{id}/ (Detail)
Returns complete info including:
- ✅ All fields from POST response
- ✅ payer, payer_username, splits_read (populated)

This is a common REST API pattern:
- **POST** returns minimal data to confirm creation
- **GET** returns complete data for display

## Testing

### Itinerary List
- ✅ List view loads without "owner missing" error
- ✅ Detail view still displays all fields when available

### Expense Creation
- ✅ Creating expense succeeds without "payer missing" error
- ✅ After creation, group detail refreshes and shows payer info
- ✅ UI shows "Unknown" if payer_username is null (shouldn't happen in GET responses)

## Files Modified

1. **app/src/main/java/cc/jingtianhu/groupledger/data/api/Dtos.kt**
   - Made `Itinerary` fields nullable: `owner`, `owner_username`, `updated_at`
   - Made `Expense` fields nullable: `payer`, `payer_username`, `splits_read`

2. **app/src/main/java/cc/jingtianhu/groupledger/features/ledger/detail/GroupDetailScreen.kt**
   - Added null safety for `payer_username` display

## Build Status
✅ **BUILD SUCCESSFUL**

APK Location: `app/build/outputs/apk/debug/app-debug.apk`

## Install
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Both issues are now resolved! 🎉
