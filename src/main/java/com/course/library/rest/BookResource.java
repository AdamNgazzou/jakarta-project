package com.course.library.rest;

import com.course.library.dto.BookSummaryDTO;
import com.course.library.dto.CopyDTO;
import com.course.library.service.CatalogService;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

/** Public catalogue API. */
@Path("/books")
@Produces(MediaType.APPLICATION_JSON)
public class BookResource {

    @Inject
    private CatalogService catalogService;

    public BookResource() {
    }

    BookResource(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    /** GET /api/books?q=patterns&category=1 -> 200 (empty list when nothing matches) */
    @GET
    public List<BookSummaryDTO> search(@QueryParam("q") String q, @QueryParam("category") Long categoryId) {
        return catalogService.search(q, categoryId);
    }

    /** GET /api/books/{id} -> 200, or 404 */
    @GET
    @Path("/{id}")
    public BookSummaryDTO get(@PathParam("id") Long id) {
        return catalogService.getBook(id);
    }

    /** GET /api/books/{id}/copies -> 200, or 404 when the book does not exist */
    @GET
    @Path("/{id}/copies")
    public List<CopyDTO> copies(@PathParam("id") Long id) {
        return catalogService.copiesOf(id);
    }
}
