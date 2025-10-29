package com.vsas.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ScrollEntityTest {

    @Test
    void uploaderIdResolvesWhenUploaderPresent() {
        Scroll scroll = new Scroll();
        scroll.setId(10L);
        scroll.setName("Scroll");
        scroll.setUploadDate(LocalDateTime.now());

        assertNull(scroll.getUploaderId());

        User uploader = new User();
        uploader.setId(5L);
        scroll.setUploader(uploader);

        assertEquals(5L, scroll.getUploaderId());
    }

    @Test
    void downloadCountAccessorsWork() {
        Scroll scroll = new Scroll();
        scroll.setDownloadCount(3);
        assertEquals(3, scroll.getDownloadCount());
    }
}

