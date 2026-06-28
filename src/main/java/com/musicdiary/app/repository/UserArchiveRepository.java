package com.musicdiary.app.repository;

import com.musicdiary.app.domain.UserArchive;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserArchiveRepository extends JpaRepository<UserArchive, Long> {

    List<UserArchive> findByUserId(Long userId);
}
