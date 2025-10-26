# Itinerary Feature Update - View-Only AI-Generated Itineraries

**Date**: October 26, 2025

## Overview
Updated the itinerary feature to use the new AI-generated itinerary API with Google Gemini integration. The feature is now **view-only** (no edit/delete/append functionality) and displays rich AI-generated travel plans with sources.

## API Documentation
API endpoint documentation: https://gist.github.com/Peter-Hu12138/00214bd59294e2abd29ef3ed2a049ed7

## Changes Made

### 1. Data Models (Dtos.kt)
**Removed**:
- `ItineraryItem` data class
- `ItineraryCreateRequest` data class  
- `ItineraryItemCreateRequest` data class
- Old `item_count` field from Itinerary

**Added**:
- `Coordinates` - Latitude/longitude for locations
- `Activity` - Regular location visit with duration, price, booking link
- `TransportActivity` - Transport between locations (walk, metro, taxi, etc.)
- `DailyPlan` - Container for day's activities
- `FlightInfo` - Flight details for long-distance trips (departure/return)
- `FlightLeg` - Individual flight segment
- `AiItinerary` - Complete AI-generated trip (title, summary, dailyPlan, flightInfo)
- `GroundingChunk` - Source citations (web, maps, search)
- `AiGeneratedData` - Wrapper for AI itinerary + sources
- Updated `GenerateItineraryRequest` with new parameters:
  - `destination` (String)
  - `currentLocation` (Coordinates: lat/lng)
  - `tripLength` (String: "1 day", "3 days", etc.)
  - `budget` (String: amount in CAD)

### 2. API Service (ApiService.kt)
**Removed**:
- `POST /api/itineraries/` - Manual itinerary creation
- `POST /api/itinerary-items/` - Manual item creation

**Kept**:
- `GET /api/itineraries/` - List all itineraries
- `GET /api/itineraries/{id}/` - Get single itinerary
- `POST /api/itineraries/generate/` - Generate AI itinerary (updated parameters)

### 3. Repository (ItineraryRepository.kt)
**Removed**:
- `createItinerary()` method
- `createItineraryItem()` method

**Updated**:
- `generateItinerary()` - Now accepts destination, currentLocation (Coordinates), tripLength, budget

### 4. Generate Itinerary Screen
**File**: `GenerateItineraryViewModel.kt` & `GenerateItineraryScreen.kt`

**New UI Fields**:
- **Destination**: Text input (e.g., "Downtown Toronto", "Tokyo")
- **Current Location**: Two number inputs for latitude and longitude
- **Trip Length**: Text input (e.g., "1 day", "3 days", "one week")
- **Budget**: Text input (amount in CAD, e.g., "200", "500")

**Features**:
- Input validation for all fields
- Loading indicator (AI generation takes 10-30 seconds)
- User-friendly error messages
- Automatic navigation to detail screen on success

### 5. Itinerary Detail Screen
**File**: `ItineraryDetailScreen.kt`

**Complete Rewrite** - Now displays:

#### Header Section
- Trip title (AI-generated)
- Summary description

#### Flight Information (if applicable)
- ✈️ Departure flight: airline, flight number, airports, times, duration
- ✈️ Return flight: same details
- 💰 Total price
- 🔗 Booking link (clickable)

#### Daily Itinerary
For each day:
- **Day X** header
- List of activities and transport:

**Regular Activities**:
- Location name and address
- Description
- ⏱️ Duration (hours)
- 💰 Price (CAD)
- 🔗 Booking link (clickable)

**Transport Activities**:
- Icon based on type (🚶 walk, 🚇 metro, 🚌 bus, 🚕 taxi, etc.)
- Start point → End point
- Duration and price

#### Information Sources
At bottom, shows grounding sources:
- 📍 Google Maps places
- 🌐 Web sources
- 🔍 Google Search snippets
- All clickable to open in browser

**View-Only**: No edit, delete, or add item buttons

### 6. Itinerary List Screen
**No changes required** - Already displays itineraries in list format

## Technical Details

### Activity Type Handling
Daily plan activities are stored as `List<Map<String, Any>>` to support mixed types:
- Regular activities: `{name, description, duration, price, bookingLink, coordinates}`
- Transport activities: `{type: "transport", transportationType, startPoint, endPoint, duration, price, description, startCoordinates, endCoordinates}`

