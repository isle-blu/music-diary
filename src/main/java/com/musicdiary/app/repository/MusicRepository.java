package com.musicdiary.app.repository;

import com.musicdiary.app.domain.Music;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MusicRepository extends JpaRepository<Music, Long> {

    Optional<Music> findByYoutubeVideoId(String youtubeVideoId);
}
