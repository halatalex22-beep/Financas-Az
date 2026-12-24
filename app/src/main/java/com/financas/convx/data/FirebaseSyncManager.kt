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
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Integração Firebase Auth (Google Sign-In) + Firestore Enterprise (financas-az-db).
 * Mantém o app 100% offline-first (SharedPreferences) com sincronização automática na nuvem.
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
     * Baixa o snapshot /users/{uid}/snapshots/latest se existir.
     * Retorna true se restaurou dados da nuvem, false se ainda não havia backup (e envia o local).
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
                    val imported = storage.importAllFromJson(payloadJson)
                    if (imported) {
                        storage.setLastCloudSyncMillis(System.currentTimeMillis())
                    }
                    imported
                } else {
                    if (pushIfMissing) {
                        pushBackup(storage)
                    }
                    false
                }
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