The UI checks `activity["type"]` to render the appropriate composable.

### Transport Type Icons
Supports 9 transportation types:
- 🚶 walk
- 🚇 metro/subway
- 🚂 train
- 🚌 bus
- 🚕 taxi/rideshare
- ⛴️ ferry
- 🚊 tram/streetcar
- 🚴 bicycle/bike
- 🚗 car

### Source Citation Types
Three types of grounding chunks:
1. **Maps** (`type: "maps"`): Google Maps place with place_id
2. **Web** (`type: "web"`): Website URL with title
3. **Search** (`type: "search"`): Google Search snippet with text excerpt

## Build Status
✅ **Build Successful**

Warnings (non-critical):
- `Divider` deprecated → use `HorizontalDivider` (Material3)
- `LocalLifecycleOwner` moved to lifecycle-runtime-compose

APK Location: `app/build/outputs/apk/debug/app-debug.apk`

## Testing Checklist
When testing on device:

### Generate Itinerary
- [ ] Enter destination (e.g., "Downtown Toronto")
- [ ] Enter current location coordinates (e.g., 43.6532, -79.3832)
- [ ] Enter trip length (e.g., "1 day")
- [ ] Enter budget (e.g., "200")
- [ ] Tap "Generate Itinerary"
- [ ] Wait 10-30 seconds (loading indicator should show)
- [ ] Should navigate to detail screen automatically

### View Itinerary Details
- [ ] Trip title and summary display correctly
- [ ] Flight info shows (if long-distance) or hidden (if regional)
- [ ] Daily plans render with proper formatting
- [ ] Activities show name, description, duration, price
- [ ] Transport items show with correct icons
- [ ] Booking links open in browser when tapped
- [ ] Sources section at bottom shows all citations
- [ ] Source links open in browser when tapped
- [ ] No edit/delete buttons present (view-only)

### List View
- [ ] All itineraries show in list
- [ ] Tap itinerary navigates to detail screen
- [ ] FAB opens generate screen

## API Requirements
Backend must return response matching this structure:
```json
{
  "id": 1,
  "owner": 1,
  "owner_username": "john",
  "title": "Perfect Day in Downtown Toronto",
  "region": "Downtown Toronto",
  "created_at": "2025-10-26T10:30:00Z",
  "updated_at": "2025-10-26T10:30:00Z",
  "items": [],
  "ai_generated_data": {
    "itinerary": {
      "tripTitle": "...",
      "summary": "...",
      "flightInfo": null,
      "dailyPlan": [...]
    },
    "groundingChunks": [...]
  }
}
```

## Notes
- The `items` field is kept for backward compatibility but always empty for AI itineraries
- `flightInfo` is null for regional trips (same city or nearby)
- Daily plan activities are a mixed list that must be type-checked at runtime
- All external links (flights, bookings, sources) open in the system browser
- The feature is entirely view-only - no user editing capabilities

## Migration from Old System
If you have old itineraries in the database:
- They will still display in the list
- Detail screen shows fallback message: "This itinerary was created with an older version and doesn't have detailed AI-generated content."
- No errors or crashes occur

## Performance Notes
- **Generation Time**: 10-30 seconds (Gemini API call)
- **Retrieval Time**: <100ms (database query)
- **Storage**: Complete JSON stored in `ai_generated_data` field
- **Network**: Single POST request with 4 parameters

## Related Files Modified
1. `app/src/main/java/cc/jingtianhu/groupledger/data/api/Dtos.kt`
2. `app/src/main/java/cc/jingtianhu/groupledger/data/api/ApiService.kt`
3. `app/src/main/java/cc/jingtianhu/groupledger/data/repository/ItineraryRepository.kt`
4. `app/src/main/java/cc/jingtianhu/groupledger/features/itinerary/generate/GenerateItineraryViewModel.kt`
5. `app/src/main/java/cc/jingtianhu/groupledger/features/itinerary/generate/GenerateItineraryScreen.kt`
6. `app/src/main/java/cc/jingtianhu/groupledger/features/itinerary/detail/ItineraryDetailScreen.kt`

## Next Steps
1. Install APK on device: `adb install -r app/build/outputs/apk/debug/app-debug.apk`
2. Test itinerary generation with real location data
3. Verify AI-generated content displays correctly
4. Test all clickable links (bookings, sources)
5. Confirm view-only behavior (no edit options)
