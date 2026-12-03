package vn.rikkei.helpdesk;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.helpdesk.ticket.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TicketFeaturesTest {
    @Autowired MockMvc mvc;
    @Autowired TicketService service;
    @Autowired TicketRepository repository;

    Ticket ticket(String priority, String status, long ageMinutes) {
        var res = service.create(new CreateTicketRequest("test@example.com", "Test", "Body", priority));
        var t = repository.findById(res.id()).orElseThrow();
        t.setStatus(status);
        t.setCreatedAt(LocalDateTime.now().minusMinutes(ageMinutes));
        return t;
    }

    @Test void assignsAndReassignsWithLowercaseEmail() throws Exception {
        var t = ticket("HIGH", "OPEN", 0);
        mvc.perform(post("/api/tickets/{id}/assign", t.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignee\":\"CS5@HelpDesk.VN\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.assignee").value("cs5@helpdesk.vn"));
        mvc.perform(post("/api/tickets/{id}/assign", t.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignee\":\"cs6@helpdesk.vn\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.assignee").value("cs6@helpdesk.vn"));
        assertThat(repository.findById(t.getId()).orElseThrow().getAssignee()).isEqualTo("cs6@helpdesk.vn");
    }

    @Test void rejectsInvalidAssigneeStatesAndMissingTicket() throws Exception {
        var t = ticket("HIGH", "RESOLVED", 0);
        for (String body : new String[]{"{}", "{\"assignee\":\"\"}", "{\"assignee\":\"not-email\"}"}) {
            mvc.perform(post("/api/tickets/{id}/assign", t.getId()).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.details[0].field").value("assignee"));
        }
        for (String state : new String[]{"RESOLVED", "CLOSED"}) {
            t.setStatus(state);
            mvc.perform(post("/api/tickets/{id}/assign", t.getId()).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"assignee\":\"cs@helpdesk.vn\"}"))
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.error").value("INVALID_STATE"));
        }
        mvc.perform(post("/api/tickets/999999/assign").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignee\":\"cs@helpdesk.vn\"}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test void slaUsesWholeHoursStrictBoundaryAndStableOrdering() throws Exception {
        repository.deleteAll();
        var urgent = ticket("URGENT", "OPEN", 6 * 60 + 10);
        var high = ticket("HIGH", "IN_PROGRESS", 26 * 60 + 10);
        ticket("URGENT", "OPEN", 4 * 60 + 59); // floor=4, not overdue
        ticket("LOW", "OPEN", 168 * 60 + 59);
        ticket("MEDIUM", "OPEN", 72 * 60 + 59);
        ticket("HIGH", "RESOLVED", 200 * 60);
        ticket("HIGH", "CLOSED", 200 * 60);
        var medium = ticket("MEDIUM", "OPEN", 80 * 60 + 10);
        var low = ticket("LOW", "OPEN", 169 * 60 + 10);
        mvc.perform(get("/api/tickets/sla-breaches"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].id").value(medium.getId()))
                .andExpect(jsonPath("$[1].id").value(urgent.getId()))
                .andExpect(jsonPath("$[2].id").value(high.getId()))
                .andExpect(jsonPath("$[3].id").value(low.getId()))
                .andExpect(jsonPath("$[1].hoursOpen").value(6))
                .andExpect(jsonPath("$[1].slaHours").value(4));
    }

    @Test void statsIncludesZeroKeysAndMatchesDatabase() throws Exception {
        var stats = service.stats();
        assertThat(stats.total()).isEqualTo(repository.count());
        assertThat(stats.byStatus().values().stream().mapToLong(Long::longValue).sum()).isEqualTo(stats.total());
        assertThat(stats.byPriority().values().stream().mapToLong(Long::longValue).sum()).isEqualTo(stats.total());
        repository.deleteAll();
        mvc.perform(get("/api/tickets/stats")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.byStatus.length()").value(4))
                .andExpect(jsonPath("$.byPriority.length()").value(4))
                .andExpect(jsonPath("$.byStatus.CLOSED").value(0))
                .andExpect(jsonPath("$.byPriority.URGENT").value(0));
    }

    @Test void malformedRequestsAndInvalidFiltersReturn400() throws Exception {
        mvc.perform(get("/api/tickets").param("status", "BOGUS"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("BAD_REQUEST"));
        mvc.perform(get("/api/tickets").param("priority", "BOGUS")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/tickets").param("page", "-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/tickets").param("size", "abc")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/articles").param("category", "BOGUS"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("BAD_REQUEST"));
        mvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerEmail\":\"" + "a".repeat(140)
                                + "@example.com\",\"subject\":\"Test\",\"body\":\"Body\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));
        mvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("BAD_REQUEST"));
    }
}
