package tn.elib.elibrairies;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ElibrairiesApplication {

    public static void main(String[] args) {
        SpringApplication.run(ElibrairiesApplication.class, args);
    }
}
