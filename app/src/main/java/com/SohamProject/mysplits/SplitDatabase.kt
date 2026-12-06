package com.SohamProject.mysplits

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Dao
interface SplitDao {

    @Query("SELECT * FROM expense_payers WHERE expenseId = :expenseId")
    suspend fun getPayersForExpenseSync(expenseId: Int): List<ExpensePayer>
 
    @Query("SELECT * FROM `groups`")
    suspend fun getAllGroupsSync(): List<Group>
 
    @Query("SELECT * FROM `groups` WHERE id = :groupId LIMIT 1")
    suspend fun getGroupByIdSync(groupId: Int): Group?

    @Query("DELETE FROM members WHERE groupId = :groupId")
    suspend fun deleteMembersForGroup(groupId: Int)

    @Query("DELETE FROM expenses WHERE groupId = :groupId")
    suspend fun deleteExpensesForGroup(groupId: Int)

    @Query("SELECT * FROM `groups`")
    fun getAllGroups(): Flow<List<Group>>

    @Query("SELECT * FROM members")
    fun getAllMembers(): Flow<List<Member>>

    @Query("SELECT * FROM members")
    suspend fun getAllMembersSync(): List<Member>

    @Query("SELECT * FROM members WHERE personId = :personId")
    suspend fun getMembersByPersonIdSync(personId: String): List<Member>

    @Query("SELECT * FROM members WHERE name = :memberName LIMIT 1")
    suspend fun getMemberByNameSync(memberName: String?): Member?

    @Query("SELECT * FROM `groups` WHERE id = :groupId")
    fun getGroupById(groupId: Int): Flow<Group?>

    @Insert
    suspend fun insertGroup(group: Group): Long

    @Query("SELECT expense_shares.* FROM expense_shares INNER JOIN expenses ON expense_shares.expenseId = expenses.id WHERE expenses.groupId = :groupId")
    fun getGroupSharesFlow(groupId: Int): Flow<List<ExpenseShare>>

    @Query("SELECT * FROM members WHERE groupId = :groupId ORDER BY id ASC")
    fun getMembersForGroup(groupId: Int): Flow<List<Member>>

    @Insert
    suspend fun insertMember(member: Member): Long

    @Transaction
    @Query("SELECT * FROM expenses WHERE groupId = :groupId")
    fun getExpensesWithPayersForGroup(groupId: Int): Flow<List<ExpenseWithPayers>>

    @Query("SELECT * FROM expenses WHERE groupId = :groupId")
    fun getExpensesForGroup(groupId: Int): Flow<List<Expense>>

    @Insert
    suspend fun insertExpense(expense: Expense): Long

    @Insert
    suspend fun insertShares(shares: List<ExpenseShare>)

    @Query("""
        SELECT expense_shares.* FROM expense_shares
        INNER JOIN expenses ON expense_shares.expenseId = expenses.id 
        WHERE expenses.groupId = :groupId
    """)
    suspend fun getAllGroupShares(groupId: Int): List<ExpenseShare>

    @Insert
    suspend fun insertPayers(payers: List<ExpensePayer>)

    @Query("SELECT * FROM expense_payers WHERE expenseId = :expenseId")
    suspend fun getPayersForExpense(expenseId: Int): List<ExpensePayer>

    @Query("""
        SELECT expense_payers.* FROM expense_payers
        INNER JOIN expenses ON expense_payers.expenseId = expenses.id 
        WHERE expenses.groupId = :groupId
    """)
    suspend fun getAllGroupPayers(groupId: Int): List<ExpensePayer>

    @Query("SELECT * FROM expense_payers WHERE expenseId IN (SELECT id FROM expenses WHERE groupId = :groupId)")
    fun getPayersForGroupFlow(groupId: Int): Flow<List<ExpensePayer>>

    @Query("SELECT * FROM expense_payers WHERE expenseId IN (SELECT id FROM expenses)")
    fun getAllPayersFlow(): Flow<List<ExpensePayer>>

    @Query("SELECT * FROM expenses ORDER BY date DESC")
    fun getAllExpensesFlow(): Flow<List<Expense>>

    @Query("SELECT * FROM expense_shares WHERE expenseId IN (SELECT id FROM expenses)")
    fun getAllSharesFlow(): Flow<List<ExpenseShare>>

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun deleteExpense(expenseId: Int)

