package com.badlogic.drop;

import com.badlogic.drop.map.GameMap;
import com.badlogic.drop.map.MapParser;
import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import com.badlogic.gdx.net.HttpRequestBuilder;

public class BackendClient {

    private final String baseUrl;

    public BackendClient(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public interface MapCallback{
        void onMapReceived(GameMap map);
    }

    public void checkBackend() {

        Gdx.app.setLogLevel(Application.LOG_DEBUG);  // lets all types of logs for debugging to appear in gconsole
        Gdx.app.log("BackendClient", "CHECK STARTED");

        // 1. Create an HTTP request
        HttpRequestBuilder requestBuilder = new HttpRequestBuilder();
        // 2. Specify the request URL
        Net.HttpRequest httpRequest = requestBuilder.newRequest().method(Net.HttpMethods.GET).url(baseUrl + "/api/health").build();
        // 3. Send the request

        Gdx.app.log("BackendClient", "SENDING REQUEST");


        Gdx.net.sendHttpRequest(httpRequest, new Net.HttpResponseListener() {

            // 4. Handle the response
            @Override
            public void handleHttpResponse(Net.HttpResponse httpResponse) {
                Gdx.app.log("BackendClient", "HTTP STATUS: " + httpResponse.getStatus().getStatusCode());

                Gdx.app.log("BackendClient", "RESPONSE: " + httpResponse.getResultAsString());
            }

            @Override
            public void failed(Throwable t) {
                Gdx.app.error("BackendClient", "Could not connect to backend", t);
            }

            @Override
            public void cancelled() {
                Gdx.app.log("BackendClient", "Request cancelled");
            }
        });
    }

    public void requestMap(MapCallback callback){
        HttpRequestBuilder requestBuilder = new HttpRequestBuilder();

        Net.HttpRequest httpRequest = requestBuilder.newRequest().method(Net.HttpMethods.GET).url(baseUrl + "/api/map").build();

        Gdx.net.sendHttpRequest(httpRequest, new Net.HttpResponseListener(){

            @Override
            public void handleHttpResponse(Net.HttpResponse httpResponse){
                int status = httpResponse.getStatus().getStatusCode();

                if(status != 200){
                   Gdx.app.error("BackendClient", "Map request failed: " + status);
                   return;
                }

                String response = httpResponse.getResultAsString();

                try{
                    MapParser parser = new MapParser();
                    GameMap map = parser.parseMap(response);

                    Gdx.app.log("BackendClient", "MAP PARSED SUCCESSFULLY");

                    Gdx.app.postRunnable(() -> {
                        callback.onMapReceived(map);
                    });
                }catch(RuntimeException e){
                    Gdx.app.error("BackendClient", "Map parsing failed", e);
                }
            }

            @Override
            public void failed(Throwable t){
                Gdx.app.error("BackendClient", "Could not retrieve map", t);
            }

            @Override
            public void cancelled(){
                Gdx.app.log("BackendClient", "Map request cancelled");
            }
        });
    }
}
