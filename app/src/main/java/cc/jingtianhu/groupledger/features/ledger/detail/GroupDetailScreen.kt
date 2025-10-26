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
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import cc.jingtianhu.groupledger.data.api.Balance
import cc.jingtianhu.groupledger.data.api.BillGroupDetail
import cc.jingtianhu.groupledger.data.api.Expense

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailScreen(
    onAddExpenseClick: (Int) -> Unit,
    viewModel: GroupDetailViewModel = hiltViewModel()
) {
    val groupDetailState by viewModel.groupDetailState.collectAsState()
    val balanceState by viewModel.balanceState.collectAsState()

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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            GroupDetailContent(state = groupDetailState)
            BalanceContent(state = balanceState)
        }
    }
}

@Composable
fun GroupDetailContent(state: UiState<BillGroupDetail>) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        when (state) {
            is UiState.Loading -> CircularProgressIndicator()
            is UiState.Success -> {
                LazyColumn {
                    item {
                        Text("Members: ${state.data.member_names.joinToString()}", style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Expenses", style = MaterialTheme.typography.headlineSmall)
                    }
                    items(state.data.expenses) { expense ->
                        ExpenseListItem(expense = expense)
                    }
                }
            }
            is UiState.Error -> Text(state.message)
        }
    }
}

@Composable
fun BalanceContent(state: UiState<List<Balance>>) {
     Box(
        modifier = Modifier.fillMaxWidth().padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        when (state) {
            is UiState.Loading -> {}
            is UiState.Success -> {
                Column {
                    Text("Balances", style = MaterialTheme.typography.headlineSmall)
                     state.data.forEach { balance ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = balance.username)
                            Text(text = "${balance.balance}")
                        }
                    }
                }
            }
            is UiState.Error -> {}
        }
    }
}

@Composable
fun ExpenseListItem(expense: Expense) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(expense.description, style = MaterialTheme.typography.titleMedium)
                Text("Paid by ${expense.payer}", style = MaterialTheme.typography.bodySmall)
            }
            Text("\$${expense.total_amount}", style = MaterialTheme.typography.bodyLarge)
        }
    }
}
