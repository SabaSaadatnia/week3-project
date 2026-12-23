package com.mse.expensesplit.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.mse.expensesplit.data.Expense
import com.mse.expensesplit.data.Group
import com.mse.expensesplit.data.GroupStore
import com.mse.expensesplit.data.Member
import com.mse.expensesplit.data.SettlementCalculator
import com.mse.expensesplit.ui.components.NumberInput
import com.mse.expensesplit.ui.components.PrimaryButton
import com.mse.expensesplit.ui.components.SecondaryButton
import com.mse.expensesplit.ui.components.SelectInput
import com.mse.expensesplit.ui.components.TextInput
import com.mse.expensesplit.ui.theme.Dimens
import java.text.NumberFormat
import java.util.Locale

/**
 * One open group: add members, record an expense, then show the receipt
 * with the settlement from [SettlementCalculator.calculateTransfers].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupScreen(
    groupId: String,
    onBack: () -> Unit = {}
) {
    val group = GroupStore.groupById(groupId)

    if (group == null) {
        Scaffold(
            topBar = {
                TopAppBar(title = { Text("Group") })
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Group not found", style = MaterialTheme.typography.bodyLarge)
            }
        }
        return
    }

    var showForm by rememberSaveable(groupId) { mutableStateOf(group.expenses.isEmpty()) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(if (showForm) "Add expense" else "Receipt") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (showForm) {
            AddExpenseForm(
                group = group,
                contentPadding = padding,
                onSaved = { showForm = false }
            )
        } else {
            ReceiptContent(
                group = group,
                contentPadding = padding,
                onAddExpense = { showForm = true }
            )
        }
    }
}

@Composable
private fun AddExpenseForm(
    group: Group,
    contentPadding: PaddingValues,
    onSaved: () -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }
    var payerId by rememberSaveable { mutableStateOf<String?>(null) }
    var participantIds by rememberSaveable { mutableStateOf(listOf<String>()) }
    var memberName by rememberSaveable { mutableStateOf("") }
    var memberNameError by rememberSaveable { mutableStateOf<String?>(null) }
    var formSubmitted by rememberSaveable { mutableStateOf(false) }

    val members = group.members
    val memberIds = members.map { it.id }.toSet()
    val selectedPayer = members.firstOrNull { it.id == payerId }
    val selectedParticipants = participantIds.filter { it in memberIds }

    val titleError = if (formSubmitted && title.isBlank()) "Enter an expense title." else null
    val amountError = if (formSubmitted && parsePositiveAmount(amountText) == null) {
        "Enter a whole amount greater than zero."
    } else {
        null
    }
    val payerError = if (formSubmitted && (payerId == null || payerId !in memberIds)) {
        "Select who paid."
    } else {
        null
    }
    val participantsError = if (formSubmitted && selectedParticipants.isEmpty()) {
        "Select at least one participant."
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = Dimens.ScreenPadding,
                end = Dimens.ScreenPadding,
                top = Dimens.spacingSm,
                bottom = Dimens.spacingMd
            ),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
        ) {
            item {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            item {
                ErrorField(error = titleError) {
                    TextInput(
                        label = "Expense title",
                        value = title,
                        onValueChange = { title = it }
                    )
                }
            }
            item {
                ErrorField(error = amountError) {
                    NumberInput(
                        label = "Amount (tomans)",
                        value = amountText,
                        onValueChange = { amountText = it }
                    )
                }
            }
            item {
                ErrorField(error = payerError) {
                    SelectInput(
                        label = "Payer",
                        options = members.map { it.name },
                        selectedOption = selectedPayer?.name,
                        onOptionSelected = { name ->
                            payerId = members.firstOrNull { it.name == name }?.id
                        }
                    )
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)) {
                    Text(
                        text = "Split among",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Split equally among selected members.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    members.forEach { member ->
                        MemberCheckRow(
                            member = member,
                            checked = member.id in selectedParticipants,
                            onToggle = {
                                participantIds = if (member.id in participantIds) {
                                    participantIds - member.id
                                } else {
                                    participantIds + member.id
                                }
                            }
                        )
                    }
                    if (participantsError != null) {
                        Text(
                            text = participantsError,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ErrorField(
                            error = memberNameError,
                            showCaption = false,
                            modifier = Modifier.weight(1f)
                        ) {
                            TextInput(
                                label = "Member name",
                                value = memberName,
                                onValueChange = {
                                    memberName = it
                                    if (memberNameError != null && it.isNotBlank()) {
                                        memberNameError = null
                                    }
                                }
                            )
                        }
                        SecondaryButton(
                            text = "Add member",
                            onClick = {
                                if (memberName.isBlank()) {
                                    memberNameError = "Enter a name to add a member."
                                } else {
                                    GroupStore.addMember(group.id, memberName.trim())
                                    memberName = ""
                                    memberNameError = null
                                }
                            }
                        )
                    }
                    if (memberNameError != null) {
                        Text(
                            text = memberNameError!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
        PrimaryButton(
            text = "Save expense",
            onClick = {
                formSubmitted = true
                val amount = parsePositiveAmount(amountText)
                val paidBy = payerId?.takeIf { it in memberIds }
                val participants = participantIds.filter { it in memberIds }
                if (title.isBlank() || amount == null || paidBy == null || participants.isEmpty()) {
                    return@PrimaryButton
                }
                GroupStore.addExpense(
                    groupId = group.id,
                    expense = Expense(
                        title = title.trim(),
                        amount = amount,
                        paidById = paidBy,
                        participantIds = participants
                    )
                )
                title = ""
                amountText = ""
                payerId = null
                participantIds = emptyList()
                formSubmitted = false
                onSaved()
            },
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    start = Dimens.ScreenPadding,
                    end = Dimens.ScreenPadding,
                    bottom = Dimens.spacingMd
                )
        )
    }
}

@Composable
private fun ReceiptContent(
    group: Group,
    contentPadding: PaddingValues,
    onAddExpense: () -> Unit
) {
    val membersById = group.members.associateBy { it.id }
    val transfers = SettlementCalculator.calculateTransfers(group.members, group.expenses)
    val total = group.expenses.sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = Dimens.ScreenPadding,
                end = Dimens.ScreenPadding,
                top = Dimens.spacingSm,
                bottom = Dimens.spacingMd
            ),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingSm)
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Dimens.CornerRadius),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(
                        modifier = Modifier.padding(Dimens.spacingMd),
                        verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
                    ) {
                        Text(
                            text = group.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Total spent",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${formatTomans(total)} tomans",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            item {
                Text(
                    text = "Expenses",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = Dimens.spacingSm)
                )
            }
            if (group.expenses.isEmpty()) {
                item {
                    Text(
                        text = "No expenses in this group yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(group.expenses, key = { it.id }) { expense ->
                    val payerName = membersById[expense.paidById]?.name ?: "Unknown"
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Dimens.CornerRadius),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Dimens.RowHeight)
                                .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = expense.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Paid by $payerName · ${expense.participantIds.size} participants",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${formatTomans(expense.amount)} tomans",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }
            item {
                Column(
                    modifier = Modifier.padding(top = Dimens.spacingSm),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
                ) {
                    Text(
                        text = "Who pays whom",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Payments that settle all balances.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (transfers.isEmpty()) {
                item {
                    Text(
                        text = if (group.expenses.isEmpty()) {
                            "No payments needed."
                        } else {
                            "No payments needed. Everyone is settled."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(transfers) { transfer ->
                    val fromName = membersById[transfer.fromId]?.name ?: "Unknown"
                    val toName = membersById[transfer.toId]?.name ?: "Unknown"
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Dimens.CornerRadius),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Dimens.spacingMd, vertical = Dimens.spacingSm),
                            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$fromName pays $toName",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${formatTomans(transfer.amount)} tomans",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }
        }
        PrimaryButton(
            text = "Add expense",
            onClick = onAddExpense,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    start = Dimens.ScreenPadding,
                    end = Dimens.ScreenPadding,
                    bottom = Dimens.spacingMd
                )
        )
    }
}

/**
 * Locked inputs have no error parameter. Draw the theme error color as a
 * caption and, when invalid, an outline around the field using [Dimens.CornerRadius].
 */
