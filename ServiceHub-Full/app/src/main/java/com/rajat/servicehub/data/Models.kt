package com.rajat.servicehub.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

object Status {
    const val REQUESTED = "REQUESTED"
    const val ACCEPTED = "ACCEPTED"
    const val ON_THE_WAY = "ON_THE_WAY"
    const val STARTED = "STARTED"
    const val COMPLETED = "COMPLETED"
    const val CANCELLED = "CANCELLED"
    const val REJECTED = "REJECTED"
    val flow = listOf(REQUESTED, ACCEPTED, ON_THE_WAY, STARTED, COMPLETED)
}

data class AppUser(
    @DocumentId val uid: String = "",
    val role: String = "CUSTOMER",
    val name: String = "",
    val phone: String = "",
    val blocked: Boolean = false,
    val createdAt: Timestamp = Timestamp.now()
)

data class Address(
    val label: String = "Home",
    val line1: String = "",
    val city: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0
)

data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val icon: String = "",
    val order: Int = 0,
    val active: Boolean = true
)

data class Provider(
    @DocumentId val uid: String = "",
    val businessName: String = "",
    val bio: String = "",
    val categoryIds: List<String> = emptyList(),
    val city: String = "",
    val kycStatus: String = "PENDING",
    val ratingAvg: Double = 0.0,
    val ratingCount: Int = 0,
    val online: Boolean = false,
    val walletBalance: Double = 0.0,
    val createdAt: Timestamp = Timestamp.now()
)

data class Service(
    @DocumentId val id: String = "",
    val providerId: String = "",
    val providerName: String = "",
    val categoryId: String = "",
    val title: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val active: Boolean = true,
    val createdAt: Timestamp = Timestamp.now()
)

data class Booking(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val providerId: String = "",
    val providerName: String = "",
    val serviceId: String = "",
    val serviceTitle: String = "",
    val address: Address = Address(),
    val scheduledAt: Timestamp = Timestamp.now(),
    val status: String = Status.REQUESTED,
    val price: Double = 0.0,
    val commission: Double = 0.0,
    val paymentMode: String = "COD",
    val notes: String = "",
    val cancelReason: String? = null,
    val reviewed: Boolean = false,
    val createdAt: Timestamp = Timestamp.now(),
    val completedAt: Timestamp? = null
)

data class Review(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val providerId: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val createdAt: Timestamp = Timestamp.now()
)
