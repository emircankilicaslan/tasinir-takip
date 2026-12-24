package tr.gov.kurum.tasinir;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class TasinirApplication {
    public static void main(String[] args) {
        SpringApplication.run(TasinirApplication.class, args);
    }
}