    @Query("SELECT * FROM expense_shares WHERE expenseId = :expenseId")
    suspend fun getSharesForExpenseSync(expenseId: Int): List<ExpenseShare>

    @Query("SELECT * FROM members WHERE groupId = :groupId ORDER BY id ASC")
    suspend fun getMembersForGroupSync(groupId: Int): List<Member>

    @Query("SELECT * FROM expenses WHERE groupId = :groupId")
    suspend fun getExpensesForGroupSync(groupId: Int): List<Expense>

    @Delete
    suspend fun deleteGroup(group: Group)

    @Delete
    suspend fun deleteMember(member: Member)

    @Update
    suspend fun updateGroup(group: Group)

    @Update
    suspend fun updateMember(member: Member)

    @Insert
    suspend fun insertActivityLog(log: ActivityLog): Long

    @Query("SELECT * FROM activity_log WHERE groupId = :groupId ORDER BY timestamp DESC")
    fun getActivityLogsForGroup(groupId: Int): Flow<List<ActivityLog>>

    @Query("SELECT * FROM activity_log ORDER BY timestamp DESC")
    fun getAllActivityLogs(): Flow<List<ActivityLog>>
}

@Database(
    entities = [Group::class, Member::class, Expense::class, ExpensePayer::class, ExpenseShare::class, ActivityLog::class],
    version = 6
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun splitDao(): SplitDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE `groups` ADD COLUMN `joinCode` TEXT DEFAULT NULL"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE `members` ADD COLUMN `personId` TEXT NOT NULL DEFAULT ''"
                )
                database.execSQL(
                    "UPDATE `members` SET `personId` = " +
                        "CASE WHEN trim(`name`) = '' THEN 'p_friend' " +
                        "ELSE 'p_' || lower(trim(`name`)) END"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS `activity_log` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `groupId` INTEGER NOT NULL,
                        `type` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `actorMemberId` INTEGER,
                        `expenseId` INTEGER,
                        `oldDescription` TEXT,
                        `oldAmount` REAL,
                        `newDescription` TEXT,
                        `newAmount` REAL,
                        `currency` TEXT,
                        `memberName` TEXT
                    )
                """.trimIndent())
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_activity_log_groupId_timestamp` ON `activity_log` (`groupId`, `timestamp`)"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Make groupId nullable in members table by recreating the table
                database.execSQL("""
                    CREATE TABLE `members_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `groupId` INTEGER,
                        `name` TEXT NOT NULL,
                        `defaultWeight` REAL NOT NULL DEFAULT 1.0,
                        `personId` TEXT NOT NULL DEFAULT '',
                        FOREIGN KEY(`groupId`) REFERENCES `groups`(`id`) ON DELETE SET NULL
                    )
                """.trimIndent())
                database.execSQL("""
                    INSERT INTO `members_new` (`id`, `groupId`, `name`, `defaultWeight`, `personId`)
                    SELECT `id`, `groupId`, `name`, `defaultWeight`, `personId` FROM `members`
                """.trimIndent())
                database.execSQL("DROP TABLE `members`")
                database.execSQL("ALTER TABLE `members_new` RENAME TO `members`")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Recreate activity_log table with correct schema for actorMemberId nullable
                database.execSQL("""
                    CREATE TABLE `activity_log_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `groupId` INTEGER NOT NULL,
                        `type` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `actorMemberId` INTEGER,
                        `expenseId` INTEGER,
                        `oldDescription` TEXT,
                        `oldAmount` REAL,
                        `newDescription` TEXT,
                        `newAmount` REAL,
                        `currency` TEXT,
                        `memberName` TEXT
                    )
                """.trimIndent())
                database.execSQL("""
                    INSERT INTO `activity_log_new` (`id`, `groupId`, `type`, `timestamp`, `actorMemberId`, `expenseId`, `oldDescription`, `oldAmount`, `newDescription`, `newAmount`, `currency`, `memberName`)
                    SELECT `id`, `groupId`, `type`, `timestamp`, `actorMemberId`, `expenseId`, `oldDescription`, `oldAmount`, `newDescription`, `newAmount`, `currency`, `memberName` FROM `activity_log`
                """.trimIndent())
                database.execSQL("DROP TABLE `activity_log`")
                database.execSQL("ALTER TABLE `activity_log_new` RENAME TO `activity_log`")
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_activity_log_groupId_timestamp` ON `activity_log` (`groupId`, `timestamp`)"
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "split_database"
                )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
