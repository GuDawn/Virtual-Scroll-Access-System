package com.vsas.service;

import com.vsas.constants.UserType;
import com.vsas.entity.Scroll;
import com.vsas.entity.User;
import com.vsas.exception.ResourceNotFoundException;
import com.vsas.repository.ScrollRepository;
import com.vsas.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScrollServiceTest {

    @Mock
    private ScrollRepository scrollRepository;

    @Mock
    private UserRepository userRepository;

    private ScrollService scrollService;

    @BeforeEach
    void setUp() {
        scrollService = new ScrollService(scrollRepository, userRepository);
    }

    @Test
    void addScroll_withGeneralUser_savesScroll() {
        User uploader = new User();
        uploader.setId(1L);
        uploader.setUserType(UserType.GENERAL);
        when(userRepository.findById(1L)).thenReturn(Optional.of(uploader));
        when(scrollRepository.save(any(Scroll.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Scroll saved = scrollService.addScroll("Scroll A", "/tmp/file.pdf", 1L);

        assertEquals("Scroll A", saved.getName());
        assertEquals("/tmp/file.pdf", saved.getFilePath());
        assertNotNull(saved.getUploadDate());
        assertEquals(0, saved.getDownloadCount());
        verify(scrollRepository).save(any(Scroll.class));
    }

    @Test
    void addScroll_withGuestUser_throwsSecurityException() {
        User uploader = new User();
        uploader.setId(2L);
        uploader.setUserType(UserType.GUEST);
        when(userRepository.findById(2L)).thenReturn(Optional.of(uploader));

        assertThrows(SecurityException.class, () ->
                scrollService.addScroll("S", "/tmp/x", 2L));
        verify(scrollRepository, never()).save(any());
    }

    @Test
    void addScroll_withMissingUser_throwsNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> scrollService.addScroll("S", "/tmp/x", 99L));
    }

    @Test
    void deleteScroll_byOwner_deletes() {
        User owner = new User();
        owner.setId(1L);
        owner.setUserType(UserType.GENERAL);
        Scroll scroll = new Scroll();
        scroll.setId(10L);
        scroll.setUploader(owner);
        when(scrollRepository.findById(10L)).thenReturn(Optional.of(scroll));
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));

        scrollService.deleteScroll(10L, 1L);
        verify(scrollRepository).delete(scroll);
    }

    @Test
    void deleteScroll_byAdmin_deletes() {
        User owner = new User(); owner.setId(1L); owner.setUserType(UserType.GENERAL);
        User admin = new User(); admin.setId(2L); admin.setUserType(UserType.ADMIN);
        Scroll scroll = new Scroll(); scroll.setId(10L); scroll.setUploader(owner);
        when(scrollRepository.findById(10L)).thenReturn(Optional.of(scroll));
        when(userRepository.findById(2L)).thenReturn(Optional.of(admin));

        scrollService.deleteScroll(10L, 2L);
        verify(scrollRepository).delete(scroll);
    }

    @Test
    void deleteScroll_withoutPermission_throwsSecurity() {
        User owner = new User(); owner.setId(1L); owner.setUserType(UserType.GENERAL);
        User other = new User(); other.setId(3L); other.setUserType(UserType.GENERAL);
        Scroll scroll = new Scroll(); scroll.setId(10L); scroll.setUploader(owner);
        when(scrollRepository.findById(10L)).thenReturn(Optional.of(scroll));
        when(userRepository.findById(3L)).thenReturn(Optional.of(other));

        assertThrows(SecurityException.class, () -> scrollService.deleteScroll(10L, 3L));
        verify(scrollRepository, never()).delete(any());
    }

    @Test
    void updateScroll_byOwner_updatesName() {
        User owner = new User(); owner.setId(1L); owner.setUserType(UserType.GENERAL);
        Scroll scroll = new Scroll(); scroll.setId(10L); scroll.setUploader(owner); scroll.setName("Old");
        when(scrollRepository.findById(10L)).thenReturn(Optional.of(scroll));
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(scrollRepository.save(any(Scroll.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Scroll updated = scrollService.updateScroll(10L, "New Name", 1L);
        assertEquals("New Name", updated.getName());
    }

    @Test
    void updateScroll_byGuest_throwsSecurity() {
        User guest = new User(); guest.setId(2L); guest.setUserType(UserType.GUEST);
        Scroll scroll = new Scroll(); scroll.setId(10L); scroll.setUploader(guest);
        when(scrollRepository.findById(10L)).thenReturn(Optional.of(scroll));
        when(userRepository.findById(2L)).thenReturn(Optional.of(guest));

        assertThrows(SecurityException.class, () -> scrollService.updateScroll(10L, "x", 2L));
    }

    @Test
    void updateScroll_notOwner_throwsSecurity() {
        User owner = new User(); owner.setId(1L); owner.setUserType(UserType.GENERAL);
        User other = new User(); other.setId(3L); other.setUserType(UserType.GENERAL);
        Scroll scroll = new Scroll(); scroll.setId(10L); scroll.setUploader(owner);
        when(scrollRepository.findById(10L)).thenReturn(Optional.of(scroll));
        when(userRepository.findById(3L)).thenReturn(Optional.of(other));

        assertThrows(SecurityException.class, () -> scrollService.updateScroll(10L, "x", 3L));
    }

    @Test
    void getScrollAndIncrementDownload_incrementsAndSaves() {
        Scroll scroll = new Scroll();
        scroll.setId(5L);
        scroll.setDownloadCount(1);
        when(scrollRepository.findById(5L)).thenReturn(Optional.of(scroll));
        when(scrollRepository.save(any(Scroll.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Scroll result = scrollService.getScrollAndIncrementDownload(5L);
        assertEquals(2, result.getDownloadCount());
    }

    @Test
    void searchScrolls_delegatesToRepository_withNormalization() {
        when(scrollRepository.search(eq("abc"), isNull(), isNull(), any())).thenReturn(List.of());
        scrollService.searchScrolls("  abc  ", null, null, LocalDate.now());
        verify(scrollRepository).search(eq("abc"), isNull(), isNull(), any());
    }

    @Test
    void getScrollStats_buildsSummary() {
        User uploader = new User(); uploader.setId(7L); uploader.setUsername("u");
        Scroll s = new Scroll(); s.setId(1L); s.setName("N"); s.setDownloadCount(3); s.setUploadDate(LocalDateTime.now()); s.setUploader(uploader);
        when(scrollRepository.findAll()).thenReturn(List.of(s));

        List<java.util.Map<String, Object>> stats = scrollService.getScrollStats();
        assertEquals(1, stats.size());
        assertEquals(1L, stats.get(0).get("scrollId"));
        assertEquals(7L, stats.get(0).get("uploaderId"));
        assertEquals("u", stats.get(0).get("uploaderName"));
    }

    @Test
    void searchScrolls_withNullParametersPassesNullsToRepository() {
        when(scrollRepository.search(null, null, null, null)).thenReturn(List.of());
        List<Scroll> result = scrollService.searchScrolls("   ", null, null, null);
        assertNotNull(result);
        verify(scrollRepository).search(null, null, null, null);
    }

    @Test
    void getAllScrollsVariantsDelegateToRepository() {
        List<Scroll> scrolls = List.of(new Scroll());
        when(scrollRepository.findAll()).thenReturn(scrolls);

        assertEquals(scrolls, scrollService.getAllScrolls());
        assertEquals(scrolls, scrollService.getAllScrollsForUser());
    }

    @Test
    void searchScrollsPage_andGetAllScrollsPage_delegateWithNormalizedInputs() {
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(0, 20);
        org.springframework.data.domain.Page<Scroll> page = new org.springframework.data.domain.PageImpl<>(List.of());
        when(scrollRepository.findAll(pageable)).thenReturn(page);
        when(scrollRepository.searchPaged(null, null, null, null, pageable)).thenReturn(page);

        assertEquals(page, scrollService.getAllScrollsPage(pageable));
        assertEquals(page, scrollService.searchScrollsPage("   ", null, null, null, pageable));
        verify(scrollRepository).searchPaged(null, null, null, null, pageable);
    }

    @Test
    void deleteScroll_whenScrollMissing_throwsNotFound() {
        when(scrollRepository.findById(100L)).thenReturn(java.util.Optional.empty());
        org.junit.jupiter.api.Assertions.assertThrows(ResourceNotFoundException.class, () -> scrollService.deleteScroll(100L, 1L));
    }

    @Test
    void deleteScroll_whenRequestingUserMissing_throwsNotFound() {
        Scroll scroll = new Scroll(); scroll.setId(10L); scroll.setUploader(new User()); scroll.getUploader().setId(2L);
        when(scrollRepository.findById(10L)).thenReturn(java.util.Optional.of(scroll));
        when(userRepository.findById(3L)).thenReturn(java.util.Optional.empty());
        org.junit.jupiter.api.Assertions.assertThrows(ResourceNotFoundException.class, () -> scrollService.deleteScroll(10L, 3L));
    }

    @Test
    void updateScroll_whenScrollMissing_throwsNotFound() {
        when(scrollRepository.findById(9L)).thenReturn(java.util.Optional.empty());
        org.junit.jupiter.api.Assertions.assertThrows(ResourceNotFoundException.class, () -> scrollService.updateScroll(9L, "n", 1L));
    }

    @Test
    void updateScroll_whenRequesterMissing_throwsNotFound() {
        Scroll scroll = new Scroll(); scroll.setId(9L); scroll.setUploader(new User()); scroll.getUploader().setId(2L);
        when(scrollRepository.findById(9L)).thenReturn(java.util.Optional.of(scroll));
        when(userRepository.findById(3L)).thenReturn(java.util.Optional.empty());
        org.junit.jupiter.api.Assertions.assertThrows(ResourceNotFoundException.class, () -> scrollService.updateScroll(9L, "n", 3L));
    }

    @Test
    void getScrollAndIncrementDownload_whenMissing_throwsNotFound() {
        when(scrollRepository.findById(7L)).thenReturn(java.util.Optional.empty());
        org.junit.jupiter.api.Assertions.assertThrows(ResourceNotFoundException.class, () -> scrollService.getScrollAndIncrementDownload(7L));
    }

    @Test
    void getScrollById_whenMissing_throwsNotFound() {
        when(scrollRepository.findById(8L)).thenReturn(java.util.Optional.empty());
        org.junit.jupiter.api.Assertions.assertThrows(ResourceNotFoundException.class, () -> scrollService.getScrollById(8L));
    }

    @Test
    void searchScrollsByName_delegates() {
        when(scrollRepository.findByNameContainingIgnoreCase("x")).thenReturn(java.util.List.of());
        org.junit.jupiter.api.Assertions.assertNotNull(scrollService.searchScrollsByName("x"));
    }

    @Test
    void getScrollStats_handlesNullUploader() {
        Scroll s = new Scroll(); s.setId(1L); s.setName("N"); s.setUploadDate(java.time.LocalDateTime.now()); s.setDownloadCount(1);
        when(scrollRepository.findAll()).thenReturn(java.util.List.of(s));
        java.util.List<java.util.Map<String,Object>> stats = scrollService.getScrollStats();
        org.junit.jupiter.api.Assertions.assertNull(stats.get(0).get("uploaderId"));
        org.junit.jupiter.api.Assertions.assertNull(stats.get(0).get("uploaderName"));
    }

    @Test
    void searchScrollsPage_coversNullAndNonNull() {
        org.springframework.data.domain.Pageable p = org.springframework.data.domain.PageRequest.of(0,10);
        org.springframework.data.domain.Page<Scroll> page = new org.springframework.data.domain.PageImpl<>(java.util.List.of());
        when(scrollRepository.searchPaged(null, null, null, null, p)).thenReturn(page);
        when(scrollRepository.searchPaged("k", 1L, 2L, null, p)).thenReturn(page);
        org.junit.jupiter.api.Assertions.assertEquals(page, scrollService.searchScrollsPage(null, null, null, null, p));
        org.junit.jupiter.api.Assertions.assertEquals(page, scrollService.searchScrollsPage("k", 1L, 2L, null, p));
    }

    @Test
    void searchScrolls_nameNull_andNonNull_coverBothSides() {
        when(scrollRepository.search(null, null, null, null)).thenReturn(java.util.List.of());
        when(scrollRepository.search("abc", null, null, null)).thenReturn(java.util.List.of());
        scrollService.searchScrolls(null, null, null, null);
        scrollService.searchScrolls("abc", null, null, null);
        verify(scrollRepository).search(null, null, null, null);
        verify(scrollRepository).search("abc", null, null, null);
    }

    @Test
    void searchScrollsPage_nameNull_andNonNull_coverBothSides() {
        org.springframework.data.domain.Pageable p = org.springframework.data.domain.PageRequest.of(0, 10);
        org.springframework.data.domain.Page<Scroll> page = new org.springframework.data.domain.PageImpl<>(java.util.List.of());
        when(scrollRepository.searchPaged(null, null, null, null, p)).thenReturn(page);
        when(scrollRepository.searchPaged("abc", null, null, null, p)).thenReturn(page);
        scrollService.searchScrollsPage(null, null, null, null, p);
        scrollService.searchScrollsPage("abc", null, null, null, p);
        verify(scrollRepository).searchPaged(null, null, null, null, p);
        verify(scrollRepository).searchPaged("abc", null, null, null, p);
    }

    @Test
    void searchScrollsPage_withStartDate_convertsToStartOfDay() {
        org.springframework.data.domain.Pageable p = org.springframework.data.domain.PageRequest.of(0, 5);
        org.springframework.data.domain.Page<Scroll> page = new org.springframework.data.domain.PageImpl<>(java.util.List.of());
        when(scrollRepository.searchPaged(any(), any(), any(), any(), eq(p))).thenReturn(page);
        java.time.LocalDate start = java.time.LocalDate.now();
        assertEquals(page, scrollService.searchScrollsPage(null, null, null, start, p));
        verify(scrollRepository).searchPaged(null, null, null, start.atStartOfDay(), p);
    }
}

