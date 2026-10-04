package com.rentzy.finance_impl.data

import com.rentzy.database.dao.CategoryTotalRow
import com.rentzy.database.dao.ExpenseDao
import com.rentzy.database.dao.PaymentDao
import com.rentzy.database.dao.PaymentLedgerRow
import com.rentzy.database.dao.PropertyDao
import com.rentzy.database.entity.ExpenseEntity
import com.rentzy.database.entity.PaymentEntity
import com.rentzy.database.entity.PropertyEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

private fun notUsed(): Nothing = throw UnsupportedOperationException("not used in this test")

class FakeExpenseDao(
    monthExpenses: List<ExpenseEntity> = emptyList(),
    stored: List<ExpenseEntity> = emptyList(),
    private val expenseTotal: Double = 0.0,
    private val propertyExpenseTotal: Double = 0.0,
    private val categoryTotals: List<CategoryTotalRow> = emptyList(),
    private val propertyCategoryTotals: List<CategoryTotalRow> = emptyList(),
) : ExpenseDao {
    val upserts = mutableListOf<ExpenseEntity>()
    val deletes = mutableListOf<ExpenseEntity>()
    private val byId = stored.associateBy { it.id }.toMutableMap()
    private val betweenFlow = MutableStateFlow(monthExpenses)

    override suspend fun upsert(expense: ExpenseEntity): Long {
        upserts += expense
        return (upserts.size).toLong()
    }
    override fun observeBetween(start: String, end: String): Flow<List<ExpenseEntity>> = betweenFlow
    override suspend fun totalExpenseBetween(start: String, end: String): Double = expenseTotal
    override suspend fun totalExpenseBetweenForProperty(start: String, end: String, propertyId: Long): Double =
        propertyExpenseTotal
    override suspend fun categoryTotalsBetween(start: String, end: String): List<CategoryTotalRow> = categoryTotals
    override suspend fun categoryTotalsBetweenForProperty(
        start: String, end: String, propertyId: Long,
    ): List<CategoryTotalRow> = propertyCategoryTotals

    override suspend fun getById(id: Long): ExpenseEntity? = byId[id]
    override suspend fun delete(expense: ExpenseEntity) { deletes += expense; byId.remove(expense.id) }

    override fun observeAll(): Flow<List<ExpenseEntity>> = notUsed()
    override fun observeByProperty(propertyId: Long): Flow<List<ExpenseEntity>> = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakePaymentDao(
    private val income: Double = 0.0,
    private val propertyIncome: Double = 0.0,
    private val ledger: List<PaymentLedgerRow> = emptyList(),
    private val propertyLedger: List<PaymentLedgerRow> = emptyList(),
) : PaymentDao {
    override suspend fun totalIncomeBetween(start: String, end: String): Double = income
    override suspend fun totalIncomeBetweenForProperty(start: String, end: String, propertyId: Long): Double =
        propertyIncome
    override suspend fun ledgerBetween(start: String, end: String): List<PaymentLedgerRow> = ledger
    override suspend fun ledgerBetweenForProperty(start: String, end: String, propertyId: Long): List<PaymentLedgerRow> =
        propertyLedger

    override suspend fun upsert(payment: PaymentEntity): Long = notUsed()
    override suspend fun totalPaidForBill(billId: Long): Double = notUsed()
    override fun observeByBill(billId: Long): Flow<List<PaymentEntity>> = notUsed()
    override fun observeAll(): Flow<List<PaymentEntity>> = notUsed()
    override suspend fun getById(id: Long): PaymentEntity? = notUsed()
    override suspend fun delete(payment: PaymentEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakePropertyDao(
    properties: List<PropertyEntity> = emptyList(),
) : PropertyDao {
    private val allFlow = MutableStateFlow(properties)
    override fun observeAll(): Flow<List<PropertyEntity>> = allFlow
    override suspend fun getById(id: Long): PropertyEntity? = allFlow.value.firstOrNull { it.id == id }

    override suspend fun upsert(property: PropertyEntity): Long = notUsed()
    override suspend fun delete(property: PropertyEntity) = notUsed()
    override suspend fun count(): Int = notUsed()
    override suspend fun deleteAll() = notUsed()
}
