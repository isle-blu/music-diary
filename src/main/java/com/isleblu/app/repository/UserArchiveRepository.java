package com.isleblu.app.repository;

import com.isleblu.app.domain.UserArchive;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserArchiveRepository extends JpaRepository<UserArchive, Long> {

    List<UserArchive> findByUserId(Long userId);
}
