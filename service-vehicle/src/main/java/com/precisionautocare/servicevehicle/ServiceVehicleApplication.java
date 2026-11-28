
package com.precisionautocare.servicevehicle;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class ServiceVehicleApplication {

    public static void main(String[] args) {
        SpringApplication.run(ServiceVehicleApplication.class, args);
    }
}
