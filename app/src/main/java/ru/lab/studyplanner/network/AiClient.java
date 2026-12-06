package ru.lab.studyplanner.network;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import ru.lab.studyplanner.BuildConfig;

public final class AiClient {
    private static AiApi api;

    private AiClient() {
    }

    public static AiApi get() {
        if (api == null) {
            synchronized (AiClient.class) {
                if (api == null) {
                    api = create();
                }
            }
        }
        return api;
    }

    private static AiApi create() {
        OkHttpClient.Builder builder = new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .callTimeout(130, TimeUnit.SECONDS)
                .addInterceptor(chain -> {
                    Request request = chain.request().newBuilder()
                            .header("Authorization", "Bearer " + BuildConfig.AI_API_KEY)
                            .header("Accept", "text/event-stream, application/json")
                            .build();
                    return chain.proceed(request);
                });
        if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.redactHeader("Authorization");
            logging.setLevel(HttpLoggingInterceptor.Level.BASIC);
            builder.addInterceptor(logging);
        }
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BuildConfig.AI_BASE_URL)
                .client(builder.build())
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        return retrofit.create(AiApi.class);
    }
}
