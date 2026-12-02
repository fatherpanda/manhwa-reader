package com.fnthero.manhwa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.web.config.EnableSpringDataWebSupport;

@SpringBootApplication
@EnableSpringDataWebSupport
public class Manhwa2Application {

    public static void main(String[] args) {
        SpringApplication.run(Manhwa2Application.class, args);
    }

}
