package com.example.data.repository

import com.example.data.database.CalculatorDao
import com.example.data.database.FormulaEntity
import com.example.data.database.HistoryEntity
import kotlinx.coroutines.flow.Flow

class CalculatorRepository(private val dao: CalculatorDao) {
    val allHistory: Flow<List<HistoryEntity>> = dao.getAllHistory()
    val allFormulas: Flow<List<FormulaEntity>> = dao.getAllFormulas()

    suspend fun insertHistory(item: HistoryEntity) {
        dao.insertHistory(item)
    }

    suspend fun updateHistory(item: HistoryEntity) {
        dao.updateHistory(item)
    }

    suspend fun deleteHistory(item: HistoryEntity) {
        dao.deleteHistory(item)
    }

    suspend fun clearAllHistory() {
        dao.clearAllHistory()
    }

    suspend fun insertFormula(item: FormulaEntity) {
        dao.insertFormula(item)
    }

    suspend fun updateFormula(item: FormulaEntity) {
        dao.updateFormula(item)
    }

    suspend fun deleteFormula(item: FormulaEntity) {
        dao.deleteFormula(item)
    }
}
