package com.techenglish.app.core.integrity

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import java.lang.reflect.Proxy
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Provides Google Play Integrity tokens bound to a single-use server nonce (A-01, S-05).
 */
interface PlayIntegrityTokenProvider {
    suspend fun requestIntegrityToken(nonce: String): String?
}

/**
 * Reflection-based adapter over `com.google.android.play.core.integrity.IntegrityManagerFactory`
 * so `:app` builds cleanly offline without requiring the Play Integrity Maven artifact at compile time,
 * while invoking the real Play Integrity API on devices that ship it and gracefully returning `null`
 * in debug/Robolectric/standalone environments where Play Services are unavailable.
 */
@Singleton
class DefaultPlayIntegrityTokenProvider @Inject constructor(
    @ApplicationContext private val context: Context
) : PlayIntegrityTokenProvider {

    override suspend fun requestIntegrityToken(nonce: String): String? {
        if (nonce.isBlank()) return null
        return try {
            val factoryClass = Class.forName("com.google.android.play.core.integrity.IntegrityManagerFactory")
            val createMethod = factoryClass.getMethod("create", Context::class.java)
            val integrityManager = createMethod.invoke(null, context) ?: return null

            val requestClass = Class.forName("com.google.android.play.core.integrity.IntegrityTokenRequest")
            val builderMethod = requestClass.getMethod("builder")
            val builder = builderMethod.invoke(null) ?: return null
            val setNonceMethod = builder.javaClass.getMethod("setNonce", String::class.java)
            setNonceMethod.invoke(builder, nonce)
            val buildMethod = builder.javaClass.getMethod("build")
            val tokenRequest = buildMethod.invoke(builder) ?: return null

            val requestTokenMethod = integrityManager.javaClass.getMethod("requestIntegrityToken", requestClass)
            val task = requestTokenMethod.invoke(integrityManager, tokenRequest) ?: return null
            awaitPlayTaskToken(task)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }
    }

    private suspend fun awaitPlayTaskToken(task: Any): String? = suspendCancellableCoroutine { cont ->
        try {
            val onSuccessClass = Class.forName("com.google.android.gms.tasks.OnSuccessListener")
            val onFailureClass = Class.forName("com.google.android.gms.tasks.OnFailureListener")

            val successProxy = Proxy.newProxyInstance(
                onSuccessClass.classLoader,
                arrayOf(onSuccessClass)
            ) { _, method, args ->
                if (method.name == "onSuccess" && cont.isActive) {
                    val response = args?.firstOrNull()
                    val token = runCatching {
                        response?.javaClass?.getMethod("token")?.invoke(response) as? String
                    }.getOrNull()
                    cont.resume(token?.takeIf { it.isNotBlank() })
                }
                null
            }

            val failureProxy = Proxy.newProxyInstance(
                onFailureClass.classLoader,
                arrayOf(onFailureClass)
            ) { _, method, _ ->
                if (method.name == "onFailure" && cont.isActive) {
                    cont.resume(null)
                }
                null
            }

            task.javaClass.getMethod("addOnSuccessListener", onSuccessClass).invoke(task, successProxy)
            task.javaClass.getMethod("addOnFailureListener", onFailureClass).invoke(task, failureProxy)
        } catch (_: Throwable) {
            if (cont.isActive) cont.resume(null)
        }
    }
}
