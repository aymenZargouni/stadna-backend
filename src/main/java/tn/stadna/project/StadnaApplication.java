package tn.stadna.project;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;
import tn.stadna.project.integration.konnect.KonnectProperties;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(KonnectProperties.class)
public class StadnaApplication {

    public static void main(String[] args) {
        SpringApplication.run(StadnaApplication.class, args);
    }

}
