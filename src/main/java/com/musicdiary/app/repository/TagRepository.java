package com.musicdiary.app.repository;

import com.musicdiary.app.domain.Tag;
import com.musicdiary.app.domain.TagCategory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TagRepository extends JpaRepository<Tag, Long> {

    List<Tag> findByCategory(TagCategory category);

    Optional<Tag> findByCategoryAndName(TagCategory category, String name);
}
