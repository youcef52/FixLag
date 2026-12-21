package com.example.fixlag.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.Locale

enum class RedeemErrorCode {
    NOT_SIGNED_IN,
    INVALID_FORMAT,
    NOT_FOUND,
    INACTIVE,
    EXPIRED,
    MAX_USES_REACHED,
    ALREADY_REDEEMED,
    NETWORK_OR_PERMISSION
}

data class RedeemOutcome(
    val code: String,
    val durationDays: Int,
    val newVipExpiresAtMs: Long
)

class RedeemException(
    val errorCode: RedeemErrorCode,
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

@Keep
@IgnoreExtraProperties
data class RedeemCodeDoc(
    val durationDays: Long = 0L,
    val maxUses: Long = 0L,
    val usedCount: Long = 0L,
    val active: Boolean = false,
    val expiresAt: Timestamp? = null,
    val label: String? = null
)

@Keep
@IgnoreExtraProperties
data class CodeRedemptionDoc(
    val userId: String = "",
    val code: String = "",
    val durationDays: Long = 0L,
    val redeemedAt: Timestamp? = null,
    val expiresAt: Timestamp? = null
)

class RedeemCodeRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw RedeemException(
                RedeemErrorCode.NOT_SIGNED_IN,
                "Please sign in with Google first."
            )
    }

    /**
     * Atomically validates and redeems a promo/gift code from /redeem_codes/{codeId},
     * incrementing usedCount by 1 and recording an immutable entry at
     * /users/{uid}/redemptions/{codeId}.
     */
    suspend fun redeemCode(
        rawCode: String,
        currentActiveExpiryMs: Long
    ): Result<RedeemOutcome> {
        val normalized = rawCode.trim().uppercase(Locale.ROOT)
        if (!CODE_REGEX.matches(normalized)) {
            return Result.failure(
                RedeemException(
                    RedeemErrorCode.INVALID_FORMAT,
                    "Invalid code format."
                )
            )
        }

        val uid = try {
            requireUserId()
        } catch (e: RedeemException) {
            return Result.failure(e)
        }

        val codeRef = db.collection("redeem_codes").document(normalized)
        val redemptionRef = db.collection("users")
            .document(uid)
            .collection("redemptions")
            .document(normalized)

        return try {
            val outcome = db.runTransaction { transaction ->
                // All reads must happen before any writes in a Firestore transaction.
                val existingRedemption = transaction.get(redemptionRef)
                if (existingRedemption.exists()) {
                    throw RedeemException(
                        RedeemErrorCode.ALREADY_REDEEMED,
                        "Code already redeemed by this account."
                    )
                }

                val codeSnap = transaction.get(codeRef)
                if (!codeSnap.exists()) {
                    throw RedeemException(
                        RedeemErrorCode.NOT_FOUND,
                        "Code not found."
                    )
                }

                val doc = codeSnap.toObject(RedeemCodeDoc::class.java)
                    ?: throw RedeemException(
                        RedeemErrorCode.NOT_FOUND,
                        "Invalid code document."
                    )

                if (!doc.active) {
                    throw RedeemException(
                        RedeemErrorCode.INACTIVE,
                        "Code is currently inactive."
                    )
                }

                val nowMs = System.currentTimeMillis()
                val expiryMs = doc.expiresAt?.toDate()?.time
                if (expiryMs != null && expiryMs <= nowMs) {
                    throw RedeemException(
                        RedeemErrorCode.EXPIRED,
                        "Code has expired."
                    )
                }

                if (doc.durationDays !in 1L..365L || doc.maxUses !in 1L..100000L) {
                    throw RedeemException(
                        RedeemErrorCode.INVALID_FORMAT,
                        "Code configuration is invalid."
                    )
                }

                if (doc.usedCount >= doc.maxUses) {
                    throw RedeemException(
                        RedeemErrorCode.MAX_USES_REACHED,
                        "Code has reached its maximum usage limit."
                    )
                }

                val baseMs = maxOf(nowMs, currentActiveExpiryMs)
                val newExpiryMs = baseMs + doc.durationDays * DAY_MS

                transaction.update(codeRef, "usedCount", doc.usedCount + 1L)
                transaction.set(
                    redemptionRef,
                    mapOf(
                        "userId" to uid,
                        "code" to normalized,
                        "durationDays" to doc.durationDays,
                        "redeemedAt" to FieldValue.serverTimestamp(),
                        "expiresAt" to Timestamp(Date(newExpiryMs))
                    )
                )

                RedeemOutcome(
                    code = normalized,
                    durationDays = doc.durationDays.toInt(),
                    newVipExpiresAtMs = newExpiryMs
                )
            }.await()

            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: RedeemException) {
            Result.failure(e)
        } catch (e: FirebaseFirestoreException) {
            val nested = generateSequence<Throwable>(e) { it.cause }
                .firstOrNull { it is RedeemException } as? RedeemException
            if (nested != null) {
                Result.failure(nested)
            } else {
                handleFirestoreError(e, OperationType.WRITE, codeRef.path)
                val mapped = if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    RedeemException(RedeemErrorCode.NOT_FOUND, "Code not found.", e)
                } else {
                    RedeemException(RedeemErrorCode.NETWORK_OR_PERMISSION, e.message ?: "Redemption failed.", e)
                }
                Result.failure(mapped)
            }
        } catch (e: Exception) {
            // Firestore runTransaction can wrap our RedeemException in another exception
            val nested = generateSequence<Throwable>(e) { it.cause }
                .firstOrNull { it is RedeemException } as? RedeemException
            if (nested != null) {
                Result.failure(nested)
            } else {
                handleFirestoreError(e, OperationType.WRITE, codeRef.path)
                Result.failure(
                    RedeemException(
                        RedeemErrorCode.NETWORK_OR_PERMISSION,
                        e.message ?: "Redemption failed.",
                        e
                    )
                )
            }
        }
    }

    /**
     * Computes authoritative VIP expiry from the signed-in user's immutable redemption history
     * so stacked codes persist accurately across reinstalls or new devices.
     */
    suspend fun fetchComputedVipExpiryMs(): Result<Long> {
        val uid = try {
            requireUserId()
        } catch (e: RedeemException) {
            return Result.failure(e)
        }

        val collectionRef = db.collection("users")
            .document(uid)
            .collection("redemptions")

        return try {
            val snap = collectionRef.get().await()
            val redemptions = snap.documents
                .mapNotNull { it.toObject(CodeRedemptionDoc::class.java) }
                .filter { it.durationDays in 1L..365L && it.redeemedAt != null }
                .sortedBy { it.redeemedAt?.toDate()?.time ?: 0L }

            var runningExpiryMs = 0L
            for (item in redemptions) {
                val redeemedMs = item.redeemedAt?.toDate()?.time ?: continue
                val baseMs = maxOf(runningExpiryMs, redeemedMs)
                runningExpiryMs = baseMs + item.durationDays * DAY_MS
            }
            Result.success(runningExpiryMs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, collectionRef.path)
            Result.failure(e)
        }
    }

    companion object {
        val CODE_REGEX = Regex("^[A-Z0-9_-]{3,32}$")
        const val DAY_MS: Long = 24L * 60L * 60L * 1000L
    }
}
