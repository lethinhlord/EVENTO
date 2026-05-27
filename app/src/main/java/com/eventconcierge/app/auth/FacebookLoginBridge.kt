package com.eventconcierge.app.auth

import android.app.Activity
import android.content.Intent
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult

object FacebookLoginBridge {
    private val callbackManager: CallbackManager = CallbackManager.Factory.create()
    private var callbackRegistered = false
    private var successHandler: ((String) -> Unit)? = null
    private var errorHandler: ((String) -> Unit)? = null

    fun register(
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        successHandler = onSuccess
        errorHandler = onError
        if (callbackRegistered) return
        LoginManager.getInstance().registerCallback(
            callbackManager,
            object : FacebookCallback<LoginResult> {
                override fun onSuccess(result: LoginResult) {
                    val accessToken = result.accessToken?.token
                    if (accessToken.isNullOrBlank()) {
                        errorHandler?.invoke("Facebook didn't return an access token.")
                    } else {
                        successHandler?.invoke(accessToken)
                    }
                }

                override fun onCancel() {
                    errorHandler?.invoke("Facebook sign-in was canceled.")
                }

                override fun onError(error: FacebookException) {
                    errorHandler?.invoke(error.message ?: "Facebook sign-in failed.")
                }
            },
        )
        callbackRegistered = true
    }

    fun start(activity: Activity) {
        LoginManager.getInstance().logInWithReadPermissions(
            activity,
            listOf("public_profile", "email"),
        )
    }

    fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?): Boolean =
        callbackManager.onActivityResult(requestCode, resultCode, data)
}
