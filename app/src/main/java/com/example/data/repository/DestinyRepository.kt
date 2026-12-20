package com.example.data.repository

import com.example.data.local.AnalysisRecordEntity
import com.example.data.local.BirthProfileEntity
import com.example.data.local.DestinyDao
import com.example.data.local.PaymentOrderEntity
import com.example.data.local.UnlockedReadingEntity
import com.example.data.model.AnalysisRecord
import com.example.data.model.AnalysisType
import com.example.data.model.BirthProfile
import com.example.data.model.Gender
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DestinyRepository(
    private val dao: DestinyDao,
) {
    fun observeBirthProfiles(): Flow<List<BirthProfile>> =
        dao.observeBirthProfiles().map { list -> list.map { it.toModel() } }

    suspend fun createBirthProfile(
        name: String,
        gender: Gender,
        birthYear: Int,
        birthMonth: Int,
        birthDay: Int,
        birthHour: Int,
        birthMinute: Int,
        birthPlace: String,
        notes: String,
    ): Result<String> = runCatching {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty() && trimmedName.length <= 60) { "命主姓名需在 1-60 字以内" }
        val now = System.currentTimeMillis()
        val id = dao.insertBirthProfile(
            BirthProfileEntity(
                name = trimmedName,
                gender = gender.name,
                birthYear = birthYear.coerceIn(1900, 2100),
                birthMonth = birthMonth.coerceIn(1, 12),
                birthDay = birthDay.coerceIn(1, 31),
                birthHour = birthHour.coerceIn(0, 23),
                birthMinute = birthMinute.coerceIn(0, 59),
                birthPlace = birthPlace.trim().take(80),
                notes = notes.trim().take(300),
                createdAt = now,
                updatedAt = now,
            )
        )
        id.toString()
    }

    suspend fun updateBirthProfile(
        profileId: String,
        name: String,
        gender: Gender,
        birthYear: Int,
        birthMonth: Int,
        birthDay: Int,
        birthHour: Int,
        birthMinute: Int,
        birthPlace: String,
        notes: String,
    ): Result<Unit> = runCatching {
        val numericId = profileId.toLongOrNull() ?: error("无效的命例编号")
        val existing = dao.getBirthProfileById(numericId) ?: error("未找到该命例档案")
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty() && trimmedName.length <= 60) { "命主姓名需在 1-60 字以内" }
        dao.updateBirthProfile(
            existing.copy(
                name = trimmedName,
                gender = gender.name,
                birthYear = birthYear.coerceIn(1900, 2100),
                birthMonth = birthMonth.coerceIn(1, 12),
                birthDay = birthDay.coerceIn(1, 31),
                birthHour = birthHour.coerceIn(0, 23),
                birthMinute = birthMinute.coerceIn(0, 59),
                birthPlace = birthPlace.trim().take(80),
                notes = notes.trim().take(300),
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deleteBirthProfile(profileId: String): Result<Unit> = runCatching {
        val numericId = profileId.toLongOrNull() ?: return@runCatching
        dao.deleteBirthProfileById(numericId)
    }

    fun observeAnalysisRecords(): Flow<List<AnalysisRecord>> =
        dao.observeAnalysisRecords().map { list -> list.map { it.toModel() } }

    suspend fun saveAnalysisRecord(
        profileId: String,
        profileName: String,
        analysisType: AnalysisType,
        targetYear: Int,
        summary: String,
        content: String,
    ): Result<String> = runCatching {
        val now = System.currentTimeMillis()
        val id = dao.insertAnalysisRecord(
            AnalysisRecordEntity(
                profileId = profileId,
                profileName = profileName.trim().take(60),
                analysisType = analysisType.name,
                targetYear = targetYear.coerceIn(1900, 2100),
                summary = summary.trim().take(240),
                content = content.trim(),
                createdAt = now,
                updatedAt = now,
            )
        )
        id.toString()
    }

    suspend fun deleteAnalysisRecord(recordId: String): Result<Unit> = runCatching {
        val numericId = recordId.toLongOrNull() ?: return@runCatching
        dao.deleteAnalysisRecordById(numericId)
    }

    fun observeUnlockedKeys(): Flow<Set<String>> =
        dao.observeUnlockedKeys().map { it.toSet() }

    suspend fun recordPaymentAndUnlock(
        orderNo: String,
        unlockKey: String,
        profileName: String,
        productTitle: String,
        amountYuan: String,
        paymentMethod: PaymentMethod,
        payerNote: String,
    ): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        dao.insertUnlockedKey(
            UnlockedReadingEntity(
                unlockKey = unlockKey,
                unlockedAt = now,
            )
        )
        dao.insertPaymentOrder(
            PaymentOrderEntity(
                orderNo = orderNo,
                unlockKey = unlockKey,
                profileName = profileName.take(60),
                productTitle = productTitle.take(80),
                amountYuan = amountYuan,
                paymentMethod = paymentMethod.name,
                payerNote = payerNote.trim().take(80),
                createdAt = now,
            )
        )
    }

    suspend fun clearAllLocalUnlocks(): Result<Unit> = runCatching {
        dao.clearAllUnlockedKeys()
    }

    fun observePaymentOrders(): Flow<List<PaymentOrder>> =
        dao.observePaymentOrders().map { list -> list.map { it.toModel() } }
}
