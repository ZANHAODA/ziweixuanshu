package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.AnalysisRecord
import com.example.data.model.BirthProfile
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentOrder

@Entity(tableName = "birth_profiles")
data class BirthProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val gender: String,
    val birthYear: Int,
    val birthMonth: Int,
    val birthDay: Int,
    val birthHour: Int,
    val birthMinute: Int,
    val birthPlace: String,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long,
) {
    fun toModel(): BirthProfile = BirthProfile(
        id = id.toString(),
        name = name,
        gender = gender,
        birthYear = birthYear.toLong(),
        birthMonth = birthMonth.toLong(),
        birthDay = birthDay.toLong(),
        birthHour = birthHour.toLong(),
        birthMinute = birthMinute.toLong(),
        birthPlace = birthPlace,
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

@Entity(tableName = "analysis_records")
data class AnalysisRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: String,
    val profileName: String,
    val analysisType: String,
    val targetYear: Int,
    val summary: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
) {
    fun toModel(): AnalysisRecord = AnalysisRecord(
        id = id.toString(),
        profileId = profileId,
        profileName = profileName,
        analysisType = analysisType,
        targetYear = targetYear.toLong(),
        summary = summary,
        content = content,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

@Entity(tableName = "unlocked_readings")
data class UnlockedReadingEntity(
    @PrimaryKey val unlockKey: String,
    val unlockedAt: Long,
)

@Entity(tableName = "payment_orders")
data class PaymentOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderNo: String,
    val unlockKey: String,
    val profileName: String,
    val productTitle: String,
    val amountYuan: String,
    val paymentMethod: String,
    val payerNote: String,
    val createdAt: Long,
) {
    fun toModel(): PaymentOrder = PaymentOrder(
        id = id,
        orderNo = orderNo,
        unlockKey = unlockKey,
        profileName = profileName,
        productTitle = productTitle,
        amountYuan = amountYuan,
        paymentMethod = PaymentMethod.fromString(paymentMethod),
        payerNote = payerNote,
        createdAt = createdAt,
    )
}
