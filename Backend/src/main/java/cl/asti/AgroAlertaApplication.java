package cl.asti;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AgroAlertaApplication {
    public static void main(String[] args) {
        SpringApplication.run(AgroAlertaApplication.class, args);
    }
}
