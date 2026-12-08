package com.rajat.servicehub.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.rajat.servicehub.Config
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

object Repo {
    private val db get() = FirebaseFirestore.getInstance()
    private val auth get() = FirebaseAuth.getInstance()

    val uid: String? get() = auth.currentUser?.uid
    val phone: String get() = auth.currentUser?.phoneNumber.orEmpty()

    private fun <T : Any> Query.listFlow(clazz: Class<T>): Flow<List<T>> = callbackFlow {
        val reg = addSnapshotListener { snap, _ ->
            if (snap != null) trySend(snap.toObjects(clazz))
        }
        awaitClose { reg.remove() }
    }

    // ---------------- Users ----------------
    suspend fun getUser(uid: String): AppUser? =
        db.collection("users").document(uid).get().await().toObject(AppUser::class.java)

    suspend fun createUser(uid: String, name: String, phone: String, role: String) {
        db.collection("users").document(uid).set(AppUser(uid = uid, role = role, name = name, phone = phone)).await()
        if (role == "PROVIDER") {
            val p = Provider(
                uid = uid,
                businessName = name,
                kycStatus = if (Config.AUTO_APPROVE_PROVIDERS) "APPROVED" else "PENDING"
            )
            db.collection("providers").document(uid).set(p).await()
        }
    }

    // ---------------- Categories ----------------
    suspend fun getCategories(): List<Category> =
        db.collection("categories").get().await().toObjects(Category::class.java)
            .filter { it.active }.sortedBy { it.order }

    suspend fun seedCategories() {
        val items = listOf(
            "Plumber" to "plumber", "Electrician" to "electrician", "AC repair" to "ac",
            "Salon" to "salon", "Tutor" to "tutor", "Cleaning" to "cleaning"
        )
        val batch = db.batch()
        items.forEachIndexed { i, (name, icon) ->
            batch.set(db.collection("categories").document(), Category(name = name, icon = icon, order = i))
        }
        batch.commit().await()
    }

    // ---------------- Providers ----------------
    suspend fun getApprovedProviders(): List<Provider> =
        db.collection("providers").whereEqualTo("kycStatus", "APPROVED").get().await()
            .toObjects(Provider::class.java).sortedByDescending { it.ratingAvg }

    suspend fun getProvidersByCategory(categoryId: String): List<Provider> =
        db.collection("providers").whereArrayContains("categoryIds", categoryId).get().await()
            .toObjects(Provider::class.java).filter { it.kycStatus == "APPROVED" }
            .sortedByDescending { it.ratingAvg }

    suspend fun getProvider(uid: String): Provider? =
        db.collection("providers").document(uid).get().await().toObject(Provider::class.java)

    fun providerFlow(uid: String): Flow<Provider?> = callbackFlow {
        val reg = db.collection("providers").document(uid).addSnapshotListener { s, _ ->
            trySend(s?.toObject(Provider::class.java))
        }
        awaitClose { reg.remove() }
    }

    suspend fun setOnline(uid: String, online: Boolean) {
        db.collection("providers").document(uid).update("online", online).await()
    }

    suspend fun updateProviderProfile(uid: String, businessName: String, bio: String, city: String) {
        db.collection("providers").document(uid)
            .update(mapOf("businessName" to businessName, "bio" to bio, "city" to city)).await()
    }

    // ---------------- Services ----------------
    suspend fun getServices(providerId: String): List<Service> =
        db.collection("services").whereEqualTo("providerId", providerId).get().await()
            .toObjects(Service::class.java).filter { it.active }

    suspend fun getService(id: String): Service? =
        db.collection("services").document(id).get().await().toObject(Service::class.java)

    fun ownServicesFlow(providerId: String): Flow<List<Service>> =
        db.collection("services").whereEqualTo("providerId", providerId).listFlow(Service::class.java)

    suspend fun addService(s: Service) {
        db.collection("services").add(s).await()
        db.collection("providers").document(s.providerId)
            .update("categoryIds", FieldValue.arrayUnion(s.categoryId)).await()
    }

    suspend fun deleteService(id: String) {
        db.collection("services").document(id).delete().await()
    }

    // ---------------- Bookings ----------------
    suspend fun createBooking(b: Booking): String {
        val ref = db.collection("bookings").document()
        ref.set(b).await()
        return ref.id
    }

    fun bookingFlow(id: String): Flow<Booking?> = callbackFlow {
        val reg = db.collection("bookings").document(id).addSnapshotListener { s, _ ->
            trySend(s?.toObject(Booking::class.java))
        }
        awaitClose { reg.remove() }
    }

    fun customerBookings(uid: String): Flow<List<Booking>> =
        kotlinx.coroutines.flow.flow {
            db.collection("bookings").whereEqualTo("customerId", uid).listFlow(Booking::class.java)
                .collect { emit(it.sortedByDescending { b -> b.createdAt }) }
        }

    fun providerBookings(uid: String): Flow<List<Booking>> =
        kotlinx.coroutines.flow.flow {
            db.collection("bookings").whereEqualTo("providerId", uid).listFlow(Booking::class.java)
                .collect { emit(it.sortedByDescending { b -> b.createdAt }) }
        }

    suspend fun updateStatus(b: Booking, status: String) {
        val data = mutableMapOf<String, Any>("status" to status)
        if (status == Status.COMPLETED) data["completedAt"] = Timestamp.now()
        db.collection("bookings").document(b.id).update(data).await()
        if (status == Status.COMPLETED) {
            // NOTE: production me ye Cloud Function se karo
            db.collection("providers").document(b.providerId)
                .update("walletBalance", FieldValue.increment(b.price - b.commission)).await()
        }
    }

    suspend fun cancelBooking(id: String, reason: String) {
        db.collection("bookings").document(id)
            .update(mapOf("status" to Status.CANCELLED, "cancelReason" to reason)).await()
    }

    // ---------------- Reviews ----------------
    suspend fun getReviews(providerId: String): List<Review> =
        db.collection("reviews").whereEqualTo("providerId", providerId).get().await()
            .toObjects(Review::class.java).sortedByDescending { it.createdAt }

    suspend fun addReview(r: Review) {
        db.runTransaction { tx ->
            val pRef = db.collection("providers").document(r.providerId)
            val p = tx.get(pRef).toObject(Provider::class.java) ?: Provider()
            val count = p.ratingCount + 1
            val avg = (p.ratingAvg * p.ratingCount + r.rating) / count
            tx.set(db.collection("reviews").document(), r)
            tx.update(pRef, mapOf("ratingAvg" to avg, "ratingCount" to count))
            tx.update(db.collection("bookings").document(r.bookingId), "reviewed", true)
            null
        }.await()
    }
}
