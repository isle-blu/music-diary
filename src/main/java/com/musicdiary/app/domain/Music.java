package com.musicdiary.app.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "musics")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Music extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "youtube_video_id", unique = true, nullable = false)
    private String youtubeVideoId;

    private String title;

    private String artist;

    @Column(name = "album_image_url", columnDefinition = "TEXT")
    private String albumImageUrl;

    @Builder
    public Music(String youtubeVideoId, String title, String artist, String albumImageUrl) {
        this.youtubeVideoId = youtubeVideoId;
        this.title = title;
        this.artist = artist;
        this.albumImageUrl = albumImageUrl;
    }
}
