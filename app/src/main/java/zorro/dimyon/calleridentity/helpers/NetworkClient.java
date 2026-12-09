package zorro.dimyon.calleridentity.helpers;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;

/**
 * One shared OkHttpClient for the whole app. Creating a client per request wastes sockets and
 * threads, and short timeouts matter here: a call can only be screened for a few seconds.
 */
public final class NetworkClient {

    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .callTimeout(8, TimeUnit.SECONDS)
            .build();

    private NetworkClient() {
    }

    public static OkHttpClient get() {
        return CLIENT;
    }
}
