package com.example.expensetracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.example.expensetracker.R
import com.example.expensetracker.ui.theme.BackgroundBeige
import com.example.expensetracker.ui.theme.CardBackground
import com.example.expensetracker.ui.theme.PrimaryRed
import com.example.expensetracker.ui.theme.TextGray

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.livedata.observeAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.expensetracker.viewmodel.ExpenseViewModel
import java.text.SimpleDateFormat
import java.util.*

data class NavigationItem(val title: String, val icon: ImageVector)

@Composable
fun HomeScreen(viewModel: ExpenseViewModel = viewModel()) {
    val totalIncome by viewModel.totalIncome.observeAsState(0.0)
    val totalExpense by viewModel.totalExpense.observeAsState(0.0)
    val transactions by viewModel.allTransactions.observeAsState(emptyList())
    val notifications by viewModel.allNotifications.observeAsState(emptyList())
    val userProfile by viewModel.userProfile.observeAsState()
    
    // Track read notifications locally to show only "new" ones in the badge
    var lastReadNotificationCount by remember { mutableIntStateOf(0) }
    val newNotificationsCount = (notifications.size - lastReadNotificationCount).coerceAtLeast(0)
    
    val balance = (totalIncome ?: 0.0) - (totalExpense ?: 0.0)
    var selectedTab by remember { mutableStateOf(0) }
    var currentScreen by remember { mutableStateOf("home") }
    var showAddDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchVisible by remember { mutableStateOf(false) }
    var showNotificationPopup by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AddTransactionDialog(
            selectedTab = selectedTab,
            onDismiss = { showAddDialog = false },
            onSave = { amount, type ->
                viewModel.addTransaction(amount, type)
                showAddDialog = false
            }
        )
    }

    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            title = { Text(stringResource(R.string.clear_all_data)) },
            text = { Text(stringResource(R.string.confirm_clear_data)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllData()
                        showClearDataDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                ) {
                    Text(stringResource(R.string.clear), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Scaffold(
        bottomBar = {
            BottomNavigationBar(
                currentScreen = currentScreen,
                onScreenSelected = { 
                    currentScreen = it
                    isSearchVisible = false 
                    showNotificationPopup = false
                    if (it == "notifications") {
                        lastReadNotificationCount = notifications.size
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BackgroundBeige)
                    .padding(innerPadding)
            ) {
                when (currentScreen) {
                    "home" -> HomeContent(
                        balance = balance,
                        selectedTab = selectedTab,
                        transactions = transactions,
                        notificationsCount = newNotificationsCount,
                        onTabSelected = { selectedTab = it },
                        onAddClick = { showAddDialog = true },
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        isSearchVisible = isSearchVisible,
                        onToggleSearch = { isSearchVisible = !isSearchVisible },
                        onNotificationClick = { 
                            showNotificationPopup = !showNotificationPopup
                            if (showNotificationPopup) {
                                // Don't reset badge immediately if we just want a peek
                                // lastReadNotificationCount = notifications.size 
                            }
                        }
                    )
                    "records" -> RecordsContent(transactions)
                    "notifications" -> {
                        NotificationsContent(notifications)
                        LaunchedEffect(Unit) {
                            lastReadNotificationCount = notifications.size
                        }
                    }
                    "profile" -> ProfileContent(
                        userProfile = userProfile,
                        onUpdateProfile = { name, email -> viewModel.updateProfile(name, email) },
                        onClearDataClick = { showClearDataDialog = true }
                    )
                }
            }

            // Notification Dropdown Popup
            androidx.compose.animation.AnimatedVisibility(
                visible = showNotificationPopup,
                enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut(),
                modifier = Modifier
                    .padding(top = 80.dp, start = 24.dp, end = 24.dp)
                    .align(Alignment.TopStart)
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .padding(bottom = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.recent_activity), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            TextButton(onClick = { 
                                currentScreen = "notifications"
                                showNotificationPopup = false
                            }) {
                                Text(stringResource(R.string.see_all), color = PrimaryRed, fontSize = 12.sp)
                            }
                        }
                        
                        androidx.compose.foundation.lazy.LazyColumn(
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            if (notifications.isEmpty()) {
                                item {
                                    Text(stringResource(R.string.no_notifications), color = Color.Gray, modifier = Modifier.padding(vertical = 16.dp))
                                }
                            } else {
                                items(notifications.take(5).size) { index ->
                                    val notification = notifications[index]
                                    Column {
                                        Text(
                                            text = notification.message,
                                            fontSize = 14.sp,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                        if (index < notifications.take(5).size - 1) {
                                            Divider(color = BackgroundBeige, thickness = 1.dp)
                                        }
                                    }
                                }
                            }
                        }
                        
                        Button(
                            onClick = { 
                                showNotificationPopup = false
                                lastReadNotificationCount = notifications.size
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                        ) {
                            Text(stringResource(R.string.close), color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    balance: Double,
    selectedTab: Int,
    transactions: List<com.example.expensetracker.data.model.Transaction>,
    notificationsCount: Int,
    onTabSelected: (Int) -> Unit,
    onAddClick: () -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    isSearchVisible: Boolean,
    onToggleSearch: () -> Unit,
    onNotificationClick: () -> Unit
) {
    val filteredTransactions = remember(transactions, selectedTab, searchQuery) {
        transactions.filter { transaction ->
            val matchesTab = if (selectedTab == 0) transaction.type == "income" else transaction.type == "expense"
            val matchesSearch = transaction.amount.toString().contains(searchQuery, ignoreCase = true) ||
                    transaction.type.contains(searchQuery, ignoreCase = true)
            matchesTab && matchesSearch
        }
    }

    Column {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSearchVisible) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleSearch) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = PrimaryRed,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    
                    IconButton(onClick = onNotificationClick) {
                        BadgedBox(
                            badge = {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = notificationsCount > 0,
                                    enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(),
                                    exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.scaleOut()
                                ) {
                                    Badge(
                                        containerColor = PrimaryRed,
                                        modifier = Modifier.animateContentSize()
                                    ) {
                                        Text(notificationsCount.toString(), color = Color.White, fontSize = 10.sp)
                                    }
                                }
                            },
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            val scale by animateFloatAsState(
                                targetValue = if (notificationsCount > 0) 1.1f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "bellScale"
                            )
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                tint = PrimaryRed,
                                modifier = Modifier
                                    .size(24.dp)
                                    .graphicsLayer(scaleX = scale, scaleY = scale)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Search amount or type...", fontSize = 12.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .padding(horizontal = 8.dp),
                        shape = RoundedCornerShape(25.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryRed,
                            unfocusedBorderColor = Color.LightGray,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", tint = Color.Gray)
                                }
                            }
                        }
                    )
                }
            } else {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNotificationClick) {
                        BadgedBox(
                            badge = {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = notificationsCount > 0,
                                    enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(),
                                    exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.scaleOut()
                                ) {
                                    Badge(
                                        containerColor = PrimaryRed,
                                        modifier = Modifier.animateContentSize()
                                    ) {
                                        Text(notificationsCount.toString(), color = Color.White, fontSize = 10.sp)
                                    }
                                }
                            }
                        ) {
                            val scale by animateFloatAsState(
                                targetValue = if (notificationsCount > 0) 1.2f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy),
                                label = "bellScaleMain"
                            )
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                tint = PrimaryRed,
                                modifier = Modifier
                                    .size(28.dp)
                                    .graphicsLayer(scaleX = scale, scaleY = scale)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.weight(1f))
                    
                    Text(
                        text = "CLOVERSAVE",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        letterSpacing = 1.sp,
                        color = Color.Black
                    )
                    
                    Spacer(modifier = Modifier.weight(1f))

                    IconButton(onClick = onToggleSearch) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = PrimaryRed,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        // Tab Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.Black),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TabItem(
                title = stringResource(R.string.your_wallet),
                isSelected = selectedTab == 0,
                modifier = Modifier.weight(1f),
                onClick = { onTabSelected(0) }
            )
            TabItem(
                title = stringResource(R.string.expenses),
                isSelected = selectedTab == 1,
                modifier = Modifier.weight(1f),
                onClick = { onTabSelected(1) }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Balance Section
        BalanceCard(
            balance = balance,
            selectedTab = selectedTab,
            onAddClick = onAddClick
        )

        Spacer(modifier = Modifier.height(24.dp))
        
        // White rounded container for content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(topStart = 64.dp, topEnd = 64.dp))
                .background(Color.White)
                .padding(top = 48.dp, start = 24.dp, end = 24.dp)
        ) {
            Column {
                Text(
                    text = if (selectedTab == 0) stringResource(R.string.income_history) else stringResource(R.string.expense_history),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                if (filteredTransactions.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (selectedTab == 0) "No income yet" else "No expenses yet",
                            color = Color.Gray
                        )
                    }
                } else {
                    Column {
                        filteredTransactions.take(5).forEach { transaction ->
                            TransactionItem(transaction)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecordsContent(transactions: List<com.example.expensetracker.data.model.Transaction>) {
    Column(modifier = Modifier.padding(24.dp)) {
        Text(stringResource(R.string.transaction_records), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))
        if (transactions.isEmpty()) {
            Text(stringResource(R.string.no_records_found), color = Color.Gray)
        } else {
            Column {
                transactions.forEach { transaction ->
                    TransactionItem(transaction)
                }
            }
        }
    }
}

@Composable
fun NotificationsContent(notifications: List<com.example.expensetracker.data.model.Notification>) {
    Column(modifier = Modifier.padding(24.dp)) {
        Text(stringResource(R.string.notifications), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))
        if (notifications.isEmpty()) {
            Text(stringResource(R.string.no_notifications), color = Color.Gray)
        } else {
            notifications.forEach { notification ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Text(notification.message, modifier = Modifier.padding(16.dp))
                }
            }
        }
    }
}

@Composable
fun ProfileContent(
    userProfile: com.example.expensetracker.data.model.UserProfile?,
    onUpdateProfile: (String, String) -> Unit,
    onClearDataClick: () -> Unit
) {
    var name by remember { mutableStateOf(userProfile?.name ?: "") }
    var email by remember { mutableStateOf(userProfile?.email ?: "") }

    Column(modifier = Modifier.padding(24.dp)) {
        Text(stringResource(R.string.profile), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(24.dp))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.name)) }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(stringResource(R.string.email)) }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = { onUpdateProfile(name, email) }, colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed), modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.update_profile))
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // Reset App Button
        OutlinedButton(
            onClick = { onClearDataClick() },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryRed),
            border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryRed)
        ) {
            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.clear_all_data))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionButton(title: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier
            .height(90.dp)
            .clip(RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(PrimaryRed.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = PrimaryRed,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
        }
    }
}

