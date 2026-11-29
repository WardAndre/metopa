package metopa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class MetopaApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext context =
                SpringApplication.run(
                        MetopaApplication.class,
                        args
                );

        if (context.getEnvironment()
                .matchesProfiles("reconciliation")) {

            int exitCode =
                    SpringApplication.exit(context);

            System.exit(exitCode);
        }
    }
}
