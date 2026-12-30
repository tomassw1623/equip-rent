package com.example.equiprent;

import com.example.equiprent.service.EquipmentService;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

@SpringBootApplication
public class EquipRentApplication {
    public static void main(String[] args) {
        SpringApplication.run(EquipRentApplication.class, args);
    }

    @Bean
    ApplicationRunner createFirstAdmin(EquipmentService service, Environment env) {
        return args -> service.createFirstAdmin(env.getProperty("EQUIP_RENT_ADMIN_PASSWORD"));
    }
}
