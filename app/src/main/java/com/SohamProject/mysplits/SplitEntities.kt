package com.SohamProject.mysplits

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

// 1. THE GROUP
@Entity(tableName = "groups")
data class Group(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isOnline: Boolean = false,
    val remoteId: String? = null,
    val joinCode: String? = null
)

// 2. THE MEMBER
@Entity(
    tableName = "members",
    foreignKeys = [
        ForeignKey(
            entity = Group::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.SET_NULL
        )
    ]
)
data class Member(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val groupId: Int?,
    val name: String,
    val defaultWeight: Double = 1.0,
    // Same person across groups. Empty only for rows created before version 3.
    val personId: String = ""
)

// 3. THE EXPENSE (Updated)
@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = Group::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val groupId: Int,
    val description: String,
    val totalAmount: Double,
    val date: Long = System.currentTimeMillis()
)

// 4. THE PAYERS
@Entity(
    tableName = "expense_payers",
    foreignKeys = [
        ForeignKey(
            entity = Expense::class,
            parentColumns = ["id"],
            childColumns = ["expenseId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Member::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ExpensePayer(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val expenseId: Int,
    val memberId: Int,
    val amountPaid: Double
)

// 5. THE SPLIT DETAILS
@Entity(
    tableName = "expense_shares",
    foreignKeys = [
        ForeignKey(
            entity = Expense::class,
            parentColumns = ["id"],
            childColumns = ["expenseId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Member::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ExpenseShare(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val expenseId: Int,
    val memberId: Int,
    val weight: Double,
    val amountOwed: Double
)

// POJO for UI and joined queries
data class ExpenseWithPayers(
    @Embedded val expense: Expense,
    @Relation(
        parentColumn = "id",
        entityColumn = "expenseId"
    )
    val payers: List<ExpensePayer>
)

data class Settlement(
    val fromName: String,
    val toName: String,
    val amount: Double
)

// 6. ACTIVITY LOG (immutable audit trail)
@Entity(
    tableName = "activity_log",
    indices = [Index(value = ["groupId", "timestamp"])]
)
data class ActivityLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val groupId: Int,
    val type: String, // "EXPENSE_ADDED", "EXPENSE_EDITED", "EXPENSE_DELETED", "MEMBER_JOINED"
    val timestamp: Long = System.currentTimeMillis(),
    val actorMemberId: Int?, // who performed the action
    val expenseId: Int?, // reference to expense if applicable
    val oldDescription: String?, // for EDIT: previous description
    val oldAmount: Double?, // for EDIT: previous amount
    val newDescription: String?, // for EDIT/ADDED: new description
    val newAmount: Double?, // for EDIT/ADDED: new amount
    val currency: String?, // for display
    val memberName: String? // for MEMBER_JOINED: name of joined member
)