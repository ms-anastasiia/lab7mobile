package ru.lab.studyplanner.network;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;
import retrofit2.http.Streaming;

public interface AiApi {
    @POST("chat/completions")
    Call<ChatResponse> send(@Body ChatRequest request);

    @Streaming
    @POST("chat/completions")
    Call<ResponseBody> sendStream(@Body ChatRequest request);
}
