package cc.jingtianhu.groupledger.features.ledger.add_group

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import cc.jingtianhu.groupledger.data.api.UserSearchResult

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddGroupScreen(
    onGroupAdded: () -> Unit,
    viewModel: AddGroupViewModel = hiltViewModel()
) {
    var groupName by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedMembers by remember { mutableStateOf<List<UserSearchResult>>(emptyList()) }
    
    val uiState by viewModel.uiState.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState) {
        when (val state = uiState) {
            is AddGroupUiState.Success -> onGroupAdded()
            is AddGroupUiState.Error -> snackbarHostState.showSnackbar(state.message)
            else -> {}
        }
    }

    // Trigger search when query changes
    LaunchedEffect(searchQuery) {
        viewModel.searchUsers(searchQuery)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { TopAppBar(title = { Text("Add Group") }) }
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
            ) {
                // Group name input
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text("Group Name") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState !is AddGroupUiState.Loading
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Selected members display
                Text("Selected Members (${selectedMembers.size})")
                Spacer(modifier = Modifier.height(8.dp))
                
                if (selectedMembers.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        selectedMembers.forEach { member ->
                            FilterChip(
                                selected = true,
                                onClick = { 
                                    selectedMembers = selectedMembers.filter { it.id != member.id }
                                },
                                label = { Text(member.username) },
                                trailingIcon = {
                                    Icon(Icons.Default.Close, contentDescription = "Remove")
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // User search input
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search users to add...") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState !is AddGroupUiState.Loading,
                    trailingIcon = {
                        if (isSearching) {
                            CircularProgressIndicator(modifier = Modifier.padding(8.dp))
                        }
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Search results list
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    items(searchResults) { user ->
                        val isSelected = selectedMembers.any { it.id == user.id }
                        
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable(enabled = !isSelected) {
                                    if (!isSelected) {
                                        selectedMembers = selectedMembers + user
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(user.username)
                                if (!isSelected) {
                                    Icon(Icons.Default.Add, contentDescription = "Add member")
                                } else {
                                    Text("✓", modifier = Modifier.padding(4.dp))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Create group button
                Button(
                    onClick = {
                        val memberIds = selectedMembers.map { it.id }
                        viewModel.createGroup(groupName, memberIds)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState !is AddGroupUiState.Loading && 
                             groupName.isNotBlank() && 
                             selectedMembers.isNotEmpty()
                ) {
                    Text("Create Group")
                }
            }

            // Loading overlay
            if (uiState is AddGroupUiState.Loading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}
