package com.isleblu.app.repository;

import com.isleblu.app.domain.PlaylistTag;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlaylistTagRepository extends JpaRepository<PlaylistTag, Long> {

    List<PlaylistTag> findByPlaylistId(Long playlistId);
}
