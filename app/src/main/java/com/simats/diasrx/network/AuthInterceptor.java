package com.simats.diasrx.network;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public class AuthInterceptor implements Interceptor {
    private SessionManager sessionManager;

    public AuthInterceptor(SessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request.Builder requestBuilder = chain.request().newBuilder();

        String token = sessionManager.getToken();
        if (token != null && !token.isEmpty()) {
            requestBuilder.addHeader("Authorization", "Bearer " + token);
            android.util.Log.d("TOKEN_CHECK", "Sending token: " + token);
        }
        else {
            android.util.Log.d("TOKEN_CHECK", "No token found in session");
        }

        return chain.proceed(requestBuilder.build());
    }
}
