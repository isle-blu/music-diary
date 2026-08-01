package com.isleblu.app.repository;

import com.isleblu.app.domain.PlaylistMusic;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlaylistMusicRepository extends JpaRepository<PlaylistMusic, Long> {

    List<PlaylistMusic> findByPlaylistIdOrderBySequenceOrder(Long playlistId);
}
