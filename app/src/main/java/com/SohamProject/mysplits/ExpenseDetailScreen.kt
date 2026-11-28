package com.SohamProject.mysplits

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private val DetailHeader = Color(0xFFDCECE4)
private val DetailInk = Color(0xFF222222)
private val DetailMuted = Color(0xFF757575)
private val DetailLine = Color(0xFFD0D0D0)
private val DetailDivider = Color(0xFFE0E0E0)
private val DetailCommentBorder = Color(0xFFCCCCCC)
private val DetailSendOff = Color(0xFFBDBDBD)
private val DetailSubRowHeight = 24.dp
private val DetailSubRowSpacing = 12.dp
private val DetailSubRowTopGap = 14.dp

@Composable
fun ExpenseDetailScreen(
    expense: Expense,
    payers: List<ExpensePayer>,
    shares: List<ExpenseShare>,
    members: List<Member>,
    selfPersonId: String?,
    personIdOf: (Member) -> String,
    onDismiss: () -> Unit
) {
    var comment by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun isSelf(member: Member): Boolean = personIdOf(member) == selfPersonId

    fun sentenceLabel(member: Member): String =
        if (isSelf(member)) "You" else member.name

    fun hint(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    val payerMembers = payers.mapNotNull { payer ->
        members.firstOrNull { it.id == payer.memberId }
    }
    val payerText = when {
        payerMembers.isEmpty() -> "No payer recorded"
        payerMembers.size == 1 ->
            "${sentenceLabel(payerMembers.first())} paid ${formatDetailMoney(expense.totalAmount)}"
        else ->
            "${payerMembers.joinToString(", ") { sentenceLabel(it) }} paid ${formatDetailMoney(expense.totalAmount)}"
    }
    val creator = when {
        payerMembers.any { isSelf(it) } -> "you"
        payerMembers.isNotEmpty() -> sentenceLabel(payerMembers.first())
        else -> "someone"
    }
    val addedOn = SimpleDateFormat("d MMM yyyy", Locale.US).format(Date(expense.date))

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    containerColor = Color.White,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        Surface(color = Color.White) {
                            Column(modifier = Modifier.imePadding()) {
                                HorizontalDivider(
                                    color = DetailDivider,
                                    thickness = 1.dp
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = comment,
                                        onValueChange = { comment = it },
                                        placeholder = {
                                            Text(
                                                "Add a comment",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = DetailMuted
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp),
                                        shape = RoundedCornerShape(20.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = DetailMuted,
                                            unfocusedBorderColor = DetailCommentBorder,
                                            focusedContainerColor = Color.White,
                                            unfocusedContainerColor = Color.White
                                        ),
                                        singleLine = true
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    IconButton(
                                        onClick = {
                                            if (comment.isNotBlank()) hint("Comments coming soon")
                                        },
                                        enabled = comment.isNotBlank()
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Send comment",
                                            tint = if (comment.isNotBlank()) DetailInk else DetailSendOff
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .navigationBarsPadding()
                            .background(Color.White)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(96.dp)
                                .background(DetailHeader)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = onDismiss) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = DetailInk
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { hint("Add photo coming soon") }) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.PhotoCamera,
                                            contentDescription = "Add photo",
                                            tint = DetailInk
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(DetailHeader),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Add,
                                                contentDescription = null,
                                                tint = DetailInk,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = { hint("Delete expense coming soon") }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete expense",
                                        tint = DetailInk
                                    )
                                }
                                IconButton(onClick = { hint("Edit expense coming soon") }) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Edit expense",
                                        tint = DetailInk
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            Spacer(Modifier.height(36.dp))
                            Text(
                                expense.description,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = DetailInk
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                formatDetailMoney(expense.totalAmount),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = DetailInk
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Added by $creator on $addedOn",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = DetailMuted
                            )
                            Spacer(Modifier.height(24.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(DetailHeader),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        tint = DetailMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    payerText,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = DetailInk
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .drawBehind {
                                        val lineX = 18.dp.toPx()
                                        val branchEnd = 48.dp.toPx()
                                        val rowHeight = DetailSubRowHeight.toPx()
                                        val spacing = DetailSubRowSpacing.toPx()
                                        val topGap = DetailSubRowTopGap.toPx()
                                        drawLine(
                                            color = DetailLine,
                                            start = Offset(lineX, 0f),
                                            end = Offset(lineX, size.height),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                        shares.forEachIndexed { index, _ ->
                                            val y = topGap + index * (rowHeight + spacing) + rowHeight / 2
                                            drawLine(
                                                color = DetailLine,
                                                start = Offset(lineX, y),
                                                end = Offset(branchEnd, y),
                                                strokeWidth = 1.dp.toPx()
                                            )
                                        }
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        start = 48.dp,
                                        top = DetailSubRowTopGap
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(DetailSubRowSpacing)
                                ) {
                                    shares.forEach { share ->
                                        val member = members.firstOrNull { it.id == share.memberId }
                                        val label = member?.let(::sentenceLabel) ?: "Unknown"
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(DetailSubRowHeight)
                                                .clickable { hint("Share details coming soon") },
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "$label owes ${formatDetailMoney(share.amountOwed)}",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontSize = 14.sp
                                                ),
                                                color = DetailMuted
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .offset(x = 16.dp, y = 68.dp)
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.5.dp, DetailInk, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Restaurant,
                        contentDescription = "Category",
                        tint = DetailInk,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

private fun formatDetailMoney(value: Double): String =
    "₹${String.format(Locale.US, "%.2f", value)}"
