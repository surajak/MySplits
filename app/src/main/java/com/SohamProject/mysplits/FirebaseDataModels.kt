package com.SohamProject.mysplits

data class FirebaseGroupData(
    val name: String? = null,
    val joinCode: String? = null,
    val members: List<FirebaseMember>? = null,
    val expenses: List<FirebaseExpense>? = null
)

data class FirebaseMember(
    val name: String? = null,
    val defaultWeight: Double = 1.0,
    // Stable key within one group. Old data falls back to the member name.
    val memberKey: String? = null,
    // Stable identity across groups. Old data falls back to the member name.
    val personId: String? = null
)

data class FirebaseExpense(
    val description: String? = null,
    val totalAmount: Double = 0.0,
    val payers: List<FirebaseExpensePayer>? = null,
    val shares: List<FirebaseExpenseShare>? = null
)

data class FirebaseExpensePayer(
    val memberKey: String? = null,
    val memberName: String? = null,
    val amountPaid: Double = 0.0
)

data class FirebaseExpenseShare(
    val memberKey: String? = null,
    val memberName: String? = null,
    val weight: Double = 0.0,
    val amountOwed: Double = 0.0
)
