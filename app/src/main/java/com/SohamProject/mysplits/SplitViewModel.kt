package com.SohamProject.mysplits

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID

class SplitViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getDatabase(application).splitDao()
    private val firebaseDb = com.google.firebase.database.FirebaseDatabase
        .getInstance()
        .getReference("groups")
    private val prefs = application.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val secureRandom = SecureRandom()
    private val activeListeners = mutableMapOf<String, com.google.firebase.database.ValueEventListener>()
    private val pendingListeners = mutableSetOf<String>()

    val allGroups: StateFlow<List<Group>> = dao.getAllGroups()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val allMembers: StateFlow<List<Member>> = dao.getAllMembers()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _userName = MutableStateFlow(
        prefs.getString(KEY_USER_NAME, "").orEmpty().trim()
    )
    val userName: StateFlow<String> = _userName

    private val _userPhone = MutableStateFlow(
        prefs.getString(KEY_USER_PHONE, "").orEmpty().trim()
    )
    val userPhone: StateFlow<String> = _userPhone

    private val _currency = MutableStateFlow(
        prefs.getString(KEY_CURRENCY, defaultCurrencySymbol()).orEmpty()
    )
    val currency: StateFlow<String> = _currency

    private val _themeMode = MutableStateFlow(
        prefs.getString(KEY_THEME_MODE, "system").orEmpty()
    )
    val themeMode: StateFlow<String> = _themeMode

    fun setThemeMode(mode: String) {
        prefs.edit().putString(KEY_THEME_MODE, mode).apply()
        _themeMode.value = mode
    }

    private val _selfPersonIds = MutableStateFlow(loadSelfPersonIds())
    val selfPersonIds: StateFlow<Map<Int, String>> = _selfPersonIds

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage

    init {
        viewModelScope.launch(Dispatchers.IO) {
            migrateLegacySelfMembers()
            normalizeDuplicateNames()
        }
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "Activity Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications for group activity (expenses, edits, member joins)"
            }
            val manager = getApplication<Application>().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun postActivityNotification(title: String, body: String) {
        val intent = android.content.Intent(getApplication(), MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = android.app.PendingIntent.getActivity(
            getApplication(), 0, intent,
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(getApplication(), NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(getApplication()).notify(
            NOTIFICATION_ID.incrementAndGet(), notification
        )
    }

    fun setUserName(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        prefs.edit().putString(KEY_USER_NAME, trimmed).apply()
        _userName.value = trimmed

        viewModelScope.launch(Dispatchers.IO) {
            _selfPersonIds.value.values.distinct().forEach { personId ->
                dao.getMembersByPersonIdSync(personId).forEach { member ->
                    dao.updateMember(member.copy(name = trimmed))
                }
            }
            normalizeDuplicateNames()
        }
    }

    fun setUserPhone(phone: String) {
        val trimmed = phone.trim()
        if (trimmed.isBlank()) return
        prefs.edit().putString(KEY_USER_PHONE, trimmed).apply()
        _userPhone.value = trimmed
    }

    fun setCurrency(symbol: String) {
        prefs.edit().putString(KEY_CURRENCY, symbol).apply()
        _currency.value = symbol
    }

    fun defaultCurrencySymbol(): String {
        val country = Locale.getDefault().country
        return when (country) {
            "IN" -> "₹"
            else -> "$"
        }
    }

    val currencyOptions = listOf(
        CurrencyOption("₹", "Indian Rupee", "IN"),
        CurrencyOption("$", "US Dollar", "US"),
        CurrencyOption("€", "Euro", "EU"),
        CurrencyOption("£", "British Pound", "GB"),
        CurrencyOption("¥", "Japanese Yen", "JP"),
        CurrencyOption("A$", "Australian Dollar", "AU"),
        CurrencyOption("C$", "Canadian Dollar", "CA"),
        CurrencyOption("S$", "Singapore Dollar", "SG"),
        CurrencyOption("R$", "Brazilian Real", "BR"),
        CurrencyOption("R", "South African Rand", "ZA")
    )

    fun personIdOf(member: Member): String {
        return member.personId.takeIf { it.isNotBlank() }
            ?: "p_${member.name.trim().lowercase(Locale.US).ifBlank { "friend" }}"
    }

    private fun newPersonId(): String =
        "p_" + UUID.randomUUID().toString().replace("-", "").take(16)

    suspend fun rememberSelfMember(groupId: Int, memberId: Int) = withContext(Dispatchers.IO) {
        val member = dao.getMembersForGroupSync(groupId)
            .firstOrNull { it.id == memberId } ?: return@withContext
        rememberSelfPerson(groupId, personIdOf(member))
    }

    private fun rememberSelfPerson(groupId: Int, personId: String) {
        _selfPersonIds.value = _selfPersonIds.value + (groupId to personId)
        saveSelfPersonIds()
    }

    private fun saveSelfPersonIds() {
        prefs.edit()
            .putString(
                KEY_SELF_PERSON_IDS,
                _selfPersonIds.value.entries.joinToString(",") { "${it.key}:${it.value}" }
            )
            .apply()
    }

    private fun loadSelfPersonIds(): Map<Int, String> {
        return prefs.getString(KEY_SELF_PERSON_IDS, "").orEmpty()
            .split(',')
            .mapNotNull { entry ->
                val parts = entry.split(':', limit = 2)
                if (parts.size != 2) return@mapNotNull null
                val groupId = parts[0].toIntOrNull() ?: return@mapNotNull null
                val personId = parts[1].takeIf { it.isNotBlank() } ?: return@mapNotNull null
                groupId to personId
            }
            .toMap()
    }

    private suspend fun migrateLegacySelfMembers() = withContext(Dispatchers.IO) {
        if (prefs.contains(KEY_SELF_PERSON_IDS)) return@withContext
        val resolved = mutableMapOf<Int, String>()

        prefs.getString(KEY_SELF_MEMBERS, "").orEmpty()
            .split(',')
            .forEach { entry ->
                val parts = entry.split(':', limit = 2)
                if (parts.size != 2) return@forEach
                val groupId = parts[0].toIntOrNull() ?: return@forEach
                val legacyKey = parts[1]
                val members = dao.getMembersForGroupSync(groupId)
                val memberId = memberKeys(members).entries
                    .firstOrNull { it.value == legacyKey }?.key ?: return@forEach
                resolved[groupId] = personIdOf(members.first { it.id == memberId })
            }

        if (resolved.isNotEmpty()) {
            _selfPersonIds.value = _selfPersonIds.value + resolved
            saveSelfPersonIds()
        }
    }

    suspend fun getMembersOnce(groupId: Int): List<Member> = withContext(Dispatchers.IO) {
        dao.getMembersForGroupSync(groupId)
    }

    // -------------------------------------------------------------------------
    // Auth
    // -------------------------------------------------------------------------

    private suspend fun ensureSignedIn() {
        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser == null) {
            auth.signInAnonymously().await()
        }
    }

    // -------------------------------------------------------------------------
    // Join codes
    // -------------------------------------------------------------------------

    private fun generateJoinCode(): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        return (1..6).map { chars[secureRandom.nextInt(chars.length)] }.joinToString("")
    }

    private fun memberKeys(members: List<Member>): Map<Int, String> {
        val counts = members.groupingBy { it.name }.eachCount()
        val seen = mutableMapOf<String, Int>()
        return members.associate { member ->
            val base = member.name.trim().ifBlank { "Member" }
            val total = counts[member.name] ?: 1
            val key = if (total == 1) {
                base
            } else {
                val next = (seen[base] ?: 0) + 1
                seen[base] = next
                "$base#$next"
            }
            member.id to key
        }
    }

    private fun personIdFromRemote(member: FirebaseMember, fallbackName: String): String {
        return member.personId?.takeIf { it.isNotBlank() }
            ?: "p_${fallbackName.trim().lowercase(Locale.US).ifBlank { "friend" }}"
    }

    private fun money(value: Double): String = String.format(Locale.US, "%.2f", value)

    // -------------------------------------------------------------------------
    // Local DB
    // -------------------------------------------------------------------------

    fun addGroup(name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val groupId = dao.insertGroup(
                Group(name = name.trim(), isOnline = false)
            ).toInt()
            val personId = newPersonId()
            val memberId = dao.insertMember(
                Member(
                    groupId = groupId,
                    name = _userName.value.ifBlank { "You" },
                    defaultWeight = 1.0,
                    personId = personId
                )
            ).toInt()
            // Set self-person-id immediately to avoid race with UI
            _selfPersonIds.value = _selfPersonIds.value + (groupId to personId)
            normalizeDuplicateNames()
        }
    }

    fun getPayers(groupId: Int): Flow<List<ExpensePayer>> = dao.getPayersForGroupFlow(groupId)

    fun getGroupShares(groupId: Int): Flow<List<ExpenseShare>> = dao.getGroupSharesFlow(groupId)

    fun getMembers(groupId: Int): Flow<List<Member>> = dao.getMembersForGroup(groupId)

    fun getGroup(groupId: Int): Flow<Group?> = dao.getGroupById(groupId)

    fun addMember(groupId: Int, name: String, weight: Double, actorMemberId: Int? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val memberId = addMemberInternal(groupId, name, weight)
            logActivity(
                groupId = groupId,
                type = "MEMBER_ADDED",
                actorMemberId = actorMemberId,
                memberName = name.trim()
            )
        }
    }

    suspend fun addExistingMember(groupId: Int, source: Member, actorMemberId: Int? = null) = withContext(Dispatchers.IO) {
        val personId = personIdOf(source)
        val alreadyThere = dao.getMembersForGroupSync(groupId)
            .any { personIdOf(it) == personId }
        if (alreadyThere) {
            _syncMessage.value = "${source.name} is already in this group."
            return@withContext
        }

        val newMemberId = dao.insertMember(
            Member(
                groupId = groupId,
                name = source.name,
                defaultWeight = source.defaultWeight,
                personId = personId
            )
        ).toInt()
        rememberSelfMember(groupId, newMemberId)
        logActivity(
            groupId = groupId,
            type = "MEMBER_JOINED",
            actorMemberId = actorMemberId,
            memberName = source.name
        )
        uploadIfOnline(groupId)
    }

    suspend fun renamePerson(personId: String, newName: String) = withContext(Dispatchers.IO) {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return@withContext
        val rows = dao.getMembersByPersonIdSync(personId)
        if (rows.isEmpty()) return@withContext

        val oldName = rows.first().name
        rows.forEach { member -> dao.updateMember(member.copy(name = trimmed)) }
        normalizeDuplicateNames()
        _syncMessage.value = "Name updated in every group."

        // Log activity for each group this member belongs to
        val groups = rows.map { it.groupId }.distinct()
        groups.forEach { groupId ->
            val gid = groupId ?: return@forEach
            val actorId = rows.firstOrNull()?.id
            val actorMemberId: Int = if (actorId != null) actorId else -1
            logActivity(
                groupId = gid,
                type = "MEMBER_EDITED",
                actorMemberId = actorMemberId,
                memberName = "$oldName → $trimmed"
            )
        }
    }

    suspend fun addSelfAsNewMember(groupId: Int): Int = withContext(Dispatchers.IO) {
        val name = _userName.value.ifBlank { "You" }
        val memberId = addMemberInternal(groupId, name, 1.0)
        logActivity(
            groupId = groupId,
            type = "MEMBER_JOINED",
            actorMemberId = memberId,
            memberName = name
        )
        return@withContext memberId
    }

    private suspend fun addMemberInternal(groupId: Int, name: String, weight: Double): Int {
        val memberId = dao.insertMember(
            Member(
                groupId = groupId,
                name = name.trim(),
                defaultWeight = weight.coerceAtLeast(0.1),
                personId = newPersonId()
            )
        ).toInt()
        normalizeDuplicateNames()
        uploadIfOnline(groupId)
        return memberId
    }

    private suspend fun normalizeDuplicateNames() = withContext(Dispatchers.IO) {
        val all = dao.getAllMembersSync()
        if (all.isEmpty()) return@withContext

        val selfPersonIds = _selfPersonIds.value

        val rowsByPerson = all.groupBy { personIdOf(it) }
        val baseByPerson = rowsByPerson.mapValues { (_, rows) ->
            rows.first().name.replace(Regex("\\s+\\(\\d+\\)$"), "").trim()
                .ifBlank { "Friend" }
        }
        val peopleByBase = baseByPerson.entries.groupBy {
            it.value.lowercase(Locale.US)
        }

        val nameByPerson = mutableMapOf<String, String>()
        peopleByBase.forEach { (_, people) ->
            val ordered = people.sortedBy { (personId, _) ->
                rowsByPerson.getValue(personId).minOf { it.id }
            }
            if (ordered.size == 1) {
                val (personId, base) = ordered.first()
                nameByPerson[personId] = base
            } else {
                ordered.forEachIndexed { index, (personId, base) ->
                    // Never suffix self members — they keep their account name
                    if (selfPersonIds.any { (_, pid) -> pid == personId }) {
                        nameByPerson[personId] = base
                    } else {
                        nameByPerson[personId] = "$base (${index + 1})"
                    }
                }
            }
        }

        val affectedGroups = mutableSetOf<Int>()
        all.forEach { member ->
            val desired = nameByPerson[personIdOf(member)] ?: return@forEach
            if (member.name != desired) {
                dao.updateMember(member.copy(name = desired))
                member.groupId?.let { affectedGroups.add(it) }
            }
        }
        affectedGroups.forEach { uploadIfOnline(it) }
    }

    fun getExpenses(groupId: Int): Flow<List<Expense>> = dao.getExpensesForGroup(groupId)

    fun getExpensesWithPayers(groupId: Int): Flow<List<ExpenseWithPayers>> =
        dao.getExpensesWithPayersForGroup(groupId)

    fun getAllExpenses(): Flow<List<Expense>> = dao.getAllExpensesFlow()

    fun getAllPayers(): Flow<List<ExpensePayer>> = dao.getAllPayersFlow()

    fun getAllShares(): Flow<List<ExpenseShare>> = dao.getAllSharesFlow()

    fun getActivityLogs(): Flow<List<ActivityLog>> = dao.getAllActivityLogs()

    fun getActivityLogsForGroup(groupId: Int): Flow<List<ActivityLog>> = dao.getActivityLogsForGroup(groupId)

    fun getGroupBalances(groupId: Int): Flow<Map<String, Double>> = flow {
        val shares = dao.getAllGroupShares(groupId)
        val membersList = dao.getMembersForGroup(groupId).first()
        val balances = mutableMapOf<String, Double>()
        membersList.forEach { balances[it.name] = 0.0 }
        shares.forEach { share ->
            val memberName = membersList.find { it.id == share.memberId }?.name
            if (memberName != null) {
                balances[memberName] = (balances[memberName] ?: 0.0) + share.amountOwed
            }
        }
        emit(balances)
    }

    fun addExpense(
        groupId: Int,
        description: String,
        totalAmount: Double,
        payerMap: Map<Int, Double>,
        involvedMap: Map<Int, Double>,
        date: Long = System.currentTimeMillis(),
        actorMemberId: Int? = null,
        currency: String = "$"
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val expenseId = dao.insertExpense(
                Expense(groupId = groupId, description = description.trim(), totalAmount = totalAmount, date = date)
            ).toInt()

            dao.insertPayers(
                payerMap.map { (id, amount) ->
                    ExpensePayer(expenseId = expenseId, memberId = id, amountPaid = amount)
                }
            )

            val totalWeight = involvedMap.values.sum()
            if (totalWeight > 0) {
                dao.insertShares(
                    involvedMap.map { (memberId, weight) ->
                        ExpenseShare(
                            expenseId = expenseId,
                            memberId = memberId,
                            weight = weight,
                            amountOwed = totalAmount * weight / totalWeight
                        )
                    }
                )
            }

            logActivity(
                groupId = groupId,
                type = "EXPENSE_ADDED",
                actorMemberId = actorMemberId,
                expenseId = expenseId,
                newDescription = description.trim(),
                newAmount = totalAmount,
                currency = currency
            )

            uploadIfOnline(groupId)
        }
    }

    fun editExpense(
        groupId: Int,
        expense: Expense,
        newDescription: String,
        newAmount: Double,
        payerMap: Map<Int, Double>,
        involvedMap: Map<Int, Double>,
        actorMemberId: Int? = null,
        currency: String = "$"
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val oldDescription = expense.description
            val oldAmount = expense.totalAmount
            val expenseId = expense.id

            dao.deleteExpense(expenseId)

            val newExpenseId = dao.insertExpense(
                Expense(groupId = groupId, description = newDescription.trim(), totalAmount = newAmount, date = expense.date)
            ).toInt()

            dao.insertPayers(
                payerMap.map { (id, amount) ->
                    ExpensePayer(expenseId = newExpenseId, memberId = id, amountPaid = amount)
                }
            )

            val totalWeight = involvedMap.values.sum()
            if (totalWeight > 0) {
                dao.insertShares(
                    involvedMap.map { (memberId, weight) ->
                        ExpenseShare(
                            expenseId = newExpenseId,
                            memberId = memberId,
                            weight = weight,
                            amountOwed = newAmount * weight / totalWeight
                        )
                    }
                )
            }

            logActivity(
                groupId = groupId,
                type = "EXPENSE_EDITED",
                actorMemberId = actorMemberId,
                expenseId = expenseId,
                oldDescription = oldDescription,
                oldAmount = oldAmount,
                newDescription = newDescription.trim(),
                newAmount = newAmount,
                currency = currency
            )

            uploadIfOnline(groupId)
        }
    }

    private fun logActivity(
        groupId: Int,
        type: String,
        actorMemberId: Int? = null,
        expenseId: Int? = null,
        oldDescription: String? = null,
        oldAmount: Double? = null,
        newDescription: String? = null,
        newAmount: Double? = null,
        currency: String? = null,
        memberName: String? = null
    ): Unit {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertActivityLog(
                ActivityLog(
                    groupId = groupId,
                    type = type,
                    timestamp = System.currentTimeMillis(),
                    actorMemberId = actorMemberId,
                    expenseId = expenseId,
                    oldDescription = oldDescription,
                    oldAmount = oldAmount,
                    newDescription = newDescription,
                    newAmount = newAmount,
                    currency = currency,
                    memberName = memberName
                )
            )

            // Post notification on main thread
            val group = dao.getGroupByIdSync(groupId) ?: return@launch
            val (title, body) = when (type) {
                "EXPENSE_ADDED" -> {
                    val desc = newDescription ?: ""
                    val amt = newAmount ?: 0.0
                    val curr = currency ?: "$"
                    "New expense" to "added \"$desc\" for ${curr}$amt in ${group.name}"
                }
                "EXPENSE_EDITED" -> {
                    val oldDesc = oldDescription ?: ""
                    val newDesc = newDescription ?: ""
                    val oldAmt = oldAmount ?: 0.0
                    val newAmt = newAmount ?: 0.0
                    val curr = currency ?: "$"
                    "Expense updated" to "edited \"$oldDesc\" → \"$newDesc\" (${curr}$oldAmt → ${curr}$newAmt) in ${group.name}"
                }
                "EXPENSE_DELETED" -> {
                    val desc = oldDescription ?: ""
                    val amt = oldAmount ?: 0.0
                    val curr = currency ?: "$"
                    "Expense deleted" to "deleted \"$desc\" (${curr}$amt) in ${group.name}"
                }
                "MEMBER_JOINED" -> {
                    "Member joined" to "joined ${group.name}"
                }
                else -> {
                    "Activity update" to "Something changed in ${group.name}"
                }
            }
            postActivityNotification(title, body)
        }
    }

    fun getSettlementPlan(groupId: Int): Flow<List<Settlement>> = flow {
        val members = dao.getMembersForGroup(groupId).first()
        val balances = mutableMapOf<Int, Double>()
        members.forEach { balances[it.id] = 0.0 }
        dao.getAllGroupPayers(groupId).forEach {
            balances[it.memberId] = (balances[it.memberId] ?: 0.0) + it.amountPaid
        }
        dao.getAllGroupShares(groupId).forEach {
            balances[it.memberId] = (balances[it.memberId] ?: 0.0) - it.amountOwed
        }

        val debtors = mutableListOf<Pair<Int, Double>>()
        val creditors = mutableListOf<Pair<Int, Double>>()
        balances.forEach { (id, amount) ->
            val rounded = Math.round(amount * 100.0) / 100.0
            if (rounded < 0) debtors.add(id to rounded)
            if (rounded > 0) creditors.add(id to rounded)
        }
        debtors.sortBy { it.second }
        creditors.sortByDescending { it.second }

        val result = mutableListOf<Settlement>()
        var i = 0
        var j = 0
        while (i < debtors.size && j < creditors.size) {
            val (debtorId, debtorAmount) = debtors[i]
            val (creditorId, creditorAmount) = creditors[j]
            val amount = minOf(-debtorAmount, creditorAmount)
            if (amount > 0.01) {
                result.add(
                    Settlement(
                        fromName = members.find { it.id == debtorId }?.name ?: "Unknown",
                        toName = members.find { it.id == creditorId }?.name ?: "Unknown",
                        amount = amount
                    )
                )
            }
            val remainingDebtor = debtorAmount + amount
            val remainingCreditor = creditorAmount - amount
            debtors[i] = debtorId to remainingDebtor
            creditors[j] = creditorId to remainingCreditor
            if (Math.abs(remainingDebtor) < 0.01) i++
            if (Math.abs(remainingCreditor) < 0.01) j++
        }
        emit(result)
    }

    fun deleteExpense(expense: Expense, actorMemberId: Int? = null, currency: String = "$") {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteExpense(expense.id)
            logActivity(
                groupId = expense.groupId,
                type = "EXPENSE_DELETED",
                actorMemberId = actorMemberId,
                expenseId = expense.id,
                oldDescription = expense.description,
                oldAmount = expense.totalAmount,
                currency = currency
            )
            uploadIfOnline(expense.groupId)
        }
    }

    suspend fun getExpenseShares(expenseId: Int): List<ExpenseShare> =
        dao.getSharesForExpenseSync(expenseId)

    fun deleteGroup(group: Group) {
        viewModelScope.launch(Dispatchers.IO) {
            stopListeningToGroup(group.remoteId ?: "")
            dao.deleteGroup(group)
        }
    }

    fun deleteMember(member: Member, actorMemberId: Int? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val groupId = member.groupId ?: return@launch
            val name = member.name
            dao.deleteMember(member)
            logActivity(
                groupId = groupId,
                type = "MEMBER_DELETED",
                actorMemberId = actorMemberId,
                memberName = name
            )
        }
    }

    fun deleteFriend(personId: String, actorMemberId: Int? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val rows = dao.getMembersByPersonIdSync(personId)
            val groups = rows.map { it.groupId }.distinct()
            val name = rows.firstOrNull()?.name ?: ""
            rows.forEach { dao.deleteMember(it) }
            groups.forEach { groupId ->
                val gid = groupId ?: return@forEach
                logActivity(
                    groupId = gid,
                    type = "MEMBER_DELETED"
                )
            }
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    // -------------------------------------------------------------------------
    // Cloud
    // -------------------------------------------------------------------------

    fun toggleOnline(group: Group) {
        viewModelScope.launch(Dispatchers.IO) {
            ensureSignedIn()
            if (group.isOnline) {
                stopListeningToGroup(group.remoteId ?: "")
                dao.updateGroup(group.copy(isOnline = false))
                return@launch
            }

            val remoteId = group.remoteId ?: firebaseDb.push().key
            if (remoteId == null) {
                _syncMessage.value = "Could not create an online group. Check the connection."
                return@launch
            }

            val onlineGroup = group.copy(
                isOnline = true,
                remoteId = remoteId,
                joinCode = group.joinCode ?: generateJoinCode()
            )
            dao.updateGroup(onlineGroup)

            // Auto-claim ownership using registered account name
            val existingSelfPersonId = _selfPersonIds.value[group.id]

            if (existingSelfPersonId == null) {
                val userName = _userName.value.ifBlank { "You" }
                val members = dao.getMembersForGroupSync(group.id)

                // Check if a member with this name already exists in the group
                val matchingMember = members.firstOrNull { it.name == userName }
                if (matchingMember != null) {
                    rememberSelfMember(group.id, matchingMember.id)
                } else {
                    // Add user as new member with their registered name and claim ownership
                    val memberId = addMemberInternal(group.id, userName, 1.0)
                    rememberSelfMember(group.id, memberId)
                }
            }

            uploadGroupToCloud(onlineGroup)
        }
    }

    private suspend fun uploadIfOnline(groupId: Int) {
        val group = dao.getGroupByIdSync(groupId) ?: return
        if (group.isOnline) uploadGroupToCloud(group)
    }

    private suspend fun uploadGroupToCloud(group: Group) {
        val remoteId = group.remoteId ?: return
        val joinCode = group.joinCode ?: return
        ensureSignedIn()

        val members = dao.getMembersForGroupSync(group.id)
        val keys = memberKeys(members)

        val firebaseMembers = members.map {
            FirebaseMember(
                name = it.name,
                defaultWeight = it.defaultWeight,
                memberKey = keys[it.id],
                personId = personIdOf(it)
            )
        }

        val firebaseExpenses = dao.getExpensesForGroupSync(group.id).map { expense ->
            FirebaseExpense(
                description = expense.description,
                totalAmount = expense.totalAmount,
                payers = dao.getPayersForExpenseSync(expense.id).map { payer ->
                    FirebaseExpensePayer(
                        memberKey = keys[payer.memberId],
                        amountPaid = payer.amountPaid
                    )
                },
                shares = dao.getSharesForExpenseSync(expense.id).map { share ->
                    FirebaseExpenseShare(
                        memberKey = keys[share.memberId],
                        weight = share.weight,
                        amountOwed = share.amountOwed
                    )
                }
            )
        }

        val data = mapOf(
            "name" to group.name,
            "joinCode" to joinCode,
            "members" to firebaseMembers,
            "expenses" to firebaseExpenses
        )

        try {
            firebaseDb.child(remoteId).setValue(data).await()
        } catch (e: Exception) {
            Log.e(TAG, "Cloud write failed: ${e.javaClass.simpleName}")
            _syncMessage.value = "Sync failed. Changes are saved locally."
        }
    }

    suspend fun joinGroupByCode(joinCode: String): Group? = withContext(Dispatchers.IO) {
        val code = joinCode.trim().uppercase(Locale.US)
        if (code.length != 6) {
            _syncMessage.value = "Enter the six-character join code."
            return@withContext null
        }
        try {
            ensureSignedIn()
            val snapshot = firebaseDb
                .orderByChild("joinCode")
                .equalTo(code)
                .get()
                .await()
            val groupSnapshot = snapshot.children.firstOrNull() ?: run {
                _syncMessage.value = "No group found for that code."
                return@withContext null
            }
            val remoteId = groupSnapshot.key ?: return@withContext null
            val data = groupSnapshot.getValue(FirebaseGroupData::class.java) ?: run {
                _syncMessage.value = "Group data could not be read."
                return@withContext null
            }
            persistRemoteGroup(remoteId, data, code)
        } catch (e: Exception) {
            Log.e(TAG, "Join failed: ${e.javaClass.simpleName}")
            _syncMessage.value = "Could not join. Check the connection."
            null
        }
    }

    // Kept for groups shared with an old invite link.
    suspend fun joinGroup(remoteId: String): Group? = withContext(Dispatchers.IO) {
        val id = remoteId.trim()
        if (id.isBlank()) return@withContext null
        try {
            ensureSignedIn()
            val snapshot = firebaseDb.child(id).get().await()
            if (!snapshot.exists()) {
                _syncMessage.value = "No group found for that ID."
                return@withContext null
            }
            val data = snapshot.getValue(FirebaseGroupData::class.java) ?: return@withContext null
            persistRemoteGroup(id, data, data.joinCode)
        } catch (e: Exception) {
            Log.e(TAG, "Join by ID failed: ${e.javaClass.simpleName}")
            _syncMessage.value = "Could not join. Check the connection."
            null
        }
    }

    private suspend fun persistRemoteGroup(
        remoteId: String,
        data: FirebaseGroupData,
        fallbackCode: String?
    ): Group? {
        if (dao.getAllGroupsSync().any { it.remoteId == remoteId }) {
            _syncMessage.value = "You already joined this group."
            return null
        }

        val joinedGroup = Group(
            name = data.name?.takeIf { it.isNotBlank() } ?: "Joined Group",
            isOnline = true,
            remoteId = remoteId,
            joinCode = data.joinCode?.takeIf { it.length == 6 } ?: fallbackCode
        )
        val newGroupId = dao.insertGroup(joinedGroup).toInt()

        val keyToLocalId = mutableMapOf<String, Int>()
        data.members.orEmpty().forEachIndexed { index, member ->
            val name = member.name?.takeIf { it.isNotBlank() } ?: "Member ${index + 1}"
            val newId = dao.insertMember(
                Member(
                    groupId = newGroupId,
                    name = name,
                    defaultWeight = member.defaultWeight.takeIf { it > 0 } ?: 1.0,
                    personId = personIdFromRemote(member, name)
                )
            ).toInt()
            member.memberKey?.let { keyToLocalId[it] = newId }
            if (!keyToLocalId.containsKey(name)) keyToLocalId[name] = newId
        }

        data.expenses.orEmpty().forEach { expense ->
            val newExpenseId = dao.insertExpense(
                Expense(
                    groupId = newGroupId,
                    description = expense.description?.takeIf { it.isNotBlank() } ?: "Expense",
                    totalAmount = expense.totalAmount
                )
            ).toInt()

            expense.payers.orEmpty().forEach { payer ->
                val localId = keyToLocalId[payer.memberKey ?: payer.memberName] ?: return@forEach
                dao.insertPayers(
                    listOf(ExpensePayer(expenseId = newExpenseId, memberId = localId, amountPaid = payer.amountPaid))
                )
            }
            expense.shares.orEmpty().forEach { share ->
                val localId = keyToLocalId[share.memberKey ?: share.memberName] ?: return@forEach
                dao.insertShares(
                    listOf(
                        ExpenseShare(
                            expenseId = newExpenseId,
                            memberId = localId,
                            weight = share.weight,
                            amountOwed = share.amountOwed
                        )
                    )
                )
            }
        }

        normalizeDuplicateNames()
        _syncMessage.value = "Group joined."
        return joinedGroup.copy(id = newGroupId)
    }

    // -------------------------------------------------------------------------
    // Real-time sync
    // -------------------------------------------------------------------------

    fun startListeningToGroup(group: Group) {
        val remoteId = group.remoteId ?: return
        if (activeListeners.containsKey(remoteId) || pendingListeners.contains(remoteId)) return
        pendingListeners.add(remoteId)
        val groupId = group.id

        viewModelScope.launch(Dispatchers.IO) {
            try {
                ensureSignedIn()
                if (activeListeners.containsKey(remoteId)) return@launch
                val listener = object : com.google.firebase.database.ValueEventListener {
                    override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
                        val data = snapshot.getValue(FirebaseGroupData::class.java) ?: return
                        viewModelScope.launch(Dispatchers.IO) {
                            applyRemoteSnapshot(groupId, data, remoteId)
                        }
                    }

                    override fun onCancelled(error: com.google.firebase.database.DatabaseError) {
                        Log.e(TAG, "Listener cancelled: ${error.code}")
                    }
                }
                firebaseDb.child(remoteId).addValueEventListener(listener)
                activeListeners[remoteId] = listener
            } catch (e: Exception) {
                Log.e(TAG, "Listener setup failed: ${e.javaClass.simpleName}")
            } finally {
                pendingListeners.remove(remoteId)
            }
        }
    }

    private suspend fun applyRemoteSnapshot(
        groupId: Int,
        data: FirebaseGroupData,
        remoteId: String
    ) {
        if (remoteFingerprint(data, remoteId) == localFingerprint(groupId)) return

        dao.deleteMembersForGroup(groupId)
        dao.deleteExpensesForGroup(groupId)

        val keyToLocalId = mutableMapOf<String, Int>()
        data.members.orEmpty().forEachIndexed { index, member ->
            val name = member.name?.takeIf { it.isNotBlank() } ?: "Member ${index + 1}"
            val newId = dao.insertMember(
                Member(
                    groupId = groupId,
                    name = name,
                    defaultWeight = member.defaultWeight.takeIf { it > 0 } ?: 1.0,
                    personId = personIdFromRemote(member, name)
                )
            ).toInt()
            member.memberKey?.let { keyToLocalId[it] = newId }
            if (!keyToLocalId.containsKey(name)) keyToLocalId[name] = newId
        }

        data.expenses.orEmpty().forEach { expense ->
            val newExpenseId = dao.insertExpense(
                Expense(
                    groupId = groupId,
                    description = expense.description?.takeIf { it.isNotBlank() } ?: "Expense",
                    totalAmount = expense.totalAmount
                )
            ).toInt()

            expense.payers.orEmpty().forEach { payer ->
                val localId = keyToLocalId[payer.memberKey ?: payer.memberName] ?: return@forEach
                dao.insertPayers(
                    listOf(ExpensePayer(expenseId = newExpenseId, memberId = localId, amountPaid = payer.amountPaid))
                )
            }
            expense.shares.orEmpty().forEach { share ->
                val localId = keyToLocalId[share.memberKey ?: share.memberName] ?: return@forEach
                dao.insertShares(
                    listOf(
                        ExpenseShare(
                            expenseId = newExpenseId,
                            memberId = localId,
                            weight = share.weight,
                            amountOwed = share.amountOwed
                        )
                    )
                )
            }
        }

        normalizeDuplicateNames()
    }

    private suspend fun localFingerprint(groupId: Int): String {
        val members = dao.getMembersForGroupSync(groupId)
        val keys = memberKeys(members)
        val memberPart = members
            .map { "${personIdOf(it)}:${keys[it.id]}:${it.name}:${money(it.defaultWeight)}" }
            .sorted()
            .joinToString("|")
        val expensePart = dao.getExpensesForGroupSync(groupId)
            .map { expense ->
                val payers = dao.getPayersForExpenseSync(expense.id)
                    .map { "${keys[it.memberId]}:${money(it.amountPaid)}" }
                    .sorted()
                    .joinToString(",")
                val shares = dao.getSharesForExpenseSync(expense.id)
                    .map { "${keys[it.memberId]}:${money(it.amountOwed)}" }
                    .sorted()
                    .joinToString(",")
                "${expense.description}:${money(expense.totalAmount)}:$payers:$shares"
            }
            .sorted()
            .joinToString("|")
        return "$memberPart#$expensePart"
    }

    private fun remoteFingerprint(data: FirebaseGroupData, remoteId: String): String {
        val memberPart = data.members.orEmpty()
            .mapIndexed { index, member ->
                val name = member.name?.takeIf { it.isNotBlank() } ?: "Member ${index + 1}"
                val key = member.memberKey ?: name
                "${personIdFromRemote(member, name)}:$key:$name:${money(member.defaultWeight)}"
            }
            .sorted()
            .joinToString("|")

        val expensePart = data.expenses.orEmpty()
            .map { expense ->
                val payers = expense.payers.orEmpty()
                    .map { "${it.memberKey ?: it.memberName}:${money(it.amountPaid)}" }
                    .sorted()
                    .joinToString(",")
                val shares = expense.shares.orEmpty()
                    .map { "${it.memberKey ?: it.memberName}:${money(it.amountOwed)}" }
                    .sorted()
                    .joinToString(",")
                "${expense.description}:${money(expense.totalAmount)}:$payers:$shares"
            }
            .sorted()
            .joinToString("|")
        return "$memberPart#$expensePart"
    }

    fun stopListeningToGroup(remoteId: String) {
        if (remoteId.isBlank()) return
        activeListeners[remoteId]?.let {
            firebaseDb.child(remoteId).removeEventListener(it)
            activeListeners.remove(remoteId)
        }
    }

    private companion object {
        const val TAG = "SplitViewModel"
        const val PREFS_NAME = "mysplits_prefs"
        const val KEY_USER_NAME = "user_name"
        const val KEY_USER_PHONE = "user_phone"
        const val KEY_CURRENCY = "currency"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_SELF_MEMBERS = "self_members"
        const val KEY_SELF_PERSON_IDS = "self_person_ids"
        const val NOTIFICATION_CHANNEL_ID = "activity_updates"
        private val NOTIFICATION_ID = java.util.concurrent.atomic.AtomicInteger(1000)
    }

    data class CurrencyOption(val symbol: String, val name: String, val country: String)
    data class ThemeOption(val label: String, val icon: String, val mode: String)

    val themeOptions = listOf(
        ThemeOption("Light", "☀", "light"),
        ThemeOption("Dark", "☾", "dark"),
        ThemeOption("System", "◐", "system")
    )

    fun formatGroupName(name: String): String {
        // Don't change if already all caps (user intentionally wrote it that way)
        if (name == name.uppercase(Locale.US) && name.any { it.isLetter() }) return name
        return name
            .split(" ")
            .joinToString(" ") { word ->
                if (word.isEmpty()) word else word.first().uppercase() + word.drop(1).lowercase(Locale.US)
            }
    }
}
