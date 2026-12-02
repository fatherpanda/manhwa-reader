package com.fnthero.manhwa.repositories;

import com.fnthero.manhwa.models.ConfigEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfigRepositories extends JpaRepository<ConfigEntity, Integer>, ConfigRepositoriesCustom{
    public ConfigEntity findByIdx(int idx);
}
