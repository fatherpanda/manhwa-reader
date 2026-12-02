package com.fnthero.manhwa.service;

import com.fnthero.manhwa.models.ConfigEntity;
import com.fnthero.manhwa.repositories.ConfigRepositories;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ConfigService {
    private final ConfigRepositories configRepositories;

    @PostConstruct
    public void initialize() {
        ConfigEntity configEntity =configRepositories.findByIdx(1);
        if(configEntity==null) {
            configEntity=new ConfigEntity();
            configEntity.setAdmin(false);
            configEntity.setIdx(1);
            configRepositories.save(configEntity);
        }

    }
}
