package com.lims.laboratory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@EntityScan(basePackages = {"com.lims.laboratory"})
@EnableJpaRepositories(basePackages = {"com.lims.laboratory"})
public class LaboratoryInventoryApplication {
    public static void main(String[] args) {
        System.setProperty("oracle.jdbc.timezoneAsRegion", "false");
        String zona = System.getenv("LIMS_TZ");
        if (zona == null || zona.trim().isEmpty()) zona = System.getProperty("app.timezone", "Asia/Makassar");
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone(java.time.ZoneId.of(zona.trim())));
        SpringApplication.run(LaboratoryInventoryApplication.class, args);
    }
}

