package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DestinyDao {
    @Query("SELECT * FROM birth_profiles ORDER BY updatedAt DESC")
    fun observeBirthProfiles(): Flow<List<BirthProfileEntity>>

    @Query("SELECT * FROM birth_profiles WHERE id = :id LIMIT 1")
    suspend fun getBirthProfileById(id: Long): BirthProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBirthProfile(entity: BirthProfileEntity): Long

    @Update
    suspend fun updateBirthProfile(entity: BirthProfileEntity)

    @Query("DELETE FROM birth_profiles WHERE id = :id")
    suspend fun deleteBirthProfileById(id: Long)

    @Query("SELECT * FROM analysis_records ORDER BY createdAt DESC")
    fun observeAnalysisRecords(): Flow<List<AnalysisRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalysisRecord(entity: AnalysisRecordEntity): Long

    @Query("DELETE FROM analysis_records WHERE id = :id")
    suspend fun deleteAnalysisRecordById(id: Long)

    @Query("SELECT unlockKey FROM unlocked_readings")
    fun observeUnlockedKeys(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnlockedKey(entity: UnlockedReadingEntity)

    @Query("DELETE FROM unlocked_readings")
    suspend fun clearAllUnlockedKeys()

    @Query("SELECT * FROM payment_orders ORDER BY createdAt DESC LIMIT 50")
    fun observePaymentOrders(): Flow<List<PaymentOrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaymentOrder(entity: PaymentOrderEntity): Long
}
