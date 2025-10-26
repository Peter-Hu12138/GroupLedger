package cc.jingtianhu.groupledger.features.itinerary.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import cc.jingtianhu.groupledger.data.api.FlightInfo
import cc.jingtianhu.groupledger.data.api.GroundingChunk
import cc.jingtianhu.groupledger.data.api.Itinerary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItineraryDetailScreen(
    onNavigateBack: () -> Unit,
    viewModel: ItineraryDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val title = when (val state = uiState) {
                        is ItineraryDetailUiState.Success -> 
                            state.itinerary.ai_generated_data?.itinerary?.tripTitle 
                                ?: state.itinerary.title
                        else -> "Itinerary Details"
                    }
                    Text(title)
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            when (val state = uiState) {
                is ItineraryDetailUiState.Loading -> CircularProgressIndicator()
                is ItineraryDetailUiState.Success -> {
                    ItineraryDetailContent(itinerary = state.itinerary)
                }
                is ItineraryDetailUiState.Error -> {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun ItineraryDetailContent(itinerary: Itinerary) {
    val aiData = itinerary.ai_generated_data
    
    if (aiData == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "This itinerary was created with an older version and doesn't have detailed AI-generated content.",
                modifier = Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        item {
            Text(
                text = aiData.itinerary.tripTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = aiData.itinerary.summary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        aiData.itinerary.flightInfo?.let { flightInfo ->
            item {
                FlightInfoCard(flightInfo = flightInfo)
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        item {
            Text(
                text = "Daily Itinerary",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        items(aiData.itinerary.dailyPlan) { dailyPlan ->
            DailyPlanCard(dailyPlan = dailyPlan)
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (aiData.groundingChunks.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Divider()
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "📚 Information Sources",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            items(aiData.groundingChunks) { chunk ->
                GroundingChunkItem(chunk = chunk)
            }
        }
    }
}

@Composable
fun FlightInfoCard(flightInfo: FlightInfo) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "✈️ Flight Information",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "Departure: ${flightInfo.departure.airline} ${flightInfo.departure.flightNumber}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${flightInfo.departure.departureAirport} → ${flightInfo.departure.arrivalAirport}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "${flightInfo.departure.departureTime} - ${flightInfo.departure.arrivalTime} (${flightInfo.departure.duration})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "Return: ${flightInfo.returnFlight.airline} ${flightInfo.returnFlight.flightNumber}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${flightInfo.returnFlight.departureAirport} → ${flightInfo.returnFlight.arrivalAirport}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "${flightInfo.returnFlight.departureTime} - ${flightInfo.returnFlight.arrivalTime} (${flightInfo.returnFlight.duration})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "💰 ${flightInfo.price}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            
            val uriHandler = LocalUriHandler.current
            Text(
                text = "🔗 View Flights",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { 
                    uriHandler.openUri(flightInfo.bookingLink)
                }
            )
        }
    }
}

@Composable
fun DailyPlanCard(dailyPlan: cc.jingtianhu.groupledger.data.api.DailyPlan) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Day ${dailyPlan.day}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            dailyPlan.activities.forEachIndexed { index, activity ->
                if (index > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
                
                val type = activity["type"] as? String
                if (type == "transport") {
                    TransportActivityItem(activity = activity)
                } else {
                    RegularActivityItem(activity = activity)
                }
            }
        }
    }
}

@Composable
fun RegularActivityItem(activity: Map<String, Any>) {
    Column {
        Row {
            Text(
                text = activity["name"] as? String ?: "Activity",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            val duration = activity["duration"] as? Double
            val price = activity["price"] as? Int
            if (duration != null && price != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "⏱️ ${duration}h",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "💰 \$${price}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(4.dp))
        
        Text(
            text = activity["description"] as? String ?: "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        val bookingLink = activity["bookingLink"] as? String
        if (!bookingLink.isNullOrBlank()) {
            val uriHandler = LocalUriHandler.current
            Text(
                text = "🔗 Book Now",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable {
                    uriHandler.openUri(bookingLink)
                }
            )
        }
    }
}

@Composable
fun TransportActivityItem(activity: Map<String, Any>) {
    val transportType = activity["transportationType"] as? String ?: "transport"
    val icon = when (transportType.lowercase()) {
        "walk" -> "🚶"
        "metro", "subway" -> "🚇"
        "train" -> "🚂"
        "bus" -> "🚌"
        "taxi", "rideshare" -> "🚕"
        "ferry" -> "⛴️"
        "tram", "streetcar" -> "🚊"
        "bicycle", "bike" -> "🚴"
        "car" -> "🚗"
        else -> "🚶"
    }
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = icon,
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${activity["startPoint"] as? String} → ${activity["endPoint"] as? String}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = activity["description"] as? String ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val duration = activity["duration"] as? Double
        val price = activity["price"] as? Int
        if (duration != null && price != null) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "⏱️ ${duration}h",
                    style = MaterialTheme.typography.bodySmall
                )
                if (price > 0) {
                    Text(
                        text = "💰 \$${price}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun GroundingChunkItem(chunk: GroundingChunk) {
    val uriHandler = LocalUriHandler.current
    val icon = when (chunk.type) {
        "maps" -> "📍"
        "web" -> "🌐"
        "search" -> "🔍"
        else -> "🔗"
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { uriHandler.openUri(chunk.uri) }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row {
                Text(
                    text = icon,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = chunk.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            chunk.text?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }
    }
}
