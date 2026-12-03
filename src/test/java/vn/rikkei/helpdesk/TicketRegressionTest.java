package vn.rikkei.helpdesk;

import static org.assertj.core.api.Assertions.*;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.helpdesk.ticket.*;
import vn.rikkei.helpdesk.common.BusinessException;

@SpringBootTest
@Transactional
class TicketRegressionTest {
    @Autowired TicketService service;
    @Autowired TicketRepository repository;

    TicketResponse create() {
        return service.create(new CreateTicketRequest("test@example.com", "Test", "Nội dung", "HIGH"));
    }

    @Test void newestFirstIncludingIdTie() {
        var first = create();
        var second = create();
        var sameTime = LocalDateTime.now().plusDays(1).withNano(0);
        repository.findById(first.id()).orElseThrow().setCreatedAt(sameTime);
        repository.findById(second.id()).orElseThrow().setCreatedAt(sameTime);
        assertThat(service.search(null, null, 0, 50).content()).extracting(TicketResponse::id)
                .startsWith(second.id(), first.id());
    }

    @Test void cannotCloseOpenTicket() {
        var ticket = create();
        assertThatThrownBy(() -> service.changeStatus(ticket.id(), "CLOSED"))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getCode()).isEqualTo("INVALID_TRANSITION"));
    }

    @Test void resolveSetsTimestampReopenClearsIt() {
        var ticket = create();
        service.changeStatus(ticket.id(), "IN_PROGRESS");
        var resolved = service.changeStatus(ticket.id(), "RESOLVED");
        assertThat(resolved.resolvedAt()).isNotNull();
        assertThat(service.changeStatus(ticket.id(), "IN_PROGRESS").resolvedAt()).isNull();
    }
}
