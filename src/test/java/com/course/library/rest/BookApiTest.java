package com.course.library.rest;

import com.course.library.dto.BookSummaryDTO;
import com.course.library.dto.CopyDTO;
import com.course.library.model.CopyStatus;
import com.course.library.service.CatalogService;
import com.course.library.service.NotFoundException;
import org.jboss.resteasy.mock.MockDispatcherFactory;
import org.jboss.resteasy.mock.MockHttpRequest;
import org.jboss.resteasy.mock.MockHttpResponse;
import org.jboss.resteasy.spi.Dispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/** Public catalogue endpoints: no login needed, DTOs only, 404 as JSON. */
@ExtendWith(MockitoExtension.class)
class BookApiTest {

    @Mock
    private CatalogService catalogService;

    private Dispatcher dispatcher;

    @BeforeEach
    void setUp() {
        dispatcher = MockDispatcherFactory.createDispatcher();
        dispatcher.getRegistry().addSingletonResource(new BookResource(catalogService));
        dispatcher.getProviderFactory().registerProvider(LibraryExceptionMapper.class);
    }

    @Test
    void searchPassesQueryAndCategoryAndReturnsJson() throws Exception {
        when(catalogService.search("patterns", 1L)).thenReturn(List.of(
                new BookSummaryDTO(1L, "Design Patterns", "Gamma", "9780201633610", 1994, 1L, "SE", 4L, 2L)));

        MockHttpResponse resp = get("/books?q=patterns&category=1");

        assertEquals(200, resp.getStatus());
        assertTrue(resp.getContentAsString().contains("\"availableCopies\":2"));
    }

    @Test
    void copiesOfABookShowStatusAndDueDate() throws Exception {
        when(catalogService.copiesOf(1L)).thenReturn(List.of(
                new CopyDTO(10L, "DP-1", CopyStatus.ON_LOAN, 1L, "Design Patterns", java.time.LocalDate.of(2026, 3, 15))));

        MockHttpResponse resp = get("/books/1/copies");

        assertEquals(200, resp.getStatus());
        assertTrue(resp.getContentAsString().contains("\"status\":\"ON_LOAN\""));
        assertTrue(resp.getContentAsString().contains("\"dueDate\":\"2026-03-15\""));
    }

    @Test
    void unknownBookIs404WithJsonBody() throws Exception {
        when(catalogService.getBook(99L)).thenThrow(new NotFoundException("Book 99 does not exist"));

        MockHttpResponse resp = get("/books/99");

        assertEquals(404, resp.getStatus());
        assertTrue(resp.getContentAsString().contains("\"message\":\"Book 99 does not exist\""));
    }

    private MockHttpResponse get(String path) throws Exception {
        MockHttpResponse resp = new MockHttpResponse();
        dispatcher.invoke(MockHttpRequest.get(path), resp);
        return resp;
    }
}
