package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CalculatorDao {
    // --- History Queries ---
    @Query("SELECT * FROM calculation_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: HistoryEntity)

    @Update
    suspend fun updateHistory(item: HistoryEntity)

    @Delete
    suspend fun deleteHistory(item: HistoryEntity)

    @Query("DELETE FROM calculation_history")
    suspend fun clearAllHistory()

    // --- Saved Formulas Queries ---
    @Query("SELECT * FROM saved_formulas ORDER BY timestamp DESC")
    fun getAllFormulas(): Flow<List<FormulaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFormula(item: FormulaEntity)

    @Update
    suspend fun updateFormula(item: FormulaEntity)

    @Delete
    suspend fun deleteFormula(item: FormulaEntity)
}
