# OCR API Update - Actual Implementation

**Date**: Current Session  
**Status**: API Documentation Received and Guide Updated

---

## API Specification (Confirmed)

### Endpoint
- **URL**: `POST /api/ocr/parse-receipt/`
- **Method**: POST
- **Auth**: Required - `Authorization: Token <token>`
- **Content-Type**: `multipart/form-data`

### Request
| Field | Type | Description |
|-------|------|-------------|
| `image` | File | Receipt image (jpg/png) |

### Response (Success - 200 OK)
```json
{
  "items": [
    {
      "item_en": "Shrimp Gratin",
      "price": 4.58,
      "currency": "JPY",
      "price_in_cad": 0.04
    }
  ]
}
```

### Response (Error - 400/401/500)
```json
{
  "error": "Error message"
}
```

---

## Key Differences from Initial Assumption

### ❌ NOT Returned by Backend:
1. `receipt_image_url` - Backend does NOT store or return image URL
2. `merchant` - Not provided
3. `date` - Not provided
4. `total` - Not provided
5. `quantity` - Not provided

### ✅ Actually Returned:
1. `item_en` (String) - English item name (NOT just `name`)
2. `price` (Double) - Price in original currency (NOT String)
3. `currency` (String) - Currency code (e.g., "JPY", "CAD")
4. `price_in_cad` (Double) - Auto-converted CAD price

---

## Updated Android DTO

```kotlin
package cc.jingtianhu.groupledger.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ReceiptOcrResponse(
    val items: List<ReceiptItem>
)

@JsonClass(generateAdapter = true)
data class ReceiptItem(
    @Json(name = "item_en")
    val itemEn: String,           // English item name
    val price: Double,            // Price in original currency
    val currency: String,         // Currency code
    @Json(name = "price_in_cad")
    val priceInCad: Double        // Converted to CAD
)

@JsonClass(generateAdapter = true)
data class OcrErrorResponse(
    val error: String
)
```

---

## Implementation Changes Made

### 1. Updated DTO Field Names
- `name` → `itemEn` (with `@Json(name = "item_en")`)
- `price: String` → `price: Double`
- Added `currency: String`
- Added `priceInCad: Double` (with `@Json(name = "price_in_cad")`)

### 2. Removed Receipt Image URL Handling
**Original assumption**:
```kotlin
receiptImageUrl = ocrResponse.receipt_image_url  // ❌ Doesn't exist
```

**Updated implementation**:
```kotlin
localImageUri = imageUri  // ✅ Store local URI instead
```

### 3. Updated UI State
**Changed**:
```kotlin
data class ItemsLoaded(
    // ...
    val receiptImageUrl: String?  // ❌ Old
)
```

**To**:
```kotlin
data class ItemsLoaded(
    // ...
    val localImageUri: Uri?  // ✅ New
)
```

### 4. Updated Price Calculations
**Changed**:
```kotlin
val itemPrice = item.price.toDoubleOrNull() ?: 0.0  // ❌ Old
```

**To**:
```kotlin
val itemPrice = item.priceInCad  // ✅ Use CAD-converted price
```

### 5. Updated UI Display
Now shows both original price and CAD conversion:
```kotlin
Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Text("${item.price} ${item.currency}")  // Original
    Text("≈ ${item.priceInCad} CAD")         // Converted
}
```

---

## Image Storage Options

Since backend doesn't return `receipt_image_url`, you have 3 options:

### Option 1: Store Local URI (Current Implementation)
```kotlin
receipt_image = localImageUri?.toString()
```
**Pros**: Simple, no extra infrastructure  
**Cons**: Image lost if user changes device

### Option 2: Upload to Separate Storage
```kotlin
// Upload to Firebase Storage / S3
val imageUrl = firebaseStorage.upload(imageUri)
receipt_image = imageUrl
```
**Pros**: Persistent, shareable  
**Cons**: Requires additional service setup

### Option 3: Request Backend Enhancement
Ask backend team to add image storage:
```kotlin
// Backend stores image and returns URL in OCR response
data class ReceiptOcrResponse(
    val items: List<ReceiptItem>,
    val receipt_image_url: String  // Backend returns this
)
```
**Pros**: Clean architecture, single source of truth  
**Cons**: Requires backend changes

---

## Files Updated in Guide

1. `ITEMIZED_OCR_IMPLEMENTATION_GUIDE.md`
   - Updated API specification section
   - Updated `OcrDtos.kt` with correct fields
   - Updated `AssignItemsViewModel.kt` to use `localImageUri`
   - Updated `AssignItemsScreen.kt` UI to display both prices
   - Updated calculations to use `priceInCad`
   - Added notes about image storage options

---

## Testing Checklist

- [ ] Verify OCR API returns correct JSON structure
- [ ] Test with receipts in different currencies
- [ ] Verify `price_in_cad` conversion is accurate
- [ ] Test local image display in AssignItemsScreen
- [ ] Verify item assignments calculate totals correctly using CAD prices
- [ ] Test expense creation with `split_type = "I"`
- [ ] Verify `item_data_json` is stored correctly

---

## Next Steps

1. ✅ Update implementation guide (DONE)
2. ⏳ Test with actual backend OCR endpoint
3. ⏳ Decide on image storage strategy (local/external/backend)
4. ⏳ Update backend team if image storage is needed
5. ⏳ Implement full OCR flow following updated guide

---

## Questions for Backend Team

1. **Currency Conversion**: How often are exchange rates updated for `price_in_cad`?
2. **Image Storage**: Can you add receipt image storage and return the URL in the response?
3. **Error Handling**: What specific error messages should we expect for different failure cases?
4. **Rate Limiting**: Are there any rate limits on the OCR endpoint?
5. **Supported Formats**: What image formats are supported? (jpg, png, others?)
6. **Max File Size**: What's the maximum image size allowed?

---

## Summary

The OCR API is simpler than initially assumed:
- ✅ Returns item list with prices and currency conversion
- ❌ Does NOT handle image storage/URLs
- ✅ Provides automatic CAD conversion
- ❌ No merchant/date/total extraction

The implementation guide has been fully updated to match the actual API specification.
