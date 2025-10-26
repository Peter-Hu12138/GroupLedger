package cc.jingtianhu.groupledger.features.ledger.item_assignment

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cc.jingtianhu.groupledger.data.api.ReceiptItem
import cc.jingtianhu.groupledger.features.ledger.add_expense.MemberInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemAssignmentScreen(
    items: List<ReceiptItem>,
    members: List<MemberInfo>,
    onAssignmentsComplete: (Map<ReceiptItem, List<MemberInfo>>) -> Unit,
    onBack: () -> Unit
) {
    // Track which members are assigned to each item
    val assignments = remember { 
        mutableStateMapOf<ReceiptItem, Set<MemberInfo>>().apply {
            items.forEach { put(it, emptySet()) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Assign Items") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    // Convert assignments to Map<ReceiptItem, List<MemberInfo>>
                    val result = assignments.mapValues { it.value.toList() }
                    onAssignmentsComplete(result)
                },
                icon = { Icon(Icons.Default.Check, "Done") },
                text = { Text("Done") }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    "Tap members to assign items",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(items) { item ->
                ItemAssignmentCard(
                    item = item,
                    members = members,
                    selectedMembers = assignments[item] ?: emptySet(),
                    onMemberToggle = { member ->
                        val current = assignments[item] ?: emptySet()
                        assignments[item] = if (member in current) {
                            current - member
                        } else {
                            current + member
                        }
                    }
                )
            }

            // Spacing for FAB
            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

@Composable
private fun ItemAssignmentCard(
    item: ReceiptItem,
    members: List<MemberInfo>,
    selectedMembers: Set<MemberInfo>,
    onMemberToggle: (MemberInfo) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Item header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.item_en,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "$${String.format("%.2f", item.price_in_cad)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (item.currency != "CAD") {
                Text(
                    text = "${String.format("%.2f", item.price)} ${item.currency}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Divider()

            // Member chips
            Text(
                text = "Who ordered this?",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                members.forEach { member ->
                    FilterChip(
                        selected = member in selectedMembers,
                        onClick = { onMemberToggle(member) },
                        label = { Text(member.username) }
                    )
                }
            }

            // Split info
            if (selectedMembers.isNotEmpty()) {
                val splitAmount = item.price_in_cad / selectedMembers.size
                Text(
                    text = "${selectedMembers.size} ${if (selectedMembers.size == 1) "person" else "people"} · $${String.format("%.2f", splitAmount)} each",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}
