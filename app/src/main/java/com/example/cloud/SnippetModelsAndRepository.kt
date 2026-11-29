package com.example.cloud

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

enum class SnippetCategory(val label: String) {
    GENERAL("General"),
    GREETING("Greeting"),
    AI_DRAFT("AI Draft"),
    WORK("Work");

    companion object {
        fun fromRaw(raw: String): SnippetCategory =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

@Keep
@IgnoreExtraProperties
data class SavedSnippet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = SnippetCategory.GENERAL.name,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class SnippetRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Firestore."
        }
        return uid
    }

    fun observeSnippets(userId: String): Flow<List<SavedSnippet>> {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        return db.collection("users")
            .document(userId)
            .collection("snippets")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    SavedSnippet::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedWith(
                    compareByDescending<SavedSnippet> { it.pinned }
                        .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                )
            }
    }

    suspend fun addSnippet(
        userId: String,
        title: String,
        content: String,
        category: SnippetCategory = SnippetCategory.GENERAL,
        pinned: Boolean = false
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        var docPath = "users/$userId/snippets"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(cleanTitle.length in 1..MAX_TITLE_LENGTH) {
                "Title must be 1 to $MAX_TITLE_LENGTH characters."
            }
            require(cleanContent.length in 1..MAX_CONTENT_LENGTH) {
                "Content must be 1 to $MAX_CONTENT_LENGTH characters."
            }

            val docRef = db.collection("users")
                .document(uid)
                .collection("snippets")
                .document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "content" to cleanContent,
                "category" to category.name,
                "pinned" to pinned,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSnippet(
        userId: String,
        snippetId: String,
        title: String,
        content: String,
        category: SnippetCategory,
        pinned: Boolean
    ): Result<Unit> {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        val docPath = "users/$userId/snippets/$snippetId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(snippetId.isNotBlank()) { "Snippet ID must not be blank." }
            require(cleanTitle.length in 1..MAX_TITLE_LENGTH) {
                "Title must be 1 to $MAX_TITLE_LENGTH characters."
            }
            require(cleanContent.length in 1..MAX_CONTENT_LENGTH) {
                "Content must be 1 to $MAX_CONTENT_LENGTH characters."
            }

            db.collection("users")
                .document(uid)
                .collection("snippets")
                .document(snippetId)
                .update(
                    mapOf(
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "category" to category.name,
                        "pinned" to pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSnippet(userId: String, snippetId: String): Result<Unit> {
        val docPath = "users/$userId/snippets/$snippetId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            require(snippetId.isNotBlank()) { "Snippet ID must not be blank." }

            db.collection("users")
                .document(uid)
                .collection("snippets")
                .document(snippetId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val MAX_TITLE_LENGTH = 80
        const val MAX_CONTENT_LENGTH = 1000
    }
}
