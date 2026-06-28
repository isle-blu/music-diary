package com.musicdiary.app.repository;

import com.musicdiary.app.domain.PlaylistTag;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlaylistTagRepository extends JpaRepository<PlaylistTag, Long> {

    List<PlaylistTag> findByPlaylistId(Long playlistId);
}