@Composable
fun TabItem(title: String, isSelected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(4.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) Color.White else Color.Transparent)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        TextButton(onClick = onClick, contentPadding = PaddingValues(0.dp)) {
            Text(
                text = title,
                color = if (isSelected) PrimaryRed else Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun BottomNavigationBar(currentScreen: String, onScreenSelected: (String) -> Unit) {
    NavigationBar(
        containerColor = Color.White,
        tonalElevation = 8.dp
    ) {
        val items = listOf(
            Triple("home", stringResource(R.string.add_money), Icons.Default.AccountBalanceWallet),
            Triple("records", stringResource(R.string.records), Icons.Default.Edit),
            Triple("notifications", stringResource(R.string.notifications), Icons.Default.Email),
            Triple("profile", stringResource(R.string.profile), Icons.Default.Person)
        )

        items.forEach { (id, title, icon) ->
            NavigationBarItem(
                icon = { Icon(imageVector = icon, contentDescription = title, tint = if (currentScreen == id) PrimaryRed else Color.Gray) },
                label = { Text(text = title, fontSize = 10.sp, color = if (currentScreen == id) PrimaryRed else Color.Black) },
                selected = currentScreen == id,
                onClick = { onScreenSelected(id) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = Color.Transparent
                )
            )
        }
    }
}

@Composable
fun BalanceCard(balance: Double, selectedTab: Int, onAddClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = PrimaryRed)
    ) {
        Column(
            modifier = Modifier.padding(24.dp)
        ) {
            Text(text = stringResource(R.string.total_balance), color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "₱ ${String.format("%.2f", balance)}",
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = onAddClick,
                    colors = ButtonDefaults.buttonColors(containerColor = BackgroundBeige.copy(alpha = 0.8f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(
                        text = if (selectedTab == 0) "+ " + stringResource(R.string.save) else "- " + stringResource(R.string.expenses),
                        color = Color.Black,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun TransactionItem(transaction: com.example.expensetracker.data.model.Transaction) {
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    val date = sdf.format(Date(transaction.timestamp))
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundBeige.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = transaction.type.replaceFirstChar { it.uppercase() },
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Text(text = date, fontSize = 12.sp, color = Color.Gray)
            }
            Text(
                text = "${if (transaction.type == "income") "+" else "-"} ₱${String.format("%.2f", transaction.amount)}",
                fontWeight = FontWeight.Bold,
                color = if (transaction.type == "income") Color(0xFF4CAF50) else Color.Red
            )
        }
    }
}

@Composable
fun AddTransactionDialog(selectedTab: Int, onDismiss: () -> Unit, onSave: (Double, String) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(if (selectedTab == 0) "income" else "expense") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (type == "income") stringResource(R.string.add_income) else stringResource(R.string.add_expense)) },
        text = {
            Column {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { if (it.isEmpty() || it.toDoubleOrNull() != null) amount = it },
                    label = { Text(stringResource(R.string.amount)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = type == "income", onClick = { type = "income" })
                    Text(stringResource(R.string.income))
                    Spacer(modifier = Modifier.width(16.dp))
                    RadioButton(selected = type == "expense", onClick = { type = "expense" })
                    Text(stringResource(R.string.expense))
                }
            }
        },
        confirmButton = {
            Button(onClick = { amount.toDoubleOrNull()?.let { onSave(it, type) } }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
