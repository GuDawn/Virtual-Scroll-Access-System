package com.vsas.service;

import com.vsas.constants.UserType;
import com.vsas.entity.Scroll;
import com.vsas.entity.User;
import com.vsas.exception.ResourceNotFoundException;
import com.vsas.repository.ScrollRepository;
import com.vsas.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScrollServiceTextContentTest {

    @Mock
    private ScrollRepository scrollRepository;
    @Mock
    private UserRepository userRepository;

    private ScrollService service;
    private Path tmpTxt;
    private Path tmpBin;

    @BeforeEach
    void setUp() throws Exception {
        service = new ScrollService(scrollRepository, userRepository);
        tmpTxt = Files.createTempFile("scroll-text", ".txt");
        Files.writeString(tmpTxt, "hello world");
        tmpBin = Files.createTempFile("scroll-binary", ".bin");
        Files.write(tmpBin, new byte[]{0,1,2,3});
    }

    @AfterEach
    void cleanup() throws Exception {
        try { Files.deleteIfExists(tmpTxt); } catch (Exception ignored) {}
        try { Files.deleteIfExists(tmpBin); } catch (Exception ignored) {}
    }

    private Scroll makeScroll(Path path, long ownerId) {
        Scroll s = new Scroll();
        s.setId(1L);
        s.setFilePath(path.toString());
        User u = new User();
        u.setId(ownerId);
        u.setUserType(UserType.GENERAL);
        s.setUploader(u);
        return s;
    }

    @Test
    void readTextContent_ownerOk_returnsContent() {
        Scroll s = makeScroll(tmpTxt, 10L);
        when(scrollRepository.findById(1L)).thenReturn(Optional.of(s));
        User owner = new User(); owner.setId(10L); owner.setUserType(UserType.GENERAL);
        when(userRepository.findById(10L)).thenReturn(Optional.of(owner));

        String out = service.readTextContent(1L, 10L);
        assertEquals("hello world", out);
    }

    @Test
    void readTextContent_notOwner_forbidden() {
        Scroll s = makeScroll(tmpTxt, 10L);
        when(scrollRepository.findById(1L)).thenReturn(Optional.of(s));
        User other = new User(); other.setId(9L); other.setUserType(UserType.GENERAL);
        when(userRepository.findById(9L)).thenReturn(Optional.of(other));
        assertThrows(SecurityException.class, () -> service.readTextContent(1L, 9L));
    }

    @Test
    void readTextContent_notTextual_unsupported() {
        Scroll s = makeScroll(tmpBin, 10L);
        when(scrollRepository.findById(1L)).thenReturn(Optional.of(s));
        User owner = new User(); owner.setId(10L); owner.setUserType(UserType.GENERAL);
        when(userRepository.findById(10L)).thenReturn(Optional.of(owner));
        assertThrows(UnsupportedOperationException.class, () -> service.readTextContent(1L, 10L));
    }

    @Test
    void replaceTextContent_ownerOk_writesContent() throws Exception {
        Scroll s = makeScroll(tmpTxt, 10L);
        when(scrollRepository.findById(1L)).thenReturn(Optional.of(s));
        User owner = new User(); owner.setId(10L); owner.setUserType(UserType.GENERAL);
        when(userRepository.findById(10L)).thenReturn(Optional.of(owner));

        service.replaceTextContent(1L, "updated", 10L);
        assertEquals("updated", Files.readString(tmpTxt));
    }

    @Test
    void replaceTextContent_guest_forbidden() {
        Scroll s = makeScroll(tmpTxt, 10L);
        when(scrollRepository.findById(1L)).thenReturn(Optional.of(s));
        User guest = new User(); guest.setId(10L); guest.setUserType(UserType.GUEST);
        when(userRepository.findById(10L)).thenReturn(Optional.of(guest));
        assertThrows(SecurityException.class, () -> service.replaceTextContent(1L, "x", 10L));
    }

    @Test
    void replaceTextContent_notOwner_forbidden() {
        Scroll s = makeScroll(tmpTxt, 10L);
        when(scrollRepository.findById(1L)).thenReturn(Optional.of(s));
        User other = new User(); other.setId(9L); other.setUserType(UserType.GENERAL);
        when(userRepository.findById(9L)).thenReturn(Optional.of(other));
        assertThrows(SecurityException.class, () -> service.replaceTextContent(1L, "x", 9L));
    }

    @Test
    void replaceTextContent_notTextual_unsupported() {
        Scroll s = makeScroll(tmpBin, 10L);
        when(scrollRepository.findById(1L)).thenReturn(Optional.of(s));
        User owner = new User(); owner.setId(10L); owner.setUserType(UserType.GENERAL);
        when(userRepository.findById(10L)).thenReturn(Optional.of(owner));
        assertThrows(UnsupportedOperationException.class, () -> service.replaceTextContent(1L, "x", 10L));
    }

    @Test
    void replaceTextContent_tooLarge_payloadTooLarge() {
        Scroll s = makeScroll(tmpTxt, 10L);
        when(scrollRepository.findById(1L)).thenReturn(Optional.of(s));
        User owner = new User(); owner.setId(10L); owner.setUserType(UserType.GENERAL);
        when(userRepository.findById(10L)).thenReturn(Optional.of(owner));

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 1_200_000; i++) sb.append('a');
        assertThrows(IllegalArgumentException.class, () -> service.replaceTextContent(1L, sb.toString(), 10L));
    }

    @Test
    void readTextContent_missingEntities_throwNotFound() {
        when(scrollRepository.findById(anyLong())).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.readTextContent(1L, 10L));
    }

    @Test
    void readTextContent_jsonAndXml_probeTypesCovered() throws Exception {
        Path json = Files.createTempFile("scroll-json", ".json");
        Files.writeString(json, "{\"k\":1}");
        Scroll sj = makeScroll(json, 11L);
        when(scrollRepository.findById(2L)).thenReturn(Optional.of(sj));
        User u = new User(); u.setId(11L); u.setUserType(UserType.GENERAL);
        when(userRepository.findById(11L)).thenReturn(Optional.of(u));
        assertTrue(service.readTextContent(2L, 11L).contains("k"));

        Path xml = Files.createTempFile("scroll-xml", ".xml");
        Files.writeString(xml, "<a/>\n");
        Scroll sx = makeScroll(xml, 11L);
        when(scrollRepository.findById(3L)).thenReturn(Optional.of(sx));
        assertTrue(service.readTextContent(3L, 11L).contains("<a/"));

        try { Files.deleteIfExists(json); } catch (Exception ignored) {}
        try { Files.deleteIfExists(xml); } catch (Exception ignored) {}
    }

    @Test
    void readTextContent_javascript_probeTypeCovered() throws Exception {
        Path js = Files.createTempFile("scroll-js", ".js");
        Files.writeString(js, "var a=1;\n");
        Scroll s = makeScroll(js, 12L);
        when(scrollRepository.findById(12L)).thenReturn(Optional.of(s));
        User owner = new User(); owner.setId(12L); owner.setUserType(UserType.GENERAL);
        when(userRepository.findById(12L)).thenReturn(Optional.of(owner));
        assertTrue(service.readTextContent(12L, 12L).contains("var"));
        try { Files.deleteIfExists(js); } catch (Exception ignored) {}
    }

    @Test
    void replaceTextContent_whenPathParentMissing_triggersIoCatch() {
        // create a path in a non-existent directory but with a textual extension
        Path bogus = Path.of("nonexistent-dir-" + System.nanoTime(), "file.txt");
        Scroll s = makeScroll(bogus, 10L);
        when(scrollRepository.findById(1L)).thenReturn(Optional.of(s));
        User owner = new User(); owner.setId(10L); owner.setUserType(UserType.GENERAL);
        when(userRepository.findById(10L)).thenReturn(Optional.of(owner));
        assertThrows(RuntimeException.class, () -> service.replaceTextContent(1L, "x", 10L));
    }
}