@Composable
private fun ErrorField(
    error: String?,
    modifier: Modifier = Modifier,
    showCaption: Boolean = true,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(Dimens.CornerRadius)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
    ) {
        Box(
            modifier = if (error != null) {
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .border(Dimens.spacingXs / 4, MaterialTheme.colorScheme.error, shape)
            } else {
                Modifier.fillMaxWidth()
            }
        ) {
            content()
        }
        if (showCaption && error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun MemberCheckRow(
    member: Member,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val shape = RoundedCornerShape(Dimens.spacingXs)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.ButtonHeight)
            .clip(shape)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = { onToggle() }
            )
            .padding(vertical = Dimens.spacingSm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
    ) {
        Box(
            modifier = Modifier
                .size(Dimens.spacingMd + Dimens.spacingXs)
                .clip(RoundedCornerShape(Dimens.spacingXs))
                .border(
                    width = Dimens.spacingXs / 2,
                    color = if (checked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                    shape = RoundedCornerShape(Dimens.spacingXs)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(Dimens.spacingXs / 4)
                    )
                }
            }
        }
        Text(
            text = member.name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun parsePositiveAmount(text: String): Long? {
    if (text.isBlank() || !text.all { it.isDigit() }) return null
    val amount = text.toLongOrNull() ?: return null
    return amount.takeIf { it > 0L }
}

private fun formatTomans(amount: Long): String =
    NumberFormat.getIntegerInstance(Locale.US).format(amount)
