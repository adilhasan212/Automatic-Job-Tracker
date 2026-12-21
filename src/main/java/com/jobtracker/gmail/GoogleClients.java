package com.jobtracker.gmail;

import com.google.api.client.http.HttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class GoogleClients {

    @Bean
    HttpTransport googleHttpTransport() {
        return new NetHttpTransport();
    }

    @Bean
    JsonFactory googleJsonFactory() {
        return GsonFactory.getDefaultInstance();
    }
}
