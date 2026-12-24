package com.financas.convx.data

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.financas.convx.model.SharedGoal
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.SecureRandom

/**
 * Integração Firebase Auth (Google Sign-In) + Firestore Enterprise (financas-az-db).
 * Mantém o app 100% offline-first (SharedPreferences) com sincronização inteligente por item
 * e atualização em tempo real entre dispositivos.
 */
object FirebaseSyncManager {
    const val FIRESTORE_DB_ID = "financas-az-db"
    const val WEB_CLIENT_ID = "241019547396-83siu5njcrqbcdseh4a3p7af6arbm80t.apps.googleusercontent.com"

    private val auth: FirebaseAuth?
        get() = runCatching { FirebaseAuth.getInstance() }.getOrNull()

    private val firestore: FirebaseFirestore?
        get() = runCatching {
            FirebaseFirestore.getInstance(FirebaseApp.getInstance(), FIRESTORE_DB_ID)
        }.getOrNull()

    val currentUser: FirebaseUser?
        get() = auth?.currentUser

    /**
     * Faz login com Google usando Android Credential Manager (seletor nativo do sistema),
     * com fallback automático para OAuthProvider via Custom Tabs se o dispositivo não suportar.
     */
    suspend fun signInWithGoogle(activity: Activity): Result<FirebaseUser> {
        val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase Auth indisponível"))
        return try {
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(WEB_CLIENT_ID)
                .setAutoSelectEnabled(false)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = firebaseAuth.signInWithCredential(firebaseCred).await()
                val user = authResult.user
                    ?: return Result.failure(IllegalStateException("Usuário Google não retornado"))
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("Tipo de credencial Google inesperado"))
            }
        } catch (cancelled: GetCredentialCancellationException) {
            Result.failure(cancelled)
        } catch (_: Exception) {
            // Fallback seguro via OAuthProvider (Chrome Custom Tabs)
            try {
                val provider = OAuthProvider.newBuilder("google.com").build()
                val authResult = firebaseAuth.startActivityForSignInWithProvider(activity, provider).await()
                val user = authResult.user
                    ?: return Result.failure(IllegalStateException("Usuário Google não retornado"))
                Result.success(user)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    /** Atualiza o documento /users/{uid} em conformidade com firestore.rules. */
    suspend fun syncProfile(user: FirebaseUser, settings: UserSettings): Result<Unit> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(IllegalStateException("Firestore indisponível"))
        runCatching {
            val displayName = settings.userName.ifBlank { user.displayName ?: "Minha Conta" }.take(120)
            val payload = hashMapOf<String, Any>(
                "uid" to user.uid,
                "displayName" to displayName,
                "email" to (user.email ?: settings.userEmail).take(320),
                "photoUrl" to (user.photoUrl?.toString() ?: "").take(2048),
                "tagline" to settings.userTagline.take(160),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(user.uid)
                .set(payload, SetOptions.merge())
                .await()
            Unit
        }
    }

    /** Envia o snapshot JSON completo do FinanceStorage para /users/{uid}/snapshots/latest. */
    suspend fun pushBackup(storage: FinanceStorage): Result<Unit> = withContext(Dispatchers.IO) {
        val user = currentUser ?: return@withContext Result.failure(IllegalStateException("Não conectado ao Google"))
        val db = firestore ?: return@withContext Result.failure(IllegalStateException("Firestore indisponível"))
        runCatching {
            val json = storage.exportAllToJson()
            if (json.length > 495_000) {
                error("Backup excede o limite de 500 KB.")
            }
            val payload = hashMapOf<String, Any>(
                "uid" to user.uid,
                "payloadJson" to json,
                "schemaVersion" to 1,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(user.uid)
                .collection("snapshots")
                .document("latest")
                .set(payload)
                .await()
            storage.setLastCloudSyncMillis(System.currentTimeMillis())
            Unit
        }
    }

    /**
     * Baixa o snapshot /users/{uid}/snapshots/latest e faz merge inteligente por item
     * (respeitando edições mais recentes e exclusões), depois envia o estado mesclado.
     */
    suspend fun pullBackupIfExists(storage: FinanceStorage, pushIfMissing: Boolean = true): Result<Boolean> =
        withContext(Dispatchers.IO) {
            val user = currentUser ?: return@withContext Result.failure(IllegalStateException("Não conectado ao Google"))
            val db = firestore ?: return@withContext Result.failure(IllegalStateException("Firestore indisponível"))
            runCatching {
                val snap = db.collection("users")
                    .document(user.uid)
                    .collection("snapshots")
                    .document("latest")
                    .get()
                    .await()
                val payloadJson = snap.getString("payloadJson")
                if (snap.exists() && !payloadJson.isNullOrBlank()) {
                    val changed = storage.mergeFromRemoteJson(payloadJson)
                    storage.setLastCloudSyncMillis(System.currentTimeMillis())
                    // Envia estado mesclado para garantir convergência entre dispositivos
                    pushBackup(storage)
                    changed
                } else {
                    if (pushIfMissing) {
                        pushBackup(storage)
                    }
                    false
                }
            }
        }

    /**
     * Listener em tempo real no snapshot do usuário para sincronizar mudanças vindas de outro aparelho.
     * Ignora gravações locais pendentes (hasPendingWrites) para evitar loops.
     */
    fun listenForRemoteChanges(
        storage: FinanceStorage,
        onChanged: () -> Unit
    ): ListenerRegistration? {
        val user = currentUser ?: return null
        val db = firestore ?: return null
        return db.collection("users")
            .document(user.uid)
            .collection("snapshots")
            .document("latest")
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null || !snap.exists()) return@addSnapshotListener
                if (snap.metadata.hasPendingWrites()) return@addSnapshotListener
                val payloadJson = snap.getString("payloadJson") ?: return@addSnapshotListener
                if (payloadJson.isBlank()) return@addSnapshotListener
                val changed = storage.mergeFromRemoteJson(payloadJson)
                if (changed) {
                    storage.setLastCloudSyncMillis(System.currentTimeMillis())
                    onChanged()
                }
            }
    }

    // ---------- METAS COMPARTILHADAS (/sharedGoals/{code}) ----------

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rnd = SecureRandom()
        return buildString(8) {
            repeat(8) { append(chars[rnd.nextInt(chars.length)]) }
        }
    }

    suspend fun createSharedGoal(
        name: String,
        targetAmount: Double,
        ownerName: String
    ): Result<SharedGoal> = withContext(Dispatchers.IO) {
        val user = currentUser ?: return@withContext Result.failure(IllegalStateException("Faça login com Google"))
        val db = firestore ?: return@withContext Result.failure(IllegalStateException("Firestore indisponível"))
        runCatching {
            val cleanName = name.trim().take(100)
            require(cleanName.isNotEmpty()) { "Informe o nome da meta" }
            require(targetAmount > 0.0 && targetAmount <= 1_000_000_000.0) { "Valor inválido" }
            val code = generateInviteCode()
            val cleanOwner = ownerName.trim().ifBlank { user.displayName ?: "Usuário" }.take(120)
            val payload = hashMapOf<String, Any>(
                "code" to code,
                "name" to cleanName,
                "targetAmount" to targetAmount,
                "savedAmount" to 0.0,
                "ownerId" to user.uid,
                "ownerName" to cleanOwner,
                "memberIds" to listOf(user.uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("sharedGoals").document(code).set(payload).await()
            SharedGoal(
                code = code,
                name = cleanName,
                targetAmount = targetAmount,
                savedAmount = 0.0,
                ownerId = user.uid,
                ownerName = cleanOwner,
                memberCount = 1
            )
        }
    }

    suspend fun joinSharedGoal(rawCode: String): Result<SharedGoal> = withContext(Dispatchers.IO) {
        val user = currentUser ?: return@withContext Result.failure(IllegalStateException("Faça login com Google"))
        val db = firestore ?: return@withContext Result.failure(IllegalStateException("Firestore indisponível"))
        runCatching {
            val code = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
            require(code.length in 6..12) { "Código de convite inválido" }
            val docRef = db.collection("sharedGoals").document(code)
            val snap = docRef.get().await()
            require(snap.exists()) { "Meta não encontrada com esse código" }
            @Suppress("UNCHECKED_CAST")
            val members = (snap.get("memberIds") as? List<String>).orEmpty()
            val newCount = if (user.uid in members) {
                members.size
            } else {
                require(members.size < 20) { "Limite de participantes atingido" }
                docRef.update(
                    mapOf(
                        "memberIds" to FieldValue.arrayUnion(user.uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                members.size + 1
            }
            SharedGoal(
                code = snap.getString("code") ?: code,
                name = snap.getString("name") ?: "Meta",
                targetAmount = snap.getDouble("targetAmount") ?: 0.0,
                savedAmount = snap.getDouble("savedAmount") ?: 0.0,
                ownerId = snap.getString("ownerId") ?: "",
                ownerName = snap.getString("ownerName") ?: "Criador",
                memberCount = newCount
            )
        }
    }

    suspend fun listMySharedGoals(): Result<List<SharedGoal>> = withContext(Dispatchers.IO) {
        val user = currentUser ?: return@withContext Result.failure(IllegalStateException("Faça login com Google"))
        val db = firestore ?: return@withContext Result.failure(IllegalStateException("Firestore indisponível"))
        runCatching {
            val query = db.collection("sharedGoals")
                .whereArrayContains("memberIds", user.uid)
                .get()
                .await()
            query.documents.mapNotNull { doc ->
                @Suppress("UNCHECKED_CAST")
                val members = (doc.get("memberIds") as? List<String>).orEmpty()
                SharedGoal(
                    code = doc.getString("code") ?: doc.id,
                    name = doc.getString("name") ?: return@mapNotNull null,
                    targetAmount = doc.getDouble("targetAmount") ?: 0.0,
                    savedAmount = doc.getDouble("savedAmount") ?: 0.0,
                    ownerId = doc.getString("ownerId") ?: "",
                    ownerName = doc.getString("ownerName") ?: "",
                    memberCount = members.size.coerceAtLeast(1)
                )
            }
        }
    }

    suspend fun contributeSharedGoal(code: String, newSavedAmount: Double): Result<Unit> = withContext(Dispatchers.IO) {
        if (currentUser == null) return@withContext Result.failure(IllegalStateException("Faça login com Google"))
        val db = firestore ?: return@withContext Result.failure(IllegalStateException("Firestore indisponível"))
        runCatching {
            val clamped = newSavedAmount.coerceIn(0.0, 1_000_000_000.0)
            db.collection("sharedGoals").document(code).update(
                mapOf(
                    "savedAmount" to clamped,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Unit
        }
    }

    suspend fun deleteSharedGoal(code: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (currentUser == null) return@withContext Result.failure(IllegalStateException("Faça login com Google"))
        val db = firestore ?: return@withContext Result.failure(IllegalStateException("Firestore indisponível"))
        runCatching {
            db.collection("sharedGoals").document(code).delete().await()
            Unit
        }
    }

    /** Desconecta do Firebase Auth e limpa o estado do Credential Manager. */
    suspend fun signOut(context: Context) {
        runCatching { auth?.signOut() }
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }
}
