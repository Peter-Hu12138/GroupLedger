package cc.jingtianhu.groupledger.features.itinerary.generate

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenerateItineraryScreen(
    onNavigateBack: () -> Unit,
    onItineraryGenerated: (Int) -> Unit,
    viewModel: GenerateItineraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val destination by viewModel.destination.collectAsState()
    val latitude by viewModel.latitude.collectAsState()
    val longitude by viewModel.longitude.collectAsState()
    val tripLength by viewModel.tripLength.collectAsState()
    val budget by viewModel.budget.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is GenerateItineraryUiState.Success -> {
                onItineraryGenerated(state.itineraryId)
            }
            is GenerateItineraryUiState.Error -> {
                snackbarHostState.showSnackbar(state.message)
            }
            else -> {}
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Generate Itinerary") },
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
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Let AI generate a personalized itinerary for you!",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "This may take 10-30 seconds. Please be patient.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = destination,
                    onValueChange = { viewModel.setDestination(it) },
                    label = { Text("Destination") },
                    placeholder = { Text("e.g., Downtown Toronto, Tokyo, Paris") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState !is GenerateItineraryUiState.Loading,
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Current Location (Latitude & Longitude)",
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = latitude,
                        onValueChange = { viewModel.setLatitude(it) },
                        label = { Text("Latitude") },
                        placeholder = { Text("43.6532") },
                        modifier = Modifier.weight(1f),
                        enabled = uiState !is GenerateItineraryUiState.Loading,
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = longitude,
                        onValueChange = { viewModel.setLongitude(it) },
                        label = { Text("Longitude") },
                        placeholder = { Text("-79.3832") },
                        modifier = Modifier.weight(1f),
                        enabled = uiState !is GenerateItineraryUiState.Loading,
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = tripLength,
                    onValueChange = { viewModel.setTripLength(it) },
                    label = { Text("Trip Length") },
                    placeholder = { Text("e.g., 1 day, 3 days, one week") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState !is GenerateItineraryUiState.Loading,
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = budget,
                    onValueChange = { viewModel.setBudget(it) },
                    label = { Text("Budget (CAD)") },
                    placeholder = { Text("e.g., 200, 500") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState !is GenerateItineraryUiState.Loading,
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { viewModel.generateItinerary(onItineraryGenerated) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState !is GenerateItineraryUiState.Loading
                ) {
                    Text("Generate Itinerary")
                }

                if (uiState is GenerateItineraryUiState.Loading) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "AI is generating your itinerary with Google Maps and Search integration... This may take up to 30 seconds.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (uiState is GenerateItineraryUiState.Loading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}
