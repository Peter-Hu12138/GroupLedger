package cc.jingtianhu.groupledger.features.ledger.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import cc.jingtianhu.groupledger.data.api.BillGroupDetail
import cc.jingtianhu.groupledger.data.api.Expense
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailScreen(
    onAddExpenseClick: (Int) -> Unit,
    onViewBalancesClick: (Int) -> Unit,
    shouldRefresh: StateFlow<Boolean>? = null,
    viewModel: GroupDetailViewModel = hiltViewModel()
) {
    val groupDetailState by viewModel.groupDetailState.collectAsState()
    val scope = rememberCoroutineScope()
    var isRefreshing by remember { mutableStateOf(false) }
    
    // Refresh when returning from AddExpense
    shouldRefresh?.let { refreshFlow ->
        val refreshFlag by refreshFlow.collectAsState()
        LaunchedEffect(refreshFlag) {
            if (refreshFlag) {
                viewModel.refresh()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = {
                val title = when (val state = groupDetailState) {
                    is UiState.Success -> state.data.name
                    else -> "Group Details"
                }
                Text(title)
            })
        },
        floatingActionButton = {
             when (val state = groupDetailState) {
                is UiState.Success -> {
                    FloatingActionButton(onClick = { onAddExpenseClick(state.data.id) }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Expense")
                    }
                }
                else -> {}
            }
        }
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                scope.launch {
                    isRefreshing = true
                    viewModel.refresh()
                    isRefreshing = false
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Add View Balances button
                when (val state = groupDetailState) {
                    is UiState.Success -> {
                        Button(
                            onClick = { onViewBalancesClick(state.data.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text("View Balances")
                        }
                    }
                    else -> {}
                }
                GroupDetailContent(state = groupDetailState)
            }
        }
    }
}

@Composable
fun GroupDetailContent(state: UiState<BillGroupDetail>) {
    when (state) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        is UiState.Success -> {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            "Members: ${state.data.members.joinToString { it.username }}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Expenses", style = MaterialTheme.typography.headlineSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
                if (state.data.expenses.isEmpty()) {
                    item {
                        Text(
                            "No expenses yet.",
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(state.data.expenses) { expense ->
                        ExpenseListItem(expense = expense)
                    }
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(state.message, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
fun ExpenseListItem(expense: Expense) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(expense.description, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Paid by ${expense.payer_username ?: "Unknown"}",  // FIXED: Nullable field
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Split: ${expense.split_type}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text("\$${expense.total_amount}", style = MaterialTheme.typography.headlineSmall)
        }
    }
}
