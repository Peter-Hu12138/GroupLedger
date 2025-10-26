# API Field Name Fix - October 26, 2025

## Problem Identified

The backend API expects **different field names** than what we were sending:

### What We Were Sending (WRONG)
```json
{
  "group": 12,
  "payer": 10,           // ❌ Backend expects "payer_id"
  "description": "lunch",
  "total_amount": "100",
  "date": "2025-10-26",
  "splits": [
    {
      "user_owed": 4,    // ❌ Backend expects "user_owed_id"
      "amount_owed": "20"
    }
  ]
}
```

### Server Error Response
```json
{
  "payer_id": ["This field is required."],
  "splits": [
    {"user_owed_id": ["This field is required."]},
    {"user_owed_id": ["This field is required."]}
  ]
}
```

## Root Cause

In previous fixes, we **renamed** the DTO fields from `payer_id` to `payer` and `user_owed_id` to `user_owed` based on **incorrect API documentation**. The actual backend still uses the old field names.

## Solution Applied

Updated `Dtos.kt` to use `@Json` annotations to serialize with the **correct field names** the backend expects:

```kotlin
data class ExpenseSplitRequest(
    @Json(name = "user_owed_id")  // ✅ Serializes as "user_owed_id"
    val user_owed: Int,
    val amount_owed: String
)

data class ExpenseCreateRequest(
    val group: Int,
    @Json(name = "payer_id")      // ✅ Serializes as "payer_id"
    val payer: Int,
    val description: String,
    val total_amount: String,
    val date: String,
    val splits: List<ExpenseSplitRequest>
)
```

### What We Send Now (CORRECT)
```json
{
  "group": 12,
  "payer_id": 10,         // ✅ Correct field name
  "description": "lunch",
  "total_amount": "100",
  "date": "2025-10-26",
  "splits": [
    {
      "user_owed_id": 4,  // ✅ Correct field name
      "amount_owed": "20"
    }
  ]
}
```

## Why The Confusion Happened

1. **API Documentation Mismatch**: The GitHub Gist documentation showed `payer` and `user_owed` as field names
2. **Backend Reality**: The actual Django backend still expects `payer_id` and `user_owed_id`
3. **Response vs Request**: The **response** DTOs (reading expenses) use different field names than **request** DTOs (creating expenses)

## Response DTOs (No Change Needed)

The **response** from GET requests correctly uses:
- `payer` (Int) - user ID of payer
- `payer_username` (String) - display name
- `splits_read` - array of objects with `user_owed` (Int)

These are correct and don't need changes.

## Files Changed

1. **`app/src/main/java/cc/jingtianhu/groupledger/data/api/Dtos.kt`**
   - Added `@Json(name = "payer_id")` to `ExpenseCreateRequest.payer`
   - Added `@Json(name = "user_owed_id")` to `ExpenseSplitRequest.user_owed`

## Build Status

✅ **APK Built Successfully**: `./gradlew :app:assembleDebug`
- Output: `app/build/outputs/apk/debug/app-debug.apk`

## Next Steps for User

1. **Install the updated APK** on your emulator/device:
   ```bash
   # If using Android Studio - just click Run button
   # Or manually via adb:
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

2. **Test expense creation** again and check logcat

3. **Expected Log Output** (if successful):
   ```
   --> POST http://10.0.2.2:8000/api/expenses/
   {
     "group": 12,
     "payer_id": 10,        // ✅ Correct field name
     "description": "lunch",
     "total_amount": "100",
     "date": "2025-10-26",
     "splits": [
       {
         "user_owed_id": 4,   // ✅ Correct field name
         "amount_owed": "50.00"
       }
     ]
   }
   
   <-- 201 Created         // ✅ Success!
   ```

## Why This Fix Works

- **Moshi's `@Json` annotation** tells the serializer to use a **different field name in JSON** than the Kotlin property name
- The Kotlin code still uses readable names (`payer`, `user_owed`)
- The JSON output uses backend-compatible names (`payer_id`, `user_owed_id`)
- **No changes needed** in ViewModels or UI code

## Lessons Learned

1. **Always test against the real backend** - don't rely solely on documentation
2. **Log HTTP requests** - the OkHttp interceptor saved us by showing the exact JSON
3. **Request vs Response DTOs** - they can have different field names
4. **Use `@Json` annotations** for field name mapping, not derived properties

---

**Status**: ✅ Fix applied, APK ready to test  
**Build Time**: October 26, 2025 14:03 UTC  
**Next Action**: User to install and test
